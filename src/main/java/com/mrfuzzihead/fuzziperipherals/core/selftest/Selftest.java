package com.mrfuzzihead.fuzziperipherals.core.selftest;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.command.ICommandSender;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;
import com.mrfuzzihead.fuzziperipherals.bootstrap.ModuleRegistry;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.binding.BindableItem;
import com.mrfuzzihead.fuzziperipherals.content.upgrade.ItemComputerUpgrade;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.turtle.ITurtleUpgrade;
import dan200.computercraft.shared.computer.blocks.TileComputerBase;
import dan200.computercraft.shared.computer.core.ComputerFamily;

/**
 * In-world smoke test for the shipped content. It builds a small scratch area, runs checks, and always restores the
 * original blocks and tile NBT. It does not use the test-only game-test mod.
 */
public final class Selftest {

    public static final String MARKER = "FUZZIP-SELFTEST";

    private static final int MIN_X = -1, MAX_X = 8;
    private static final int MIN_Y = -1, MAX_Y = 2;
    private static final int MIN_Z = -1, MAX_Z = 1;

    private final WorldServer world;
    private final int originX;
    private final int originY;
    private final int originZ;
    private final ICommandSender sender;
    private final List<String> failures = new ArrayList<>();
    private int passed;

    private Selftest(WorldServer world, int x, int y, int z, ICommandSender sender) {
        this.world = world;
        this.originX = x;
        this.originY = y;
        this.originZ = z;
        this.sender = sender;
    }

    public static Result runAt(WorldServer world, int x, int y, int z) {
        return new Selftest(world, x, y, z, null).run();
    }

    public static Result atSpawn(WorldServer world, ICommandSender sender) {
        ChunkCoordinates spawn = world.getSpawnPoint();
        int x = spawn.posX + 8;
        int z = spawn.posZ + 8;
        int y = world.getTopSolidOrLiquidBlock(x, z) + 4;
        return new Selftest(world, x, y, z, sender).run();
    }

    private Result run() {
        FuzziPeripherals.LOG.info("{} start at ({}, {}, {})", MARKER, originX, originY, originZ);
        Block[] blocks = new Block[area()];
        int[] metadata = new int[area()];
        NBTTagCompound[] tiles = new NBTTagCompound[area()];
        snapshot(blocks, metadata, tiles);
        try {
            clearArea();
            checkModules();
            checkContent();
            checkSensor();
            checkEnvironment();
            checkChestDecorator();
            checkComputerUpgrade();
            checkFuzzipResources();
        } catch (Throwable throwable) {
            fail("aborted: " + throwable);
            FuzziPeripherals.LOG.error("{} aborted", MARKER, throwable);
        } finally {
            restore(blocks, metadata, tiles);
        }

        Result result = new Result(passed, failures);
        for (String failure : failures) {
            FuzziPeripherals.LOG.error("{} FAIL {}", MARKER, failure);
            message(EnumChatFormatting.RED + "FAIL " + failure);
        }
        FuzziPeripherals.LOG.info("{} RESULT {} passed, {} failed", MARKER, passed, failures.size());
        message(EnumChatFormatting.GOLD + "selftest: " + passed + " passed, " + failures.size() + " failed");
        return result;
    }

    private void checkModules() {
        check("core module loaded", ModuleRegistry.isLoaded("core"));
        if (Config.genericEnabled) {
            check("generic module loaded", ModuleRegistry.isLoaded("generic"));
        }
        if (Config.sensorEnabled) {
            check("sensor module loaded", ModuleRegistry.isLoaded("sensor"));
        }
        if (Config.environmentSensorEnabled) {
            check("environment module loaded", ModuleRegistry.isLoaded("environment_sensor"));
        }
        if (Config.docsEnabled) {
            check("docs module loaded", ModuleRegistry.isLoaded("docs"));
        }
        if (Config.toolHostEnabled || Config.toolManipulatorEnabled) {
            check("tool host module loaded", ModuleRegistry.isLoaded("tool_host"));
        }
        if (Config.computerUpgradeEnabled) {
            check("computer upgrade module loaded", ModuleRegistry.isLoaded("computer_upgrade"));
        }
        if (Config.neuralEnabled) {
            check("neural module loaded", ModuleRegistry.isLoaded("neural"));
            check("neural host adapter registered", AdapterRegistry.isRegistered("fuzziperipherals_neural_host"));
        }
        check("sensor adapter registered", AdapterRegistry.isRegistered("fuzziperipherals_sensor"));
        check("environment adapter registered", AdapterRegistry.isRegistered("fuzziperipherals_environment"));
    }

    private void checkContent() {
        check("sensor block exists", ContentRegistry.sensor != null);
        check("environment sensor block exists", ContentRegistry.environmentSensor != null);
        check("computer upgrade item exists", ContentRegistry.computerUpgrade != null);
        check("tool host item exists", ContentRegistry.toolHost != null);
        if (Config.neuralEnabled) {
            check("neural interface item exists", ContentRegistry.neuralInterface != null);
            check("neural interface item is bindable", ContentRegistry.neuralInterface instanceof BindableItem);
            check(
                "neural interface recipe registered",
                !Config.neuralCrafting || ContentRegistry.neuralInterface == null
                    || recipeExists(ContentRegistry.neuralInterface));
        }
        ITurtleUpgrade host = ComputerCraft.getTurtleUpgrade(400);
        ITurtleUpgrade manipulator = ComputerCraft.getTurtleUpgrade(401);
        ITurtleUpgrade sensor = ComputerCraft.getTurtleUpgrade(402);
        ITurtleUpgrade environment = ComputerCraft.getTurtleUpgrade(410);
        check("tool host upgrade registered", host != null);
        check("tool manipulator upgrade registered", manipulator != null);
        check("sensor turtle upgrade registered", sensor != null);
        check("environment turtle upgrade registered", environment != null);
    }

    private void checkSensor() {
        if (ContentRegistry.sensor == null) {
            return;
        }
        int x = originX;
        int y = originY;
        int z = originZ;
        world.setBlock(x, y, z, ContentRegistry.sensor, 0, 3);
        IPeripheral peripheral = ComputerCraft.getPeripheralAt(world, x, y, z, 2);
        check("sensor block resolves", peripheral != null);
        if (peripheral == null) {
            return;
        }
        check("sensor peripheral type", "sensor".equals(peripheral.getType()));
        Object[] range = call(peripheral, "getRange");
        check("sensor range is readable", range != null && range.length > 0 && range[0] instanceof Number);
    }

    private void checkEnvironment() {
        if (ContentRegistry.environmentSensor == null) {
            return;
        }
        int x = originX + 3;
        int y = originY;
        int z = originZ;
        world.setBlock(x, y, z, ContentRegistry.environmentSensor, 0, 3);
        IPeripheral peripheral = ComputerCraft.getPeripheralAt(world, x, y, z, 2);
        check("environment sensor resolves", peripheral != null);
        if (peripheral == null) {
            return;
        }
        check("environment sensor type", "environment_sensor".equals(peripheral.getType()));
        Object[] biome = call(peripheral, "getBiome");
        check(
            "environment sensor returns a biome",
            biome != null && biome.length > 0 && biome[0] instanceof String && !((String) biome[0]).isEmpty());
    }

    private void checkChestDecorator() {
        if (!Config.genericEnabled || !Config.genericInventory) {
            return;
        }
        int x = originX + 6;
        int y = originY;
        int z = originZ;
        world.setBlock(x, y, z, Blocks.chest, 0, 3);
        IPeripheral peripheral = ComputerCraft.getPeripheralAt(world, x, y, z, 2);
        check("chest resolves", peripheral != null);
        if (peripheral == null) {
            return;
        }
        List<String> methods = java.util.Arrays.asList(peripheral.getMethodNames());
        check("chest keeps inventory methods", methods.contains("size") && methods.contains("list"));
        check("chest gains generic find", methods.contains("find"));
    }

    private void checkComputerUpgrade() {
        if (ContentRegistry.computerUpgrade == null) {
            return;
        }
        int x = originX + 8;
        int y = originY;
        int z = originZ;
        world.setBlock(x, y, z, ComputerCraft.Blocks.computer, 0, 3);
        TileEntity tile = world.getTileEntity(x, y, z);
        check("computer upgrade target exists", tile instanceof TileComputerBase);
        if (!(tile instanceof TileComputerBase)) {
            return;
        }
        TileComputerBase computer = (TileComputerBase) tile;
        computer.setComputerID(4242);
        computer.setLabel("selftest-computer");
        if (computer.createServerComputer() != null) {
            computer.getComputer()
                .turnOn();
        }
        FakePlayer player = FakePlayerFactory.getMinecraft(world);
        player.capabilities.isCreativeMode = true;
        player.setSneaking(true);
        ItemStack stack = new ItemStack(ContentRegistry.computerUpgrade);
        boolean used = ((ItemComputerUpgrade) ContentRegistry.computerUpgrade)
            .onItemUseFirst(stack, player, world, x, y, z, 2, 0.5F, 0.5F, 0.5F);
        check("computer upgrade applies", used);
        check("computer upgrade changes family", computer.getFamily() == ComputerFamily.Advanced);
        check("computer upgrade keeps the tile", world.getTileEntity(x, y, z) == computer);
    }

    private void checkFuzzipResources() {
        check("fuzzip README packaged", resourceExists("README"));
        check("fuzzip docs packaged", resourceExists("docs"));
        check("fuzzip multiperipheral packaged", resourceExists("multiperipheral"));
        if (Config.neuralEnabled) {
            check("fuzzip neural example packaged", resourceExists("examples/neural.lua"));
            check("fuzzip neural modules example packaged", resourceExists("examples/neural_modules.lua"));
            check("fuzzip neural neural control example packaged", resourceExists("examples/neural_control.lua"));
            check("fuzzip neural bay example packaged", resourceExists("examples/neural_bay.lua"));
            check("fuzzip neural mob example packaged", resourceExists("examples/neural_mob.lua"));
            check("fuzzip neural glasses example packaged", resourceExists("examples/neural_glasses.lua"));
        }
    }

    private static boolean recipeExists(net.minecraft.item.Item item) {
        for (Object entry : net.minecraft.item.crafting.CraftingManager.getInstance()
            .getRecipeList()) {
            if (entry instanceof net.minecraft.item.crafting.IRecipe) {
                ItemStack output = ((net.minecraft.item.crafting.IRecipe) entry).getRecipeOutput();
                if (output != null && output.getItem() == item) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean resourceExists(String name) {
        try (InputStream stream = Selftest.class.getResourceAsStream("/assets/fuzziperipherals/lua/" + name)) {
            return stream != null;
        } catch (Exception ignored) {
            return false;
        }
    }

    private void check(String name, boolean ok) {
        if (ok) {
            passed++;
            FuzziPeripherals.LOG.info("{} PASS {}", MARKER, name);
            message(EnumChatFormatting.GREEN + "PASS " + name);
        } else {
            fail(name);
        }
    }

    private void fail(String name) {
        failures.add(name);
    }

    private void message(String text) {
        if (sender != null) {
            sender.addChatMessage(new ChatComponentText(text));
        }
    }

    private Object[] call(IPeripheral peripheral, String method) {
        int index = java.util.Arrays.asList(peripheral.getMethodNames())
            .indexOf(method);
        if (index < 0) {
            return null;
        }
        try {
            return peripheral.callMethod(null, null, index, new Object[0]);
        } catch (Exception ignored) {
            return null;
        }
    }

    private int area() {
        return (MAX_X - MIN_X + 1) * (MAX_Y - MIN_Y + 1) * (MAX_Z - MIN_Z + 1);
    }

    private void snapshot(Block[] blocks, int[] metadata, NBTTagCompound[] tiles) {
        int i = 0;
        for (int y = MIN_Y; y <= MAX_Y; y++) {
            for (int x = MIN_X; x <= MAX_X; x++) {
                for (int z = MIN_Z; z <= MAX_Z; z++) {
                    int bx = originX + x;
                    int by = originY + y;
                    int bz = originZ + z;
                    blocks[i] = world.getBlock(bx, by, bz);
                    metadata[i] = world.getBlockMetadata(bx, by, bz);
                    TileEntity tile = world.getTileEntity(bx, by, bz);
                    if (tile != null) {
                        NBTTagCompound tag = new NBTTagCompound();
                        tile.writeToNBT(tag);
                        tiles[i] = tag;
                    }
                    i++;
                }
            }
        }
    }

    private void clearArea() {
        for (int y = MIN_Y; y <= MAX_Y; y++) {
            for (int x = MIN_X; x <= MAX_X; x++) {
                for (int z = MIN_Z; z <= MAX_Z; z++) {
                    world.setBlockToAir(originX + x, originY + y, originZ + z);
                }
            }
        }
    }

    private void restore(Block[] blocks, int[] metadata, NBTTagCompound[] tiles) {
        int i = 0;
        for (int y = MIN_Y; y <= MAX_Y; y++) {
            for (int x = MIN_X; x <= MAX_X; x++) {
                for (int z = MIN_Z; z <= MAX_Z; z++) {
                    int bx = originX + x;
                    int by = originY + y;
                    int bz = originZ + z;
                    Block block = blocks[i];
                    if (block == null || block == Blocks.air) {
                        world.setBlockToAir(bx, by, bz);
                    } else {
                        world.setBlock(bx, by, bz, block, metadata[i], 3);
                        if (tiles[i] != null) {
                            TileEntity tile = world.getTileEntity(bx, by, bz);
                            if (tile != null) {
                                tile.readFromNBT(tiles[i]);
                            }
                        }
                    }
                    i++;
                }
            }
        }
    }

    public static final class Result {

        private final int passed;
        private final List<String> failures;

        private Result(int passed, List<String> failures) {
            this.passed = passed;
            this.failures = failures;
        }

        public int getPassed() {
            return passed;
        }

        public List<String> getFailures() {
            return failures;
        }
    }
}
