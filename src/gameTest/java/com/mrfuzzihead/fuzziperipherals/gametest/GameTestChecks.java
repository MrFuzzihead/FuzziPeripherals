package com.mrfuzzihead.fuzziperipherals.gametest;

import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerWorkbench;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.inventory.SlotCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemEnchantedBook;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBrewingStand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.compat.postea.PosteaMigrationChecks;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.environment.EnvironmentAdapter;
import com.mrfuzzihead.fuzziperipherals.content.environment.TileEnvironmentSensor;
import com.mrfuzzihead.fuzziperipherals.content.sensor.TileSensor;
import com.mrfuzzihead.fuzziperipherals.content.sensor.TurtleUpgradeSensor;
import com.mrfuzzihead.fuzziperipherals.content.tool.PortalGunToolInteraction;
import com.mrfuzzihead.fuzziperipherals.content.tool.ToolHostPlayer;
import com.mrfuzzihead.fuzziperipherals.content.tool.ToolManipulatorPeripheral;
import com.mrfuzzihead.fuzziperipherals.content.tool.TurtleUpgradeToolManipulator;
import com.mrfuzzihead.fuzziperipherals.content.upgrade.CraftingComputerUpgrade;
import com.mrfuzzihead.fuzziperipherals.core.doc.NativeSurfaces;
import com.mrfuzzihead.fuzziperipherals.core.selftest.Selftest;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IMultiTypePeripheral;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.IPeripheralTargeted;
import dan200.computercraft.api.permissions.ITurtlePermissionProvider;
import dan200.computercraft.api.turtle.ITurtleUpgrade;
import dan200.computercraft.api.turtle.TurtleCommandResult;
import dan200.computercraft.api.turtle.TurtleSide;
import dan200.computercraft.api.turtle.TurtleUpgradeType;
import dan200.computercraft.api.turtle.TurtleVerb;
import dan200.computercraft.shared.computer.blocks.TileComputerBase;
import dan200.computercraft.shared.computer.core.ComputerFamily;
import dan200.computercraft.shared.computer.core.ServerComputer;
import dan200.computercraft.shared.computer.items.ComputerItemFactory;
import dan200.computercraft.shared.pocket.items.ItemPocketComputer;
import dan200.computercraft.shared.pocket.items.PocketComputerItemFactory;
import dan200.computercraft.shared.turtle.blocks.TileTurtle;
import dan200.computercraft.shared.turtle.core.InteractDirection;
import dan200.computercraft.shared.turtle.core.TurtleBrain;
import dan200.computercraft.shared.turtle.items.TurtleItemFactory;
import dan200.computercraft.shared.util.Colour;

/**
 * Server-thread assertions for the three Phase 1 resolution paths.
 */
public final class GameTestChecks {

    private static final String FAIL = GameTestMod.PREFIX + " FAIL ";
    private static final String PASS = GameTestMod.PREFIX + " ok   ";

    private static final int BASE_X = 8;
    private static final int BASE_Y = 120;
    private static final int BASE_Z = 8;

    private static int failures;
    private static int checks;

    private GameTestChecks() {}

    static int runAll(World world) {
        failures = 0;
        checks = 0;

        if (world == null) {
            check("overworld exists", false);
            return failures;
        }

        prepareBaseArea(world);
        checkDebugBlockClaimed(world);
        GlassesChecks.run(world);
        GlassesHierarchyChecks.run(world);
        GlassesWidgetChecks.run(world);
        GlassesWidgetCoverageChecks.run(world);
        GlassesWorldChecks.run(world);
        GlassesWorldCoverageChecks.run(world);
        if (world instanceof net.minecraft.world.WorldServer) {
            GlassesOffhandBindingChecks.run((net.minecraft.world.WorldServer) world);
        }
        checkChestDecorated(world);
        checkGenericProviderLastFallback(world);
        checkFurnaceGetsGenericMachineAndInventory(world);
        checkBrewingStandGetsMachineAndInventory(world);
        checkSensor(world);
        checkNoteBlockAdapter(world);
        CoFHIntegrationChecks.run(world);
        IC2IntegrationChecks.run(world);
        if (cpw.mods.fml.common.Loader.isModLoaded("appenergistics2")
            || cpw.mods.fml.common.Loader.isModLoaded("appliedenergistics2")) {
            AE2IntegrationChecks.run(world);
        }
        if (cpw.mods.fml.common.Loader.isModLoaded("Railcraft")) {
            RailcraftIntegrationChecks.run(world);
        }
        if (cpw.mods.fml.common.Loader.isModLoaded("Thaumcraft")) {
            ThaumcraftIntegrationChecks.run(world);
        }
        if (cpw.mods.fml.common.Loader.isModLoaded("Forestry")) {
            ForestryIntegrationChecks.run(world);
        }
        if (cpw.mods.fml.common.Loader.isModLoaded("BinnieCore")) {
            BinnieIntegrationChecks.run(world);
        }
        if (cpw.mods.fml.common.Loader.isModLoaded("BuildCraft|Core")
            || cpw.mods.fml.common.Loader.isModLoaded("BuildCraft")) {
            BuildCraftIntegrationChecks.run(world);
        }
        EnderStorageIntegrationChecks.run(world);
        PeripheralRackChecks.run(world);
        PocketContainerChecks.run();
        PocketMotionChecks.run();
        MfrIntegrationChecks.run(world);
        MystcraftIntegrationChecks.run(world);
        TicketMachineChecks.run(world);
        IntegrationMatrixChecks.run();
        ItemSelectorChecks.run(world);
        PlayerInterfaceChecks.run(world);
        BaublesIntegrationChecks.run(world);
        NeuralChecks.run(world);
        if (world instanceof net.minecraft.world.WorldServer) {
            NeuralGlassesChecks.run((net.minecraft.world.WorldServer) world);
            NeuralMobHostChecks.run((net.minecraft.world.WorldServer) world);
        }
        TeleporterChecks.run(world);
        VanillaAdapterChecks.run(world);
        TurtleUtilityChecks.run(world);
        RidableTurtleChecks.run(world);
        checkSensorTurtleUpgrade(world);
        checkEnvironmentSensor(world);
        checkComputerUpgrade(world);
        checkComputerUpgradeRecipes(world);
        checkComputerUpgradeRegisteredRecipes(world);
        checkComputerUpgradeCraftingConsumption(world);
        checkToolHost(world);
        checkSelftest(world);
        checkToolHostRecipes(world);
        PosteaMigrationChecks.run(world);
        RecipeChecks.run(world);
        return failures;
    }

    static int checkCount() {
        return checks;
    }

    static int failureCount() {
        return failures;
    }

    private static void prepareBaseArea(World world) {
        int minX = BASE_X - 2;
        int maxX = BASE_X + 72;
        int minZ = BASE_Z - 8;
        int maxZ = BASE_Z + 12;
        for (int x = minX; x <= maxX; x += 16) {
            for (int z = minZ; z <= maxZ; z += 16) {
                world.getChunkFromBlockCoords(x, z);
            }
        }
        for (int y = BASE_Y - 1; y <= BASE_Y + 4; y++) {
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    world.setBlockToAir(x, y, z);
                }
            }
        }
        for (Object entry : world.loadedEntityList) {
            if (!(entry instanceof net.minecraft.entity.Entity)) {
                continue;
            }
            net.minecraft.entity.Entity entity = (net.minecraft.entity.Entity) entry;
            if (entity instanceof EntityPlayer) {
                continue;
            }
            if (entity.posX >= minX && entity.posX <= maxX + 1
                && entity.posZ >= minZ
                && entity.posZ <= maxZ + 1
                && entity.posY >= BASE_Y - 1
                && entity.posY <= BASE_Y + 5) {
                entity.setDead();
                world.removeEntity(entity);
            }
        }
    }

    /**
     * Case 1: our provider claims our own block before ComputerCraft's generic layer.
     */
    private static void checkDebugBlockClaimed(World world) {
        Block debug = ContentRegistry.debugPeripheral;
        check("debug block registered", debug != null);
        if (debug == null) {
            return;
        }

        place(world, BASE_X, debug);
        IPeripheral peripheral = resolve(world, BASE_X, 2);
        check("debug block resolves to a peripheral", peripheral != null);
        if (peripheral == null) {
            return;
        }

        check("debug block type is debug_peripheral", "debug_peripheral".equals(peripheral.getType()));
        List<String> methods = java.util.Arrays.asList(peripheral.getMethodNames());
        check("debug block exposes getSide", methods.contains("getSide"));
        check("debug block exposes getAdvancedMethodsData", methods.contains("getAdvancedMethodsData"));

        Object[] side = call(peripheral, "getSide");
        check("getSide returns a side name", side != null && side.length == 1 && side[0] instanceof String);
        Object[] value = call(peripheral, "getDebugValue", "x");
        check("getDebugValue binds an optional argument", value != null && "fuzzi-x".equals(value[0]));

        Map<?, ?> docs = (Map<?, ?>) call(peripheral, "getAdvancedMethodsData")[0];
        check("docs include getSide", docs.containsKey("getSide"));
        check("docs include argument metadata", docs.containsKey("getDebugValue"));
        Map<?, ?> debugValue = (Map<?, ?>) docs.get("getDebugValue");
        check(
            "docs returnTypes is a Lua table",
            debugValue != null && debugValue.get("returnTypes") instanceof Map
                && ((Map<?, ?>) debugValue.get("returnTypes")).containsValue("string"));
        check(
            "docs args is a Lua table with the suffix argument",
            debugValue != null && debugValue.get("args") instanceof Map
                && ((Map<?, ?>) debugValue.get("args")).containsKey("suffix"));

        check(
            "debug peripheral is targeted",
            peripheral instanceof IPeripheralTargeted
                && ((IPeripheralTargeted) peripheral).getTarget() == world.getTileEntity(BASE_X, BASE_Y, BASE_Z));
    }

    /**
     * Case 2: a chest with an adapter registered for TileEntityChest is resolved by ComputerCraft as inventory and
     * then extended by the decorator.
     */
    private static void checkChestDecorated(World world) {
        place(world, BASE_X + 4, Blocks.chest);
        TileEntity chest = world.getTileEntity(BASE_X + 4, BASE_Y, BASE_Z);
        check("chest has a tile entity", chest != null);

        IPeripheral peripheral = resolve(world, BASE_X + 4, 2);
        check("decorated chest resolves", peripheral != null);
        if (peripheral == null) {
            return;
        }

        check("decorated chest keeps inventory primary type", "inventory".equals(peripheral.getType()));
        List<String> methods = java.util.Arrays.asList(peripheral.getMethodNames());
        for (String nativeMethod : NativeSurfaces.methodNames("inventory")) {
            check("decorated chest keeps native " + nativeMethod + "()", methods.contains(nativeMethod));
        }
        check("decorated chest gained generic find()", methods.contains("find"));
        check("decorated chest gained generic count()", methods.contains("count"));
        check("decorated chest gained generic sort()", methods.contains("sort"));
        check("decorated chest gained generic getInventoryName()", methods.contains("getInventoryName"));
        check(
            "decorated chest gained world inventory helpers",
            methods.contains("getInventorySize") && methods.contains("pullItem") && methods.contains("pushItem"));
        check("decorated chest gained getChestTag()", methods.contains("getChestTag"));
        check("decorated chest is multi-typed", peripheral instanceof IMultiTypePeripheral);
        if (peripheral instanceof IMultiTypePeripheral) {
            List<String> types = java.util.Arrays.asList(((IMultiTypePeripheral) peripheral).getTypes());
            check(
                "decorated chest reports inventory and debug_chest",
                types.contains("inventory") && types.contains("debug_chest"));
        }
        check(
            "decorated chest still forwards its target",
            peripheral instanceof IPeripheralTargeted && ((IPeripheralTargeted) peripheral).getTarget() == chest);
        Object[] tag = call(peripheral, "getChestTag");
        check(
            "decorated chest method is callable",
            tag != null && String.valueOf(tag[0])
                .startsWith("chest:"));

        world.setBlock(BASE_X + 4, BASE_Y, BASE_Z + 1, Blocks.dispenser, 0, 3);
        IInventory chestInventory = (IInventory) chest;
        IInventory neighbor = (IInventory) world.getTileEntity(BASE_X + 4, BASE_Y, BASE_Z + 1);
        chestInventory.setInventorySlotContents(0, new ItemStack(Blocks.stone, 5));
        Object[] pushed = call(peripheral, "pushItem", "south", 1, 2, 1);
        check(
            "decorated chest pushes into the adjacent inventory",
            pushed != null && ((Number) pushed[0]).intValue() == 2
                && neighbor.getStackInSlot(0) != null
                && neighbor.getStackInSlot(0).stackSize == 2
                && chestInventory.getStackInSlot(0).stackSize == 3);
        Object[] pulled = call(peripheral, "pullItem", "south", 1, 2, 1);
        check(
            "decorated chest pulls from the adjacent inventory",
            pulled != null && ((Number) pulled[0]).intValue() == 2
                && chestInventory.getStackInSlot(0).stackSize == 5
                && neighbor.getStackInSlot(0) == null);

        ItemStack sword = new ItemStack(Items.diamond_sword);
        sword.addEnchantment(Enchantment.sharpness, 3);
        ItemStack pickaxe = new ItemStack(Items.diamond_pickaxe);
        ItemStack book = new ItemStack(Items.enchanted_book);
        ((ItemEnchantedBook) book.getItem())
            .addEnchantment(book, new net.minecraft.enchantment.EnchantmentData(Enchantment.sharpness, 2));
        chestInventory.setInventorySlotContents(2, sword);
        chestInventory.setInventorySlotContents(3, pickaxe);
        chestInventory.setInventorySlotContents(4, new ItemStack(Items.coal));
        chestInventory.setInventorySlotContents(5, new ItemStack(Items.diamond));
        chestInventory.setInventorySlotContents(6, book);
        chestInventory.setInventorySlotContents(7, ComputerItemFactory.create(123, "control", ComputerFamily.Advanced));

        Map<?, ?> swordMeta = itemMeta(peripheral, 3);
        check(
            "vanilla metadata: sword enchantments",
            swordMeta != null && swordMeta.get("ench") instanceof Map
                && !((Map<?, ?>) swordMeta.get("ench")).isEmpty());
        check("vanilla metadata: sword material", swordMeta != null && swordMeta.get("sword") instanceof Map);
        Map<?, ?> pickaxeMeta = itemMeta(peripheral, 4);
        check(
            "vanilla metadata: pickaxe tool classes",
            pickaxeMeta != null && pickaxeMeta.get("tool_class") instanceof Map);
        check("vanilla metadata: pickaxe material", pickaxeMeta != null && pickaxeMeta.get("tool") instanceof Map);
        Map<?, ?> coalMeta = itemMeta(peripheral, 5);
        check(
            "vanilla metadata: coal burn time",
            coalMeta != null && coalMeta.get("burn_time") instanceof Number
                && ((Number) coalMeta.get("burn_time")).intValue() > 0);
        Map<?, ?> diamondMeta = itemMeta(peripheral, 6);
        check(
            "vanilla metadata: diamond ore dictionary",
            diamondMeta != null && diamondMeta.get("ore_dict") instanceof Map
                && !((Map<?, ?>) diamondMeta.get("ore_dict")).isEmpty());
        Map<?, ?> bookMeta = itemMeta(peripheral, 7);
        check(
            "vanilla metadata: enchanted book contents",
            bookMeta != null && bookMeta.get("enchanted_book") instanceof Map
                && !((Map<?, ?>) bookMeta.get("enchanted_book")).isEmpty());
        Map<?, ?> computerMeta = itemMeta(peripheral, 8);
        check(
            "ComputerCraft metadata: computer id and label",
            computerMeta != null && computerMeta.get("computer") instanceof Map
                && Integer.valueOf(123)
                    .equals(((Map<?, ?>) computerMeta.get("computer")).get("id"))
                && "control".equals(((Map<?, ?>) computerMeta.get("computer")).get("label")));
    }

    private static Map<?, ?> itemMeta(IPeripheral peripheral, int slot) {
        Object[] result = call(peripheral, "getItemMeta", slot);
        return result != null && result[0] instanceof Map ? (Map<?, ?>) result[0] : null;
    }

    /**
     * Case 3: the documented fallback. The config flag is flipped after ComputerCraft init, so this asserts the
     * behaviour an old pack sees: inventory remains native, the decorator still adds its method.
     */
    private static void checkGenericProviderLastFallback(World world) {
        boolean previous = ComputerCraft.peripheralGenericProviderLast;
        try {
            ComputerCraft.peripheralGenericProviderLast = false;
            IPeripheral peripheral = resolve(world, BASE_X + 4, 2);
            check("genericProviderLast=false still resolves a peripheral", peripheral != null);
            if (peripheral != null) {
                check("genericProviderLast=false keeps inventory primary", "inventory".equals(peripheral.getType()));
                check(
                    "genericProviderLast=false still applies the decorator",
                    java.util.Arrays.asList(peripheral.getMethodNames())
                        .contains("getChestTag"));
            }
        } finally {
            ComputerCraft.peripheralGenericProviderLast = previous;
        }
    }

    /**
     * Case 4: a vanilla furnace keeps its native inventory type and gains the generic inventory + machine methods.
     * The provider still does not claim it; the decorator extends what ComputerCraft resolved.
     */
    private static void checkFurnaceGetsGenericMachineAndInventory(World world) {
        place(world, BASE_X + 8, Blocks.furnace);
        IPeripheral peripheral = resolve(world, BASE_X + 8, 2);
        check("furnace resolves", peripheral != null);
        if (peripheral == null) {
            return;
        }

        check("furnace keeps inventory primary type", "inventory".equals(peripheral.getType()));
        List<String> methods = java.util.Arrays.asList(peripheral.getMethodNames());
        check("furnace keeps size()", methods.contains("size"));
        check("furnace gained generic find()", methods.contains("find"));
        check("furnace gained machine isRunning()", methods.contains("isRunning"));
        check("furnace gained machine getProgress()", methods.contains("getProgress"));
        check("furnace gained machine getProgressTime()", methods.contains("getProgressTime"));
        check("furnace gained machine getMachineType()", methods.contains("getMachineType"));

        check("furnace is multi-typed", peripheral instanceof IMultiTypePeripheral);
        if (peripheral instanceof IMultiTypePeripheral) {
            List<String> types = java.util.Arrays.asList(((IMultiTypePeripheral) peripheral).getTypes());
            check("furnace reports inventory and machine", types.contains("inventory") && types.contains("machine"));
        }

        Object[] running = call(peripheral, "isRunning");
        check("furnace isRunning returns false", running != null && Boolean.FALSE.equals(running[0]));
        Object[] progress = call(peripheral, "getProgress");
        check(
            "furnace getProgress returns 0",
            progress != null && Integer.valueOf(0)
                .equals(progress[0]));
        Object[] progressTime = call(peripheral, "getProgressTime");
        check(
            "furnace getProgressTime returns current/total",
            progressTime != null && progressTime[0] instanceof Map
                && Integer.valueOf(200)
                    .equals(((Map<?, ?>) progressTime[0]).get("total")));
        Object[] machineType = call(peripheral, "getMachineType");
        check(
            "furnace machine type is vanilla_furnace",
            machineType != null && "vanilla_furnace".equals(machineType[0]));

        check("furnace did not gain the chest-only method", !methods.contains("getChestTag"));
    }

    private static void checkBrewingStandGetsMachineAndInventory(World world) {
        int x = BASE_X + 54;
        world.setBlock(x, BASE_Y, BASE_Z, Blocks.brewing_stand, 0, 3);
        TileEntity tile = world.getTileEntity(x, BASE_Y, BASE_Z);
        check("brewing stand tile exists", tile instanceof TileEntityBrewingStand);
        if (!(tile instanceof TileEntityBrewingStand)) {
            return;
        }
        TileEntityBrewingStand stand = (TileEntityBrewingStand) tile;
        try {
            java.lang.reflect.Field field = TileEntityBrewingStand.class.getDeclaredField("brewTime");
            field.setAccessible(true);
            field.setInt(stand, 200);
        } catch (Exception e) {
            check("brewing stand progress fixture", false);
            return;
        }

        IPeripheral peripheral = resolve(world, x, 2);
        check("brewing stand resolves", peripheral != null);
        if (peripheral == null) {
            return;
        }
        check("brewing stand keeps inventory primary", "inventory".equals(peripheral.getType()));
        List<String> methods = java.util.Arrays.asList(peripheral.getMethodNames());
        check("brewing stand keeps size()", methods.contains("size"));
        check("brewing stand gains machine isRunning()", methods.contains("isRunning"));
        check("brewing stand gains machine getBrewTime()", methods.contains("getBrewTime"));
        check("brewing stand gains machine getProgress()", methods.contains("getProgress"));
        check("brewing stand gains machine getProgressTime()", methods.contains("getProgressTime"));
        check("brewing stand gains machine getMachineType()", methods.contains("getMachineType"));
        if (peripheral instanceof IMultiTypePeripheral) {
            List<String> types = java.util.Arrays.asList(((IMultiTypePeripheral) peripheral).getTypes());
            check(
                "brewing stand reports inventory and machine",
                types.contains("inventory") && types.contains("machine"));
        }

        Object[] running = call(peripheral, "isRunning");
        check("brewing stand isRunning is true", running != null && Boolean.TRUE.equals(running[0]));
        Object[] brewTime = call(peripheral, "getBrewTime");
        check(
            "brewing stand raw brew time is 200",
            brewTime != null && Integer.valueOf(200)
                .equals(brewTime[0]));
        Object[] progress = call(peripheral, "getProgress");
        check(
            "brewing stand progress is 50",
            progress != null && Integer.valueOf(50)
                .equals(progress[0]));
        Object[] progressTime = call(peripheral, "getProgressTime");
        check(
            "brewing stand progress time is elapsed/total",
            progressTime != null && progressTime[0] instanceof Map
                && Integer.valueOf(200)
                    .equals(((Map<?, ?>) progressTime[0]).get("current"))
                && Integer.valueOf(400)
                    .equals(((Map<?, ?>) progressTime[0]).get("total"))
                && Integer.valueOf(200)
                    .equals(((Map<?, ?>) progressTime[0]).get("brewTime")));
        Object[] machineType = call(peripheral, "getMachineType");
        check(
            "brewing stand machine type is vanilla_brewing_stand",
            machineType != null && "vanilla_brewing_stand".equals(machineType[0]));
    }

    private static void place(World world, int x, Block block) {
        world.setBlock(x, BASE_Y, BASE_Z, block);
    }

    private static IPeripheral resolve(World world, int x, int side) {
        return ComputerCraft.getPeripheralAt(world, x, BASE_Y, BASE_Z, side);
    }

    private static Object[] call(IPeripheral peripheral, String method, Object... args) {
        int index = java.util.Arrays.asList(peripheral.getMethodNames())
            .indexOf(method);
        if (index < 0) {
            return null;
        }
        try {
            return peripheral.callMethod(null, null, index, args);
        } catch (Exception e) {
            System.out.println(FAIL + method + " threw " + e);
            return null;
        }
    }

    private static Object[] callExpectError(IPeripheral peripheral, String method, Object... args) {
        int index = java.util.Arrays.asList(peripheral.getMethodNames())
            .indexOf(method);
        if (index < 0) {
            return null;
        }
        try {
            return peripheral.callMethod(null, null, index, args);
        } catch (Exception expected) {
            return null;
        }
    }

    public static void check(String name, boolean ok) {
        checks++;
        if (ok) {
            System.out.println(PASS + name);
        } else {
            failures++;
            System.out.println(FAIL + name);
        }
    }

    /**
     * Case 5: the sensor block is claimed by our provider and exposes entity, player, block and range methods.
     */
    private static void checkSensor(World world) {
        Block sensor = ContentRegistry.sensor;
        check("sensor block registered", sensor != null);
        if (sensor == null) {
            return;
        }

        world.getWorldInfo()
            .setRaining(false);
        world.getWorldInfo()
            .setThundering(false);

        int x = BASE_X + 12;
        place(world, x, sensor);
        TileEntity sensorTile = world.getTileEntity(x, BASE_Y, BASE_Z);
        if (sensorTile instanceof TileSensor) {
            // The dev world is reused; reset the tile range so this check does not inherit a prior run.
            ((TileSensor) sensorTile).setSensorRange(Config.sensorRange);
        }
        IPeripheral peripheral = resolve(world, x, 2);
        check("sensor block resolves", peripheral != null);
        if (peripheral == null) {
            return;
        }
        check("sensor block type is sensor", "sensor".equals(peripheral.getType()));
        if (peripheral instanceof IMultiTypePeripheral) {
            List<String> types = java.util.Arrays.asList(((IMultiTypePeripheral) peripheral).getTypes());
            check("sensor reports the playerSensor legacy alias", types.contains("playerSensor"));
        }
        List<String> methods = java.util.Arrays.asList(peripheral.getMethodNames());
        check("sensor exposes getEntityIds", methods.contains("getEntityIds"));
        check("sensor exposes getPlayers", methods.contains("getPlayers"));
        check("sensor exposes sonicScan", methods.contains("sonicScan"));
        check("sensor exposes getRange", methods.contains("getRange"));

        Object[] types = call(peripheral, "getEntityTypes");
        check(
            "sensor entity types include mob",
            types != null && types[0] instanceof Map && ((Map<?, ?>) types[0]).containsValue("mob"));

        EntityPig pig = new EntityPig(world);
        pig.setPosition(x + 2.5D, BASE_Y + 0.5D, BASE_Z + 0.5D);
        world.spawnEntityInWorld(pig);
        int pigId = pig.getEntityId();

        Object[] ids = call(peripheral, "getEntityIds", "mob");
        check(
            "sensor finds the spawned mob",
            ids != null && ids[0] instanceof Map && ((Map<?, ?>) ids[0]).containsValue(pigId));

        Object[] filtered = call(peripheral, "getEntityIds", "mob", pig.getCommandSenderName());
        check(
            "sensor filters entity ids by name",
            filtered != null && filtered[0] instanceof Map && ((Map<?, ?>) filtered[0]).containsValue(pigId));

        Object[] closest = call(peripheral, "getClosestEntity", "mob");
        check(
            "sensor returns the closest entity",
            closest != null && closest[0] instanceof Map
                && Integer.valueOf(pigId)
                    .equals(((Map<?, ?>) closest[0]).get("id")));

        Object[] canSee = call(peripheral, "canSeeEntity", pigId, "mob");
        check("sensor line of sight reaches the mob", canSee != null && Boolean.TRUE.equals(canSee[0]));

        world.setBlock(x + 1, BASE_Y, BASE_Z, Blocks.stone);
        Object[] blocked = call(peripheral, "canSeeEntity", pigId, "mob");
        check("sensor line of sight is blocked by stone", blocked != null && Boolean.FALSE.equals(blocked[0]));
        world.setBlockToAir(x + 1, BASE_Y, BASE_Z);

        EntityItem itemEntity = new EntityItem(
            world,
            x + 1.5D,
            BASE_Y + 0.5D,
            BASE_Z + 0.5D,
            new ItemStack(Items.diamond, 2));
        world.spawnEntityInWorld(itemEntity);
        Object[] itemIds = call(peripheral, "getEntityIds", "item");
        check(
            "sensor finds the spawned item entity",
            itemIds != null && itemIds[0] instanceof Map
                && ((Map<?, ?>) itemIds[0]).containsValue(itemEntity.getEntityId()));
        Object[] itemData = call(peripheral, "getEntityData", itemEntity.getEntityId(), "item");
        check(
            "sensor item data includes the OPCore item table",
            itemData != null && itemData[0] instanceof Map
                && ((Map<?, ?>) itemData[0]).get("item") instanceof Map
                && ((Map<?, ?>) ((Map<?, ?>) itemData[0]).get("item")).get("stack") instanceof Map);
        check(
            "sensor rejects an entity with the wrong type",
            callExpectError(peripheral, "getEntityData", pigId, "item") == null);

        Object[] allTypes = call(peripheral, "getEntityTypes");
        check(
            "sensor entity types include item and minecart",
            allTypes != null && allTypes[0] instanceof Map
                && ((Map<?, ?>) allTypes[0]).containsValue("item")
                && ((Map<?, ?>) allTypes[0]).containsValue("minecart"));

        Object[] closestPlayer = call(peripheral, "getClosestPlayer");
        check("sensor has no player to return", closestPlayer != null && closestPlayer[0] == null);
        Object[] canSeePlayer = call(peripheral, "canSeePlayer", "Nobody");
        check("sensor cannot see an absent player", canSeePlayer != null && Boolean.FALSE.equals(canSeePlayer[0]));

        Object[] sense = call(peripheral, "sense");
        boolean senseFound = false;
        if (sense != null && sense[0] instanceof Map) {
            for (Object value : ((Map<?, ?>) sense[0]).values()) {
                if (value instanceof Map && Integer.valueOf(pigId)
                    .equals(((Map<?, ?>) value).get("id"))) {
                    senseFound = true;
                }
            }
        }
        check("sensor sense includes the spawned mob", senseFound);

        Object[] byName = call(peripheral, "getEntityByName", pig.getCommandSenderName());
        check(
            "sensor finds an entity by name",
            byName != null && byName[0] instanceof Map
                && Integer.valueOf(pigId)
                    .equals(((Map<?, ?>) byName[0]).get("id")));

        Object[] byUuid = call(
            peripheral,
            "getEntityByUUID",
            pig.getUniqueID()
                .toString());
        check(
            "sensor finds an entity by UUID",
            byUuid != null && byUuid[0] instanceof Map
                && Integer.valueOf(pigId)
                    .equals(((Map<?, ?>) byUuid[0]).get("id")));

        Object[] players = call(peripheral, "getPlayersInRange", 5);
        check("sensor getPlayersInRange returns a table", players != null && players[0] instanceof Map);
        Object[] anyPlayer = call(peripheral, "isPlayersInRange", 5);
        check(
            "sensor isPlayersInRange is false with no players",
            anyPlayer != null && Boolean.FALSE.equals(anyPlayer[0]));
        Object[] cubic = call(peripheral, "getPlayersInCubic", 2, 2, 2);
        check("sensor getPlayersInCubic returns a table", cubic != null && cubic[0] instanceof Map);

        Object[] data = call(peripheral, "getEntityData", pigId, "mob");
        check(
            "sensor returns entity data",
            data != null && data[0] instanceof Map
                && ((Map<?, ?>) data[0]).get("id")
                    .equals(pigId));
        check(
            "sensor entity data has an OPCore position table",
            data != null && data[0] instanceof Map
                && ((Map<?, ?>) data[0]).get("position") instanceof Map
                && ((Map<?, ?>) ((Map<?, ?>) data[0]).get("position")).get("x") instanceof Number);
        check(
            "sensor entity data has pig metadata",
            data != null && data[0] instanceof Map
                && ((Map<?, ?>) data[0]).get("pig") instanceof Map
                && ((Map<?, ?>) ((Map<?, ?>) data[0]).get("pig")).containsKey("isSaddled"));
        check(
            "sensor entity data has living metadata",
            data != null && data[0] instanceof Map
                && ((Map<?, ?>) data[0]).get("living") instanceof Map
                && ((Map<?, ?>) ((Map<?, ?>) data[0]).get("living")).get("health") instanceof Number);

        world.setBlock(x + 1, BASE_Y, BASE_Z, Blocks.stone, 2, 3);
        Object[] target = call(peripheral, "sonicScanTarget", 1, 0, 0);
        check(
            "sensor describes a known block",
            target != null && target[0] instanceof Map
                && "SOLID".equals(((Map<?, ?>) target[0]).get("type"))
                && "minecraft:stone".equals(((Map<?, ?>) target[0]).get("name"))
                && Integer.valueOf(2)
                    .equals(((Map<?, ?>) target[0]).get("meta")));
        Object[] scan = call(peripheral, "sonicScan");
        boolean scanHasStone = false;
        if (scan != null && scan[0] instanceof Map) {
            for (Object value : ((Map<?, ?>) scan[0]).values()) {
                if (value instanceof Map && Integer.valueOf(1)
                    .equals(((Map<?, ?>) value).get("x"))
                    && Integer.valueOf(0)
                        .equals(((Map<?, ?>) value).get("y"))
                    && Integer.valueOf(0)
                        .equals(((Map<?, ?>) value).get("z"))) {
                    scanHasStone = true;
                }
            }
        }
        check("sensor sonicScan includes a nearby block", scanHasStone);
        world.setBlockToAir(x + 1, BASE_Y, BASE_Z);
        Object[] ownBlock = call(peripheral, "sonicScanTarget", 0, 0, 0);
        check("sensor excludes its own block", ownBlock != null && ownBlock[0] == null);

        Object[] range = call(peripheral, "getRange");
        check(
            "sensor reports its range",
            range != null && Integer.valueOf(5)
                .equals(range[0]));
        Object[] changed = call(peripheral, "setRange", 3);
        check("sensor setRange returns true", changed != null && Boolean.TRUE.equals(changed[0]));
        Object[] smaller = call(peripheral, "getRange");
        check(
            "sensor range is clamped/set to 3",
            smaller != null && Integer.valueOf(3)
                .equals(smaller[0]));

        Object[] clampedLowRequest = call(peripheral, "setRange", 0);
        check("sensor setRange clamps zero", clampedLowRequest != null && Boolean.TRUE.equals(clampedLowRequest[0]));
        Object[] clampedLow = call(peripheral, "getRange");
        check(
            "sensor range clamps to one",
            clampedLow != null && Integer.valueOf(1)
                .equals(clampedLow[0]));
        Object[] sameLow = call(peripheral, "setRange", 0);
        check("sensor setRange reports an unchanged range", sameLow != null && Boolean.FALSE.equals(sameLow[0]));
        check(
            "sensor rejects entity data outside the current range",
            callExpectError(peripheral, "getEntityData", pigId, "mob") == null);

        Object[] tooLarge = call(peripheral, "setRange", 999);
        check("sensor setRange clamps the maximum", tooLarge != null && Boolean.TRUE.equals(tooLarge[0]));
        Object[] clampedHigh = call(peripheral, "getRange");
        check(
            "sensor range clamps to the configured maximum",
            clampedHigh != null && Integer.valueOf(5)
                .equals(clampedHigh[0]));

        int oldStormRange = Config.sensorStormRange;
        boolean oldRaining = world.getWorldInfo()
            .isRaining();
        boolean oldThundering = world.getWorldInfo()
            .isThundering();
        float oldRainStrength = world.rainingStrength;
        float oldThunderStrength = world.thunderingStrength;
        float oldPrevRainStrength = world.prevRainingStrength;
        float oldPrevThunderStrength = world.prevThunderingStrength;
        try {
            Config.sensorStormRange = 3;
            world.getWorldInfo()
                .setRaining(true);
            world.getWorldInfo()
                .setThundering(true);
            world.rainingStrength = 1.0F;
            world.thunderingStrength = 1.0F;
            world.prevRainingStrength = 1.0F;
            world.prevThunderingStrength = 1.0F;
            int stormRange = sensorTile instanceof TileSensor ? ((TileSensor) sensorTile).getSensorRange() : -1;
            check("sensor uses storm range during a thunderstorm", stormRange == 3);
        } finally {
            Config.sensorStormRange = oldStormRange;
            world.getWorldInfo()
                .setRaining(oldRaining);
            world.getWorldInfo()
                .setThundering(oldThundering);
            world.rainingStrength = oldRainStrength;
            world.thunderingStrength = oldThunderStrength;
            world.prevRainingStrength = oldPrevRainStrength;
            world.prevThunderingStrength = oldPrevThunderStrength;
        }

        Object[] invalidPlayers = callExpectError(peripheral, "getPlayersInRange", 0);
        check("sensor rejects a non-positive player range", invalidPlayers == null);
        Object[] invalidCubic = callExpectError(peripheral, "getPlayersInCubic", 0, 1, 1);
        check("sensor rejects a non-positive cubic extent", invalidCubic == null);
        Object[] missingPlayer = callExpectError(peripheral, "getPlayerPos", "Nobody");
        check("sensor rejects an absent player position", missingPlayer == null);
        Object[] missingName = call(peripheral, "getEntityByName", "NoSuchEntity");
        check("sensor returns nil for an unknown entity name", missingName != null && missingName[0] == null);
        Object[] missingUuid = call(peripheral, "getEntityByUUID", "00000000-0000-0000-0000-000000000000");
        check("sensor returns nil for an unknown entity uuid", missingUuid != null && missingUuid[0] == null);

        if (sensorTile instanceof TileSensor) {
            ((TileSensor) sensorTile).setSensorRange(3);
            NBTTagCompound sensorNbt = new NBTTagCompound();
            ((TileSensor) sensorTile).writeToNBT(sensorNbt);
            TileSensor loaded = new TileSensor();
            loaded.readFromNBT(sensorNbt);
            check("sensor range survives NBT round-trip", loaded.getSensorRange() == 3);
        }

        if (sensorTile instanceof TileSensor) {
            boolean oldRedstone = Config.sensorRedstone;
            try {
                Config.sensorRedstone = true;
                ((TileSensor) sensorTile).updateEntity();
                check(
                    "sensor emits redstone with a living entity in range",
                    ContentRegistry.sensor.isProvidingWeakPower(world, x, BASE_Y, BASE_Z, 0) == 15);
            } finally {
                Config.sensorRedstone = oldRedstone;
            }
        }

        pig.setDead();
        itemEntity.setDead();

        if (sensorTile instanceof TileSensor) {
            boolean oldRedstone = Config.sensorRedstone;
            try {
                Config.sensorRedstone = true;
                ((TileSensor) sensorTile).updateEntity();
                check(
                    "sensor stops emitting redstone after the entity leaves",
                    ContentRegistry.sensor.isProvidingWeakPower(world, x, BASE_Y, BASE_Z, 0) == 0);
            } finally {
                Config.sensorRedstone = oldRedstone;
            }
        }
    }

    /**
     * The vanilla note block gets a stateful adapter; CC's speaker remains the arbitrary-sound surface.
     */
    private static void checkNoteBlockAdapter(World world) {
        int x = BASE_X + 50;
        world.setBlock(x, BASE_Y - 1, BASE_Z, Blocks.stone);
        world.setBlock(x, BASE_Y, BASE_Z, Blocks.noteblock);
        world.setBlockToAir(x, BASE_Y + 1, BASE_Z);

        IPeripheral peripheral = resolve(world, x, 2);
        check("vanilla note block resolves", peripheral != null);
        if (peripheral == null) {
            return;
        }
        check("vanilla note block type is note_block", "note_block".equals(peripheral.getType()));
        if (peripheral instanceof IMultiTypePeripheral) {
            List<String> types = java.util.Arrays.asList(((IMultiTypePeripheral) peripheral).getTypes());
            check("note block reports the noteBlock legacy alias", types.contains("noteBlock"));
        }
        List<String> methods = java.util.Arrays.asList(peripheral.getMethodNames());
        check("note block exposes getNote", methods.contains("getNote"));
        check("note block exposes setNote", methods.contains("setNote"));
        check("note block exposes changeNote", methods.contains("changeNote"));
        check("note block exposes getInstrument", methods.contains("getInstrument"));
        check("note block exposes playNote", methods.contains("playNote"));
        check("note block exposes the OpenPeripheral setPitch alias", methods.contains("setPitch"));
        check("note block exposes the OpenPeripheral triggerNote alias", methods.contains("triggerNote"));

        Object[] initial = call(peripheral, "getNote");
        check(
            "note block starts at note 0",
            initial != null && Integer.valueOf(0)
                .equals(initial[0]));
        Object[] set = call(peripheral, "setNote", 12);
        check("note block setNote succeeds", set != null && Boolean.TRUE.equals(set[0]));
        Object[] stored = call(peripheral, "getNote");
        check(
            "note block stores the new note",
            stored != null && Integer.valueOf(12)
                .equals(stored[0]));
        Object[] changed = call(peripheral, "changeNote");
        check(
            "note block changeNote returns the next note",
            changed != null && Integer.valueOf(13)
                .equals(changed[0]));
        Object[] pitched = call(peripheral, "setPitch", 12);
        check("note block setPitch alias works", pitched != null && Boolean.TRUE.equals(pitched[0]));
        Object[] incremented = call(peripheral, "incrementPitch");
        check(
            "note block incrementPitch alias works",
            incremented != null && Integer.valueOf(13)
                .equals(incremented[0]));

        Object[] instrument = call(peripheral, "getInstrument");
        check("note block reads the stone instrument", instrument != null && "basedrum".equals(instrument[0]));
        Object[] instrumentId = call(peripheral, "getInstrumentId");
        check(
            "note block reads the stone instrument id",
            instrumentId != null && Integer.valueOf(1)
                .equals(instrumentId[0]));
        Object[] played = call(peripheral, "playNote");
        check("note block plays with air above", played != null && Boolean.TRUE.equals(played[0]));
        Object[] triggered = call(peripheral, "triggerNote");
        check("note block triggerNote alias works", triggered != null && Boolean.TRUE.equals(triggered[0]));

        world.setBlock(x, BASE_Y + 1, BASE_Z, Blocks.stone);
        Object[] blocked = call(peripheral, "playNote");
        check("note block refuses to play with a block above", blocked != null && Boolean.FALSE.equals(blocked[0]));
        check("note block rejects note 25", callExpectError(peripheral, "setNote", 25) == null);

        world.setBlockToAir(x, BASE_Y + 1, BASE_Z);
        world.setBlockToAir(x, BASE_Y, BASE_Z);
        world.setBlockToAir(x, BASE_Y - 1, BASE_Z);
    }

    /**
     * The turtle upgrade is registered under the stable id 402 and uses the sensor block as its crafting item.
     */
    private static void checkSensorTurtleUpgrade(World world) {
        ITurtleUpgrade upgrade = ComputerCraft.getTurtleUpgrade(402);
        check("sensor turtle upgrade is registered", upgrade != null);
        if (upgrade == null) {
            return;
        }
        check("sensor turtle upgrade is a peripheral", upgrade.getType() == TurtleUpgradeType.Peripheral);
        check(
            "sensor turtle upgrade adjective is set",
            upgrade.getUnlocalisedAdjective()
                .contains("sensor"));
        check("sensor turtle upgrade has a crafting item", upgrade.getCraftingItem() != null);
        if (upgrade.getCraftingItem() != null && ContentRegistry.sensor != null) {
            check(
                "sensor turtle upgrade uses the sensor block",
                upgrade.getCraftingItem()
                    .getItem() == Item.getItemFromBlock(ContentRegistry.sensor));
        }

        int x = BASE_X + 16;
        world.setBlock(x, BASE_Y, BASE_Z, ComputerCraft.Blocks.turtle, 0, 3);
        TileEntity tile = world.getTileEntity(x, BASE_Y, BASE_Z);
        check("sensor turtle tile is created", tile instanceof TileTurtle);
        if (tile instanceof TileTurtle) {
            TileTurtle turtle = (TileTurtle) tile;
            turtle.createServerComputer();
            turtle.updateEntity();
            dan200.computercraft.api.turtle.ITurtleAccess access = turtle.getAccess();
            access.setUpgrade(TurtleSide.Left, upgrade);
            IPeripheral peripheral = access.getPeripheral(TurtleSide.Left);
            check("sensor turtle upgrade creates a peripheral", peripheral != null);
            if (peripheral != null) {
                check("sensor turtle peripheral type is sensor", "sensor".equals(peripheral.getType()));
                Object[] range = call(peripheral, "getRange");
                check(
                    "sensor turtle range is readable",
                    range != null && Integer.valueOf(5)
                        .equals(range[0]));

                Object[] changed = call(peripheral, "setRange", 3);
                check("sensor turtle setRange works", changed != null && Boolean.TRUE.equals(changed[0]));
                Object[] stored = call(peripheral, "getRange");
                check(
                    "sensor turtle range persists",
                    stored != null && Integer.valueOf(3)
                        .equals(stored[0]));
                Object[] clamped = call(peripheral, "setRange", 999);
                check("sensor turtle range clamps high", clamped != null && Boolean.TRUE.equals(clamped[0]));
                Object[] maximum = call(peripheral, "getRange");
                check(
                    "sensor turtle range uses the maximum",
                    maximum != null && Integer.valueOf(5)
                        .equals(maximum[0]));
                check(
                    "sensor turtle stores its range in upgrade NBT",
                    access.getUpgradeNBTData(TurtleSide.Left)
                        .getInteger("fuzziperipherals:sensor_range") == 5);

                EntityPig turtlePig = new EntityPig(world);
                turtlePig.setPosition(x + 2.5D, BASE_Y + 0.5D, BASE_Z + 0.5D);
                world.spawnEntityInWorld(turtlePig);
                Object[] mobs = call(peripheral, "getEntityIds", "mob");
                check(
                    "sensor turtle finds a nearby mob",
                    mobs != null && mobs[0] instanceof Map
                        && ((Map<?, ?>) mobs[0]).containsValue(turtlePig.getEntityId()));
                Object[] mobData = call(peripheral, "getEntityData", turtlePig.getEntityId(), "mob");
                check(
                    "sensor turtle returns nearby mob data",
                    mobData != null && mobData[0] instanceof Map
                        && Integer.valueOf(turtlePig.getEntityId())
                            .equals(((Map<?, ?>) mobData[0]).get("id")));
                turtlePig.setDead();
            }
        }
    }

    /**
     * Environment sensor: biome, weather, light, dimension, moon, slime and sleep checks.
     */
    private static void checkEnvironmentSensor(World world) {
        Block block = ContentRegistry.environmentSensor;
        check("environment sensor block registered", block != null);
        if (block == null) {
            return;
        }

        int x = BASE_X + 20;
        place(world, x, block);
        IPeripheral peripheral = resolve(world, x, 2);
        check("environment sensor resolves", peripheral != null);
        if (peripheral == null) {
            return;
        }

        check("environment sensor type is environment_sensor", "environment_sensor".equals(peripheral.getType()));
        List<String> methods = java.util.Arrays.asList(peripheral.getMethodNames());
        check("environment sensor exposes getBiome", methods.contains("getBiome"));
        check("environment sensor exposes getWeather", methods.contains("getWeather"));
        check("environment sensor exposes getSkyLight", methods.contains("getSkyLight"));
        check("environment sensor exposes getDimension", methods.contains("getDimension"));
        check("environment sensor exposes getBiomeId", methods.contains("getBiomeId"));
        check("environment sensor exposes getTemperature alias", methods.contains("getTemperature"));
        check("environment sensor exposes getSkyLightLevel alias", methods.contains("getSkyLightLevel"));
        check("environment sensor exposes getBlockLightLevel alias", methods.contains("getBlockLightLevel"));
        check("environment sensor exposes isRaining", methods.contains("isRaining"));
        check("environment sensor exposes isThunder", methods.contains("isThunder"));
        check("environment sensor exposes isSunny", methods.contains("isSunny"));
        check("environment sensor exposes hasSky", methods.contains("hasSky"));
        check("environment sensor exposes isMoon", methods.contains("isMoon"));
        check("environment sensor exposes canSleepPlayer", methods.contains("canSleepPlayer"));
        if (peripheral instanceof IMultiTypePeripheral) {
            check(
                "environment sensor reports the environmentScanner alias",
                java.util.Arrays.asList(((IMultiTypePeripheral) peripheral).getTypes())
                    .contains("environmentScanner"));
        }

        Object[] biome = call(peripheral, "getBiome");
        check(
            "environment sensor returns a biome",
            biome != null && biome[0] instanceof String && !((String) biome[0]).isEmpty());
        Object[] temp = call(peripheral, "getTemp");
        check("environment sensor returns a temperature", temp != null && temp[0] instanceof String);
        Object[] weather = call(peripheral, "getWeather");
        check(
            "environment sensor returns weather",
            weather != null
                && ("clear".equals(weather[0]) || "rain".equals(weather[0]) || "thunder".equals(weather[0])));
        Object[] sky = call(peripheral, "getSkyLight");
        check("environment sensor returns sky light", sky != null && sky[0] instanceof Number);
        Object[] blockLight = call(peripheral, "getBlockLight");
        check("environment sensor returns block light", blockLight != null && blockLight[0] instanceof Number);
        Object[] daylight = call(peripheral, "getDayLightLevel");
        check("environment sensor returns daylight", daylight != null && daylight[0] instanceof Number);
        Object[] dimension = call(peripheral, "getDimension");
        check(
            "environment sensor returns a dimension",
            dimension != null && Integer.valueOf(0)
                .equals(dimension[0]));
        Object[] dimensionName = call(peripheral, "getDimensionName");
        check(
            "environment sensor returns a dimension name",
            dimensionName != null && dimensionName[0] instanceof String && !((String) dimensionName[0]).isEmpty());
        Object[] isDimension = call(peripheral, "isDimension", "0");
        check("environment sensor matches its dimension", isDimension != null && Boolean.TRUE.equals(isDimension[0]));
        Object[] moon = call(peripheral, "getMoonId");
        check(
            "environment sensor returns a moon phase",
            moon != null && moon[0] instanceof Number
                && ((Number) moon[0]).intValue() >= 0
                && ((Number) moon[0]).intValue() <= 7);
        Object[] moonName = call(peripheral, "getMoonName");
        check("environment sensor returns a moon name", moonName != null && moonName[0] instanceof String);
        Object[] slime = call(peripheral, "isSlimeChunk");
        check("environment sensor returns slime chunk state", slime != null && slime[0] instanceof Boolean);
        Object[] sleep = call(peripheral, "canSleepHere");
        check("environment sensor returns sleep state", sleep != null && sleep[0] instanceof Boolean);
        Object[] phases = call(peripheral, "getMoonPhases");
        check(
            "environment sensor lists moon phases",
            phases != null && phases[0] instanceof Map && ((Map<?, ?>) phases[0]).size() == 8);

        Object[] biomeId = call(peripheral, "getBiomeId");
        check("environment sensor returns a biome id", biomeId != null && ((Number) biomeId[0]).intValue() >= 0);
        Object[] temperature = call(peripheral, "getTemperature");
        check(
            "environment sensor temperature alias agrees",
            temperature != null && temp != null && temperature[0].equals(temp[0]));
        Object[] skyAlias = call(peripheral, "getSkyLightLevel");
        check("environment sensor sky light alias agrees", skyAlias != null && skyAlias[0].equals(sky[0]));
        Object[] blockAlias = call(peripheral, "getBlockLightLevel");
        check("environment sensor block light alias agrees", blockAlias != null && blockAlias[0].equals(blockLight[0]));
        Object[] snow = call(peripheral, "isSnow");
        check("environment sensor returns snow capability", snow != null && snow[0] instanceof Boolean);
        Object[] hasSky = call(peripheral, "hasSky");
        check("environment sensor reports sky availability", hasSky != null && Boolean.TRUE.equals(hasSky[0]));
        Object[] wrongDimension = call(peripheral, "isDimension", "not-a-dimension");
        check(
            "environment sensor rejects a wrong dimension",
            wrongDimension != null && Boolean.FALSE.equals(wrongDimension[0]));
        Object[] dimensionByName = call(peripheral, "isDimension", (String) dimensionName[0]);
        check(
            "environment sensor matches its dimension by name",
            dimensionByName != null && Boolean.TRUE.equals(dimensionByName[0]));
        Object[] sleepPlayer = call(peripheral, "canSleepPlayer", "Nobody");
        check(
            "environment sensor rejects an absent sleeping player",
            sleepPlayer != null && Boolean.FALSE.equals(sleepPlayer[0]));

        if (world.getTileEntity(x, BASE_Y, BASE_Z) instanceof TileEnvironmentSensor) {
            check("environment sensor has its tile entity", true);
            TileEnvironmentSensor environment = (TileEnvironmentSensor) world.getTileEntity(x, BASE_Y, BASE_Z);
            EnvironmentAdapter adapter = new EnvironmentAdapter();
            check(
                "environment adapter and tile agree on biome",
                adapter.getBiome(environment)
                    .equals(biome[0]));

            boolean oldRaining = world.getWorldInfo()
                .isRaining();
            boolean oldThundering = world.getWorldInfo()
                .isThundering();
            float oldRainStrength = world.rainingStrength;
            float oldThunderStrength = world.thunderingStrength;
            float oldPrevRainStrength = world.prevRainingStrength;
            float oldPrevThunderStrength = world.prevThunderingStrength;
            long oldTime = world.getWorldTime();
            int oldSkylight = world.skylightSubtracted;
            try {
                world.getWorldInfo()
                    .setRaining(true);
                world.getWorldInfo()
                    .setThundering(false);
                world.rainingStrength = 1.0F;
                world.prevRainingStrength = 1.0F;
                world.thunderingStrength = 0.0F;
                world.prevThunderingStrength = 0.0F;
                check("environment adapter reports rain", adapter.isRaining(environment));
                check("environment adapter reports no thunder", !adapter.isThunder(environment));
                check("environment adapter weather is rain", "rain".equals(adapter.getWeather(environment)));
                check("environment adapter is not sunny in rain", !adapter.isSunny(environment));

                world.getWorldInfo()
                    .setThundering(true);
                world.thunderingStrength = 1.0F;
                world.prevThunderingStrength = 1.0F;
                check("environment adapter reports thunder", adapter.isThunder(environment));
                check("environment adapter weather is thunder", "thunder".equals(adapter.getWeather(environment)));
                check("environment adapter is not sunny in thunder", !adapter.isSunny(environment));

                world.getWorldInfo()
                    .setRaining(false);
                world.getWorldInfo()
                    .setThundering(false);
                world.rainingStrength = 0.0F;
                world.prevRainingStrength = 0.0F;
                world.thunderingStrength = 0.0F;
                world.prevThunderingStrength = 0.0F;
                check("environment adapter weather is clear", "clear".equals(adapter.getWeather(environment)));
                check("environment adapter is sunny when clear", adapter.isSunny(environment));

                world.setWorldTime(6000L);
                world.skylightSubtracted = world.calculateSkylightSubtracted(1.0F);
                check("environment adapter sees daytime", !adapter.canSleepHere(environment));
                world.setWorldTime(18000L);
                world.skylightSubtracted = world.calculateSkylightSubtracted(1.0F);
                check("environment adapter sees night", adapter.canSleepHere(environment));
                int moonId = adapter.getMoonId(environment);
                check("environment adapter moon id is valid", moonId >= 0 && moonId <= 7);
                check("environment adapter moon helper matches", adapter.isMoon(environment, moonId));
                check(
                    "environment adapter moon name is non-empty",
                    !adapter.getMoonName(environment)
                        .isEmpty());
                check(
                    "environment adapter matches its dimension name",
                    adapter.isDimension(environment, adapter.getDimensionName(environment)));
                check(
                    "environment adapter rejects a wrong dimension",
                    !adapter.isDimension(environment, "not-a-dimension"));
                check(
                    "environment adapter lists eight moon phases",
                    adapter.getMoonPhases(environment)
                        .size() == 8);
            } finally {
                world.getWorldInfo()
                    .setRaining(oldRaining);
                world.getWorldInfo()
                    .setThundering(oldThundering);
                world.rainingStrength = oldRainStrength;
                world.prevRainingStrength = oldPrevRainStrength;
                world.thunderingStrength = oldThunderStrength;
                world.prevThunderingStrength = oldPrevThunderStrength;
                world.setWorldTime(oldTime);
                world.skylightSubtracted = oldSkylight;
            }
        }

        ITurtleUpgrade upgrade = ComputerCraft.getTurtleUpgrade(410);
        check("environment turtle upgrade is registered", upgrade != null);
        if (upgrade != null) {
            check("environment turtle upgrade is a peripheral", upgrade.getType() == TurtleUpgradeType.Peripheral);
            check(
                "environment turtle upgrade uses the environment block",
                upgrade.getCraftingItem() != null && ContentRegistry.environmentSensor != null
                    && upgrade.getCraftingItem()
                        .getItem() == Item.getItemFromBlock(ContentRegistry.environmentSensor));
        }

        int turtleX = BASE_X + 18;
        world.setBlock(turtleX, BASE_Y, BASE_Z, ComputerCraft.Blocks.turtle, 0, 3);
        TileEntity turtleTile = world.getTileEntity(turtleX, BASE_Y, BASE_Z);
        if (upgrade != null && turtleTile instanceof TileTurtle) {
            TileTurtle turtle = (TileTurtle) turtleTile;
            turtle.createServerComputer();
            turtle.updateEntity();
            dan200.computercraft.api.turtle.ITurtleAccess access = turtle.getAccess();
            access.setUpgrade(TurtleSide.Left, upgrade);
            IPeripheral turtlePeripheral = access.getPeripheral(TurtleSide.Left);
            check("environment turtle upgrade creates a peripheral", turtlePeripheral != null);
            if (turtlePeripheral != null) {
                check(
                    "environment turtle peripheral type is environment_sensor",
                    "environment_sensor".equals(turtlePeripheral.getType()));
                Object[] turtleBiome = call(turtlePeripheral, "getBiome");
                check(
                    "environment turtle reads a biome",
                    turtleBiome != null && turtleBiome[0] instanceof String && !((String) turtleBiome[0]).isEmpty());
                Object[] turtleWeather = call(turtlePeripheral, "getWeather");
                check(
                    "environment turtle reads weather",
                    turtleWeather != null && ("clear".equals(turtleWeather[0]) || "rain".equals(turtleWeather[0])
                        || "thunder".equals(turtleWeather[0])));
                Object[] turtleDimension = call(turtlePeripheral, "getDimension");
                check(
                    "environment turtle reads its dimension",
                    turtleDimension != null && Integer.valueOf(0)
                        .equals(turtleDimension[0]));
            }
        }
    }

    /**
     * Computer Upgrade item: in-place computer family change, turtle replacement, gold cost and rollback.
     */
    private static void checkComputerUpgrade(World world) {
        Item upgradeItem = ContentRegistry.computerUpgrade;
        check("computer upgrade item registered", upgradeItem != null);
        if (upgradeItem == null) {
            return;
        }

        FakePlayer player = FakePlayerFactory.getMinecraft((net.minecraft.world.WorldServer) world);
        player.setSneaking(true);
        player.capabilities.isCreativeMode = true;
        clearInventory(player);

        // Computer: same tile, same ID/label/on-state, family changes in place.
        int cx = BASE_X + 24;
        world.setBlock(cx, BASE_Y, BASE_Z, ComputerCraft.Blocks.computer, 0, 3);
        TileEntity tile = world.getTileEntity(cx, BASE_Y, BASE_Z);
        check("upgrade computer tile exists", tile instanceof TileComputerBase);
        if (tile instanceof TileComputerBase) {
            TileComputerBase computerTile = (TileComputerBase) tile;
            computerTile.setComputerID(12345);
            computerTile.setLabel("upgrade-marker");
            ServerComputer oldServer = computerTile.createServerComputer();
            oldServer.turnOn();
            check("computer starts before upgrade", waitForComputerOn(oldServer, 2_000L));
            int oldId = computerTile.getComputer()
                .getID();
            String oldLabel = computerTile.getComputer()
                .getLabel();

            boolean used = upgradeItem
                .onItemUseFirst(new ItemStack(upgradeItem), player, world, cx, BASE_Y, BASE_Z, 1, 0.5F, 0.5F, 0.5F);
            check("computer upgrade applies", used);
            check("computer family becomes advanced", computerTile.getFamily() == ComputerFamily.Advanced);
            check("computer upgrade keeps the tile", world.getTileEntity(cx, BASE_Y, BASE_Z) == computerTile);
            check(
                "computer upgrade keeps the id",
                computerTile.getComputer()
                    .getID() == oldId);
            check(
                "computer upgrade keeps the label",
                oldLabel != null && oldLabel.equals(
                    computerTile.getComputer()
                        .getLabel()));
            ServerComputer server = (ServerComputer) computerTile.getComputer();
            check("computer upgrade leaves a running server computer on", waitForComputerOn(server, 2_000L));
            check(
                "computer is refused twice",
                !upgradeItem.onItemUseFirst(
                    new ItemStack(upgradeItem),
                    player,
                    world,
                    cx,
                    BASE_Y,
                    BASE_Z,
                    1,
                    0.5F,
                    0.5F,
                    0.5F));

            // A non-creative success consumes exactly one upgrade item.
            int nx = BASE_X + 25;
            world.setBlock(nx, BASE_Y, BASE_Z, ComputerCraft.Blocks.computer, 0, 3);
            player.capabilities.isCreativeMode = false;
            ItemStack consumed = new ItemStack(upgradeItem, 2);
            boolean consumedOk = upgradeItem
                .onItemUseFirst(consumed, player, world, nx, BASE_Y, BASE_Z, 1, 0.5F, 0.5F, 0.5F);
            check("non-creative computer upgrade applies", consumedOk);
            check("non-creative computer upgrade consumes one item", consumed.stackSize == 1);
            player.capabilities.isCreativeMode = true;

            // A creative success must not consume the held upgrade stack.
            int kx = BASE_X + 27;
            world.setBlock(kx, BASE_Y, BASE_Z, ComputerCraft.Blocks.computer, 0, 3);
            ItemStack creativeStack = new ItemStack(upgradeItem, 1);
            boolean creativeOk = upgradeItem
                .onItemUseFirst(creativeStack, player, world, kx, BASE_Y, BASE_Z, 1, 0.5F, 0.5F, 0.5F);
            check("creative computer upgrade applies", creativeOk);
            check("creative computer upgrade does not consume the item", creativeStack.stackSize == 1);

            // Config-disabled item must be a no-op.
            int dx = BASE_X + 29;
            world.setBlock(dx, BASE_Y, BASE_Z, ComputerCraft.Blocks.computer, 0, 3);
            boolean oldConfig = Config.computerUpgradeEnabled;
            try {
                Config.computerUpgradeEnabled = false;
                check(
                    "disabled computer upgrade is refused",
                    !upgradeItem.onItemUseFirst(
                        new ItemStack(upgradeItem),
                        player,
                        world,
                        dx,
                        BASE_Y,
                        BASE_Z,
                        1,
                        0.5F,
                        0.5F,
                        0.5F));
                check(
                    "disabled computer upgrade leaves the computer normal",
                    ((TileComputerBase) world.getTileEntity(dx, BASE_Y, BASE_Z)).getFamily() == ComputerFamily.Normal);
            } finally {
                Config.computerUpgradeEnabled = oldConfig;
            }

            // A permission provider can veto the target before any state changes.
            int px = BASE_X + 31;
            world.setBlock(px, BASE_Y, BASE_Z, ComputerCraft.Blocks.computer, 0, 3);
            ComputerCraft.registerPermissionProvider(new ITurtlePermissionProvider() {

                @Override
                public boolean isBlockEditable(World testWorld, int testX, int testY, int testZ) {
                    return !(testX == px && testY == BASE_Y && testZ == BASE_Z);
                }

                @Override
                public boolean isBlockEnterable(World testWorld, int testX, int testY, int testZ) {
                    return true;
                }
            });
            check(
                "protected computer upgrade is refused",
                !upgradeItem.onItemUseFirst(
                    new ItemStack(upgradeItem),
                    player,
                    world,
                    px,
                    BASE_Y,
                    BASE_Z,
                    1,
                    0.5F,
                    0.5F,
                    0.5F));
            check(
                "protected computer remains normal",
                ((TileComputerBase) world.getTileEntity(px, BASE_Y, BASE_Z)).getFamily() == ComputerFamily.Normal);
        }

        // Turtle: creative upgrade; transfer fuel and an installed peripheral upgrade.
        int tx = BASE_X + 26;
        world.setBlock(tx, BASE_Y, BASE_Z, ComputerCraft.Blocks.turtle, 0, 3);
        TileEntity turtleTile = world.getTileEntity(tx, BASE_Y, BASE_Z);
        check("upgrade turtle tile exists", turtleTile instanceof TileTurtle);
        if (turtleTile instanceof TileTurtle) {
            TileTurtle turtle = (TileTurtle) turtleTile;
            turtle.createServerComputer();
            turtle.updateEntity();
            turtle.setComputerID(23456);
            turtle.setLabel("turtle-marker");
            turtle.setInventorySlotContents(4, new ItemStack(Items.diamond, 3));
            turtle.getAccess()
                .setFuelLevel(42);
            turtle.getAccess()
                .setUpgrade(TurtleSide.Left, new TurtleUpgradeSensor());
            turtle.getAccess()
                .setDyeColour(Colour.Red.ordinal());
            ((TurtleBrain) turtle.getAccess()).setOverlay(
                new ResourceLocation("fuzziperipherals", "test_overlay"),
                new ResourceLocation("fuzziperipherals", "test_hat"));

            boolean used = upgradeItem
                .onItemUseFirst(new ItemStack(upgradeItem), player, world, tx, BASE_Y, BASE_Z, 1, 0.5F, 0.5F, 0.5F);
            check("turtle upgrade applies", used);
            check(
                "turtle block becomes advanced",
                world.getBlock(tx, BASE_Y, BASE_Z) == ComputerCraft.Blocks.turtleAdvanced);
            TileEntity upgradedTile = world.getTileEntity(tx, BASE_Y, BASE_Z);
            check("upgraded turtle tile exists", upgradedTile instanceof TileTurtle);
            if (upgradedTile instanceof TileTurtle) {
                TileTurtle upgraded = (TileTurtle) upgradedTile;
                check("turtle family becomes advanced", upgraded.getFamily() == ComputerFamily.Advanced);
                check(
                    "turtle keeps fuel",
                    upgraded.getAccess()
                        .getFuelLevel() == 42);
                check(
                    "turtle keeps its peripheral upgrade",
                    upgraded.getAccess()
                        .getUpgrade(TurtleSide.Left) instanceof TurtleUpgradeSensor);
                check(
                    "turtle keeps its computer id",
                    upgraded.getComputer()
                        .getID() == 23456);
                check(
                    "turtle keeps its label",
                    "turtle-marker".equals(
                        upgraded.getComputer()
                            .getLabel()));
                check(
                    "turtle keeps its inventory",
                    upgraded.getStackInSlot(4) != null && upgraded.getStackInSlot(4)
                        .getItem() == Items.diamond && upgraded.getStackInSlot(4).stackSize == 3);
                check("turtle keeps its colour", upgraded.getColour() == Colour.Red);
                check(
                    "turtle keeps its overlay",
                    new ResourceLocation("fuzziperipherals", "test_overlay").equals(upgraded.getOverlay()));
                check(
                    "advanced turtle is refused twice",
                    !upgradeItem.onItemUseFirst(
                        new ItemStack(upgradeItem),
                        player,
                        world,
                        tx,
                        BASE_Y,
                        BASE_Z,
                        1,
                        0.5F,
                        0.5F,
                        0.5F));
            }
        }

        // Gold path: refused without seven ingots, accepted with seven, gold consumed.
        int gx = BASE_X + 28;
        world.setBlock(gx, BASE_Y, BASE_Z, ComputerCraft.Blocks.turtle, 0, 3);
        player.capabilities.isCreativeMode = false;
        clearInventory(player);
        boolean refused = upgradeItem
            .onItemUseFirst(new ItemStack(upgradeItem), player, world, gx, BASE_Y, BASE_Z, 1, 0.5F, 0.5F, 0.5F);
        check("turtle upgrade refuses without gold", !refused);
        check(
            "refused turtle upgrade does not replace the block",
            world.getBlock(gx, BASE_Y, BASE_Z) == ComputerCraft.Blocks.turtle);

        for (int i = 0; i < 7; i++) {
            player.inventory.setInventorySlotContents(i, new ItemStack(Items.gold_ingot));
        }
        boolean paid = upgradeItem
            .onItemUseFirst(new ItemStack(upgradeItem), player, world, gx, BASE_Y, BASE_Z, 1, 0.5F, 0.5F, 0.5F);
        check("turtle upgrade applies with gold", paid);
        check(
            "paid turtle becomes advanced",
            world.getBlock(gx, BASE_Y, BASE_Z) == ComputerCraft.Blocks.turtleAdvanced);
        int gold = 0;
        for (int i = 0; i < player.inventory.getSizeInventory(); i++) {
            ItemStack stack = player.inventory.getStackInSlot(i);
            if (stack != null && stack.getItem() == Items.gold_ingot) {
                gold += stack.stackSize;
            }
        }
        check("turtle upgrade consumes seven gold", gold == 0);

        // Unsupported target: a chest is not touched.
        int ux = BASE_X + 30;
        world.setBlock(ux, BASE_Y, BASE_Z, Blocks.chest, 0, 3);
        player.capabilities.isCreativeMode = true;
        boolean unsupported = upgradeItem
            .onItemUseFirst(new ItemStack(upgradeItem), player, world, ux, BASE_Y, BASE_Z, 1, 0.5F, 0.5F, 0.5F);
        check("computer upgrade refuses a chest", !unsupported);
        check("computer upgrade leaves the chest alone", world.getBlock(ux, BASE_Y, BASE_Z) == Blocks.chest);
    }

    private static boolean waitForComputerOn(ServerComputer computer, long timeoutMillis) {
        long deadline = System.currentTimeMillis() + timeoutMillis;
        while (System.currentTimeMillis() < deadline) {
            if (computer.isOn()) {
                return true;
            }
            computer.update();
            try {
                Thread.sleep(10L);
            } catch (InterruptedException e) {
                Thread.currentThread()
                    .interrupt();
                return false;
            }
        }
        return computer.isOn();
    }

    private static void clearInventory(FakePlayer player) {
        for (int i = 0; i < player.inventory.getSizeInventory(); i++) {
            player.inventory.setInventorySlotContents(i, null);
        }
    }

    /**
     * Inventory recipe forms for normal computer, turtle and pocket computer.
     */
    private static void checkComputerUpgradeRecipes(World world) {
        CraftingComputerUpgrade recipe = new CraftingComputerUpgrade();
        ItemStack upgrade = new ItemStack(ContentRegistry.computerUpgrade);

        ItemStack computer = ComputerItemFactory.create(123, "recipe-computer", ComputerFamily.Normal);
        ItemStack craftedComputer = recipe.getCraftingResult(grid(computer, upgrade));
        check(
            "computer upgrade recipe creates an advanced computer",
            craftedComputer != null
                && ((dan200.computercraft.shared.computer.items.IComputerItem) craftedComputer.getItem())
                    .getFamily(craftedComputer) == ComputerFamily.Advanced);
        if (craftedComputer != null) {
            check(
                "computer recipe keeps the id",
                ((dan200.computercraft.shared.computer.items.IComputerItem) craftedComputer.getItem())
                    .getComputerID(craftedComputer) == 123);
            check("computer recipe keeps the label", "recipe-computer".equals(craftedComputer.getDisplayName()));
        }

        ItemStack turtle = TurtleItemFactory
            .create(55, "recipe-turtle", null, ComputerFamily.Normal, null, null, 12, null, null);
        ItemStack[] turtleGrid = new ItemStack[9];
        turtleGrid[0] = turtle;
        turtleGrid[1] = upgrade;
        for (int i = 2; i < 9; i++) {
            turtleGrid[i] = new ItemStack(Items.gold_ingot);
        }
        ItemStack craftedTurtle = recipe.getCraftingResult(grid(turtleGrid));
        check(
            "turtle upgrade recipe creates an advanced turtle",
            craftedTurtle != null
                && ((dan200.computercraft.shared.computer.items.IComputerItem) craftedTurtle.getItem())
                    .getFamily(craftedTurtle) == ComputerFamily.Advanced);
        if (craftedTurtle != null) {
            check(
                "turtle recipe keeps the fuel",
                ((dan200.computercraft.shared.turtle.items.ITurtleItem) craftedTurtle.getItem())
                    .getFuelLevel(craftedTurtle) == 12);
        }

        // CC:Tweaked-style direct forms (no upgrade item).
        ItemStack[] directComputerGrid = new ItemStack[8];
        directComputerGrid[0] = ComputerItemFactory.create(124, "direct-computer", ComputerFamily.Normal);
        for (int i = 1; i < 8; i++) {
            directComputerGrid[i] = new ItemStack(Items.gold_ingot);
        }
        ItemStack directComputer = recipe.getCraftingResult(grid(directComputerGrid));
        check(
            "direct computer recipe creates an advanced computer",
            directComputer != null
                && ((dan200.computercraft.shared.computer.items.IComputerItem) directComputer.getItem())
                    .getFamily(directComputer) == ComputerFamily.Advanced);

        ItemStack[] directTurtleGrid = new ItemStack[9];
        directTurtleGrid[0] = TurtleItemFactory
            .create(56, "direct-turtle", null, ComputerFamily.Normal, null, null, 9, null, null);
        for (int i = 1; i < 8; i++) {
            directTurtleGrid[i] = new ItemStack(Items.gold_ingot);
        }
        directTurtleGrid[8] = new ItemStack(Blocks.gold_block);
        ItemStack directTurtle = recipe.getCraftingResult(grid(directTurtleGrid));
        check(
            "direct turtle recipe creates an advanced turtle",
            directTurtle != null && ((dan200.computercraft.shared.computer.items.IComputerItem) directTurtle.getItem())
                .getFamily(directTurtle) == ComputerFamily.Advanced);

        ItemStack pocket = PocketComputerItemFactory.create(77, "recipe-pocket", ComputerFamily.Normal, true);
        pocket.getTagCompound()
            .setInteger("upgrade", 2);
        NBTTagCompound upgradeData = new NBTTagCompound();
        upgradeData.setString("marker", "pocket-data");
        pocket.getTagCompound()
            .setTag("upgradeData", upgradeData);
        ItemStack craftedPocket = recipe.getCraftingResult(grid(pocket, upgrade));
        check(
            "pocket upgrade recipe creates an advanced pocket computer",
            craftedPocket != null
                && ((dan200.computercraft.shared.computer.items.IComputerItem) craftedPocket.getItem())
                    .getFamily(craftedPocket) == ComputerFamily.Advanced);
        if (craftedPocket != null) {
            check(
                "pocket recipe keeps the upgrade id",
                ((ItemPocketComputer) craftedPocket.getItem()).getUpgrade(craftedPocket) == 2);
            check("pocket recipe keeps the label", "recipe-pocket".equals(craftedPocket.getDisplayName()));
            check(
                "pocket recipe keeps upgradeData",
                craftedPocket.getTagCompound()
                    .getCompoundTag("upgradeData")
                    .getString("marker")
                    .equals("pocket-data"));
        }

        ItemStack pocketDirect = PocketComputerItemFactory.create(78, "direct-pocket", ComputerFamily.Normal, false);
        ItemStack[] directPocketGrid = new ItemStack[8];
        directPocketGrid[0] = pocketDirect;
        for (int i = 1; i < 8; i++) {
            directPocketGrid[i] = new ItemStack(Items.gold_ingot);
        }
        ItemStack craftedDirectPocket = recipe.getCraftingResult(grid(directPocketGrid));
        check(
            "direct pocket recipe creates an advanced pocket computer",
            craftedDirectPocket != null
                && ((dan200.computercraft.shared.computer.items.IComputerItem) craftedDirectPocket.getItem())
                    .getFamily(craftedDirectPocket) == ComputerFamily.Advanced);

        ItemStack[] missingGoldBlock = new ItemStack[8];
        missingGoldBlock[0] = TurtleItemFactory
            .create(57, "no-gold-block", null, ComputerFamily.Normal, null, null, 1, null, null);
        for (int i = 1; i < 8; i++) {
            missingGoldBlock[i] = new ItemStack(Items.gold_ingot);
        }
        check("direct turtle recipe requires a gold block", recipe.getCraftingResult(grid(missingGoldBlock)) == null);
    }

    /**
     * The recipe must be present in the real CraftingManager, not only callable directly.
     */
    private static void checkComputerUpgradeRegisteredRecipes(World world) {
        InventoryCrafting custom = grid(
            ComputerItemFactory.create(321, "registered", ComputerFamily.Normal),
            new ItemStack(ContentRegistry.computerUpgrade));
        ItemStack customResult = CraftingManager.getInstance()
            .findMatchingRecipe(custom, world);
        check(
            "computer upgrade recipe is registered",
            customResult != null && ((dan200.computercraft.shared.computer.items.IComputerItem) customResult.getItem())
                .getFamily(customResult) == ComputerFamily.Advanced);

        InventoryCrafting itemRecipe = new InventoryCrafting(new Container() {

            @Override
            public boolean canInteractWith(EntityPlayer player) {
                return true;
            }
        }, 3, 3);
        for (int i = 0; i < 9; i++) {
            itemRecipe.setInventorySlotContents(i, new ItemStack(Items.gold_ingot));
        }
        itemRecipe.setInventorySlotContents(4, new ItemStack(Blocks.stone));
        itemRecipe.setInventorySlotContents(7, new ItemStack(Blocks.stone));
        ItemStack itemResult = CraftingManager.getInstance()
            .findMatchingRecipe(itemRecipe, world);
        check(
            "computer upgrade item recipe is registered",
            itemResult != null && itemResult.getItem() == ContentRegistry.computerUpgrade);
    }

    private static void checkComputerUpgradeCraftingConsumption(World world) {
        FakePlayer player = FakePlayerFactory.getMinecraft((net.minecraft.world.WorldServer) world);
        ContainerWorkbench workbench = new ContainerWorkbench(player.inventory, world, 0, 0, 0);
        workbench.craftMatrix
            .setInventorySlotContents(0, ComputerItemFactory.create(654, "crafted", ComputerFamily.Normal));
        workbench.craftMatrix.setInventorySlotContents(1, new ItemStack(ContentRegistry.computerUpgrade));
        ItemStack result = CraftingManager.getInstance()
            .findMatchingRecipe(workbench.craftMatrix, world);
        check("workbench finds the computer upgrade recipe", result != null);
        if (result != null) {
            SlotCrafting slot = (SlotCrafting) workbench.inventorySlots.get(0);
            slot.onPickupFromSlot(player, result);
            check("workbench consumes the computer input", workbench.craftMatrix.getStackInSlot(0) == null);
            check("workbench consumes the upgrade input", workbench.craftMatrix.getStackInSlot(1) == null);
        }

        ContainerWorkbench itemWorkbench = new ContainerWorkbench(player.inventory, world, 0, 0, 0);
        for (int i = 0; i < 9; i++) {
            itemWorkbench.craftMatrix.setInventorySlotContents(i, new ItemStack(Items.gold_ingot));
        }
        itemWorkbench.craftMatrix.setInventorySlotContents(4, new ItemStack(Blocks.stone));
        itemWorkbench.craftMatrix.setInventorySlotContents(7, new ItemStack(Blocks.stone));
        ItemStack itemResult = CraftingManager.getInstance()
            .findMatchingRecipe(itemWorkbench.craftMatrix, world);
        check("workbench finds the upgrade item recipe", itemResult != null);
        if (itemResult != null) {
            SlotCrafting slot = (SlotCrafting) itemWorkbench.inventorySlots.get(0);
            slot.onPickupFromSlot(player, itemResult);
            for (int i = 0; i < 9; i++) {
                check(
                    "workbench consumes upgrade item ingredient " + i,
                    itemWorkbench.craftMatrix.getStackInSlot(i) == null);
            }
        }
    }

    private static InventoryCrafting grid(ItemStack... stacks) {
        InventoryCrafting crafting = new InventoryCrafting(new Container() {

            @Override
            public boolean canInteractWith(EntityPlayer player) {
                return true;
            }
        }, 3, 3);
        for (int i = 0; i < stacks.length && i < 9; i++) {
            crafting.setInventorySlotContents(i, stacks[i]);
        }
        return crafting;
    }

    /**
     * Tool Host and Tool Manipulator: selected-item digging, drops, protection, attack and policy.
     */
    private static void checkToolHost(World world) {
        ITurtleUpgrade host = ComputerCraft.getTurtleUpgrade(400);
        ITurtleUpgrade manipulator = ComputerCraft.getTurtleUpgrade(401);
        check("tool host upgrade is registered", host != null);
        check("tool manipulator upgrade is registered", manipulator != null);
        if (host == null || manipulator == null) {
            return;
        }

        int x = BASE_X + 34;
        world.setBlock(x, BASE_Y, BASE_Z, ComputerCraft.Blocks.turtle, 0, 3);
        TileEntity tile = world.getTileEntity(x, BASE_Y, BASE_Z);
        check("tool host turtle tile exists", tile instanceof TileTurtle);
        if (!(tile instanceof TileTurtle)) {
            return;
        }

        TileTurtle turtle = (TileTurtle) tile;
        turtle.createServerComputer();
        turtle.updateEntity();
        dan200.computercraft.api.turtle.ITurtleAccess access = turtle.getAccess();
        access.setDirection(2);
        access.setSelectedSlot(0);
        access.getInventory()
            .setInventorySlotContents(0, new ItemStack(Items.diamond_pickaxe));
        world.setBlock(x, BASE_Y, BASE_Z - 1, Blocks.stone, 0, 3);

        TurtleCommandResult result = null;
        int calls = 0;
        while (calls < 80 && !world.isAirBlock(x, BASE_Y, BASE_Z - 1)) {
            result = host.useTool(access, TurtleSide.Left, TurtleVerb.Dig, 2);
            calls++;
        }
        check("tool host returns a result", result != null);
        check("tool host digs stone", world.isAirBlock(x, BASE_Y, BASE_Z - 1));
        check("tool host collects the drop", countItem(access, Item.getItemFromBlock(Blocks.cobblestone)) > 0);
        ItemStack pickaxe = access.getInventory()
            .getStackInSlot(0);
        check("tool host damages the pickaxe", pickaxe != null && pickaxe.getItemDamage() > 0);

        // Food completes through onItemUseFinish rather than stopping with no effect.
        access.getInventory()
            .setInventorySlotContents(0, new ItemStack(Items.cooked_chicken, 2));
        ToolHostPlayer foodPlayer = new ToolHostPlayer(access);
        foodPlayer.load(access, 2, false);
        foodPlayer.setItemInUse(new ItemStack(Items.cooked_chicken, 2), 32);
        boolean ate = foodPlayer.finishUseItem(32);
        foodPlayer.unload(access);
        check("tool host finishes a food item", ate);
        check(
            "tool host consumes one food item",
            access.getInventory()
                .getStackInSlot(0) != null
                && access.getInventory()
                    .getStackInSlot(0).stackSize == 1);

        // Vanilla item callbacks expect remaining use ticks, not elapsed ticks.
        access.getInventory()
            .setInventorySlotContents(0, new ItemStack(DurationProbeItem.INSTANCE));
        ToolHostPlayer durationPlayer = new ToolHostPlayer(access);
        durationPlayer.load(access, 2, false);
        durationPlayer.setItemInUse(new ItemStack(DurationProbeItem.INSTANCE), 72_000);
        durationPlayer.finishUseItem(1);
        check("item use passes the remaining duration for 1 tick", DurationProbeItem.lastDuration == 71_999);
        durationPlayer.setItemInUse(new ItemStack(DurationProbeItem.INSTANCE), 72_000);
        durationPlayer.finishUseItem(20);
        check("item use passes the remaining duration for 20 ticks", DurationProbeItem.lastDuration == 71_980);
        durationPlayer.unload(access);

        // Protection is checked before any block change.
        int px = BASE_X + 36;
        world.setBlock(px, BASE_Y, BASE_Z, ComputerCraft.Blocks.turtle, 0, 3);
        TileEntity protectedTile = world.getTileEntity(px, BASE_Y, BASE_Z);
        if (protectedTile instanceof TileTurtle) {
            TileTurtle protectedTurtle = (TileTurtle) protectedTile;
            protectedTurtle.createServerComputer();
            protectedTurtle.updateEntity();
            dan200.computercraft.api.turtle.ITurtleAccess protectedAccess = protectedTurtle.getAccess();
            protectedAccess.setDirection(2);
            protectedAccess.setSelectedSlot(0);
            protectedAccess.getInventory()
                .setInventorySlotContents(0, new ItemStack(Items.diamond_pickaxe));
            world.setBlock(px, BASE_Y, BASE_Z - 1, Blocks.stone, 0, 3);
            ComputerCraft.registerPermissionProvider(new ITurtlePermissionProvider() {

                @Override
                public boolean isBlockEditable(World testWorld, int testX, int testY, int testZ) {
                    return !(testX == px && testY == BASE_Y && testZ == BASE_Z - 1);
                }

                @Override
                public boolean isBlockEnterable(World testWorld, int testX, int testY, int testZ) {
                    return true;
                }
            });
            TurtleCommandResult protectedResult = host.useTool(protectedAccess, TurtleSide.Left, TurtleVerb.Dig, 2);
            check("tool host refuses a protected block", protectedResult != null && !protectedResult.isSuccess());
            check("tool host leaves a protected block", world.getBlock(px, BASE_Y, BASE_Z - 1) == Blocks.stone);
        }

        // Bedrock is refused without damaging it.
        int bx = BASE_X + 38;
        world.setBlock(bx, BASE_Y, BASE_Z, ComputerCraft.Blocks.turtle, 0, 3);
        TileEntity bedrockTile = world.getTileEntity(bx, BASE_Y, BASE_Z);
        if (bedrockTile instanceof TileTurtle) {
            TileTurtle bedrockTurtle = (TileTurtle) bedrockTile;
            bedrockTurtle.createServerComputer();
            bedrockTurtle.updateEntity();
            dan200.computercraft.api.turtle.ITurtleAccess bedrockAccess = bedrockTurtle.getAccess();
            bedrockAccess.setDirection(2);
            bedrockAccess.setSelectedSlot(0);
            bedrockAccess.getInventory()
                .setInventorySlotContents(0, new ItemStack(Items.diamond_pickaxe));
            world.setBlock(bx, BASE_Y, BASE_Z - 1, Blocks.bedrock, 0, 3);
            TurtleCommandResult bedrockResult = host.useTool(bedrockAccess, TurtleSide.Left, TurtleVerb.Dig, 2);
            check("tool host refuses bedrock", bedrockResult != null && !bedrockResult.isSuccess());
            check("tool host leaves bedrock", world.getBlock(bx, BASE_Y, BASE_Z - 1) == Blocks.bedrock);
        }

        // Attack a real entity in front of a turtle.
        int ax = BASE_X + 40;
        world.setBlock(ax, BASE_Y, BASE_Z, ComputerCraft.Blocks.turtle, 0, 3);
        TileEntity attackTile = world.getTileEntity(ax, BASE_Y, BASE_Z);
        if (attackTile instanceof TileTurtle) {
            TileTurtle attackTurtle = (TileTurtle) attackTile;
            attackTurtle.createServerComputer();
            attackTurtle.updateEntity();
            dan200.computercraft.api.turtle.ITurtleAccess attackAccess = attackTurtle.getAccess();
            attackAccess.setDirection(2);
            attackAccess.setSelectedSlot(0);
            attackAccess.getInventory()
                .setInventorySlotContents(0, new ItemStack(Items.diamond_sword));
            EntityPig pig = new EntityPig(world);
            pig.setPosition(ax + 0.5D, BASE_Y + 0.5D, BASE_Z - 1.5D);
            world.spawnEntityInWorld(pig);
            float health = pig.getHealth();
            TurtleCommandResult attackResult = host.useTool(attackAccess, TurtleSide.Left, TurtleVerb.Attack, 2);
            check("tool host attacks an entity", attackResult != null && attackResult.isSuccess());
            check("tool host damages the entity", pig.getHealth() < health);
            float afterAttack = pig.getHealth();
            boolean oldAttack = Config.toolHostAllowAttack;
            try {
                Config.toolHostAllowAttack = false;
                TurtleCommandResult blockedAttack = host.useTool(attackAccess, TurtleSide.Left, TurtleVerb.Attack, 2);
                check("tool host attack policy is enforced", blockedAttack != null && !blockedAttack.isSuccess());
                check("disabled tool host does not damage the entity", pig.getHealth() == afterAttack);
            } finally {
                Config.toolHostAllowAttack = oldAttack;
            }
            pig.setDead();
        }

        boolean oldDig = Config.toolHostAllowDig;
        try {
            Config.toolHostAllowDig = false;
            int dx = BASE_X + 42;
            world.setBlock(dx, BASE_Y, BASE_Z, ComputerCraft.Blocks.turtle, 0, 3);
            TileEntity disabledTile = world.getTileEntity(dx, BASE_Y, BASE_Z);
            if (disabledTile instanceof TileTurtle) {
                TileTurtle disabledTurtle = (TileTurtle) disabledTile;
                disabledTurtle.createServerComputer();
                disabledTurtle.updateEntity();
                dan200.computercraft.api.turtle.ITurtleAccess disabledAccess = disabledTurtle.getAccess();
                disabledAccess.setDirection(2);
                disabledAccess.setSelectedSlot(0);
                disabledAccess.getInventory()
                    .setInventorySlotContents(0, new ItemStack(Items.diamond_pickaxe));
                world.setBlock(dx, BASE_Y, BASE_Z - 1, Blocks.stone, 0, 3);
                TurtleCommandResult disabledResult = host.useTool(disabledAccess, TurtleSide.Left, TurtleVerb.Dig, 2);
                check("tool host dig policy is enforced", disabledResult != null && !disabledResult.isSuccess());
                check("disabled tool host leaves the block", world.getBlock(dx, BASE_Y, BASE_Z - 1) == Blocks.stone);
            }
        } finally {
            Config.toolHostAllowDig = oldDig;
        }

        IPeripheral manipulatorPeripheral = manipulator.createPeripheral(access, TurtleSide.Right);
        check("tool manipulator creates a peripheral", manipulatorPeripheral != null);
        if (manipulatorPeripheral != null) {
            check(
                "tool manipulator type is tool_manipulator",
                "tool_manipulator".equals(manipulatorPeripheral.getType()));
            check(
                "tool manipulator exposes twelve CCTweaks methods plus target probes",
                manipulatorPeripheral.getMethodNames().length == 15);
            check("tool manipulator is the advanced upgrade", manipulator instanceof TurtleUpgradeToolManipulator);
            check("tool host is not a peripheral", host.createPeripheral(access, TurtleSide.Left) == null);
            if (cpw.mods.fml.common.Loader.isModLoaded("PortalGun")) {
                check("PortalGun tool integration is available", PortalGunToolInteraction.isAvailable());
                check(
                    "PortalGun tool integration recognises a portal gun",
                    portalgun.common.PortalGun.itemPGBlue != null
                        && PortalGunToolInteraction.isPortalGun(new ItemStack(portalgun.common.PortalGun.itemPGBlue)));
            }

            ToolManipulatorPeripheral tool = (ToolManipulatorPeripheral) manipulatorPeripheral;
            world.setBlock(x, BASE_Y, BASE_Z - 1, Blocks.stone, 0, 3);
            Object[] target = tool.getTargetNow(InteractDirection.Forward);
            check(
                "tool manipulator target reports a block",
                target != null && target[0] instanceof Map
                    && "block".equals(((Map<?, ?>) target[0]).get("type"))
                    && "minecraft:stone".equals(((Map<?, ?>) target[0]).get("name"))
                    && "minecraft".equals(((Map<?, ?>) target[0]).get("mod"))
                    && "Stone".equals(((Map<?, ?>) target[0]).get("displayName")));
            TurtleCommandResult swing = null;
            try {
                swing = tool.doSwing(null, 2, false);
            } catch (LuaException e) {
                swing = null;
            }
            check("tool manipulator swings at stone", swing != null && swing.isSuccess());

            world.setBlockToAir(x, BASE_Y, BASE_Z - 1);
            EntityPig targetPig = new EntityPig(world);
            targetPig.setPosition(x + 0.5D, BASE_Y + 0.5D, BASE_Z - 1.5D);
            world.spawnEntityInWorld(targetPig);
            Object[] entityTarget = tool.getTargetNow(InteractDirection.Forward);
            check(
                "tool manipulator target reports an entity",
                entityTarget != null && entityTarget[0] instanceof Map
                    && "entity".equals(((Map<?, ?>) entityTarget[0]).get("type"))
                    && Integer.valueOf(targetPig.getEntityId())
                        .equals(((Map<?, ?>) entityTarget[0]).get("id")));
            targetPig.setDead();
            world.removeEntity(targetPig);

            EntitySkeleton skeleton = new EntitySkeleton(world);
            skeleton.setPosition(x + 0.5D, BASE_Y + 0.5D, BASE_Z - 1.5D);
            skeleton.setCustomNameTag("Robert");
            world.spawnEntityInWorld(skeleton);
            Object[] skeletonTarget = tool.getTargetNow(InteractDirection.Forward);
            check(
                "tool manipulator target reports a renamed entity type",
                skeletonTarget != null && skeletonTarget[0] instanceof Map
                    && "minecraft:skeleton".equals(((Map<?, ?>) skeletonTarget[0]).get("entityType"))
                    && "minecraft".equals(((Map<?, ?>) skeletonTarget[0]).get("mod"))
                    && "Skeleton".equals(((Map<?, ?>) skeletonTarget[0]).get("entityName"))
                    && "Robert".equals(((Map<?, ?>) skeletonTarget[0]).get("displayName"))
                    && Boolean.TRUE.equals(((Map<?, ?>) skeletonTarget[0]).get("customName"))
                    && ((Map<?, ?>) skeletonTarget[0]).get("class") instanceof String
                    && ((String) ((Map<?, ?>) skeletonTarget[0]).get("class")).endsWith("EntitySkeleton"));
            skeleton.setDead();
            world.removeEntity(skeleton);

            EntityVillager villager = new EntityVillager(world);
            villager.setPosition(x + 0.5D, BASE_Y + 0.5D, BASE_Z - 1.5D);
            world.spawnEntityInWorld(villager);
            access.getInventory()
                .setInventorySlotContents(0, null);
            boolean oldEmptyHand = Config.toolHostAllowEmptyHandEntity;
            Object[] villagerResult = null;
            try {
                Config.toolHostAllowEmptyHandEntity = true;
                villagerResult = tool.doUse(null, 2, false, 0);
            } catch (LuaException e) {
                villagerResult = null;
            } finally {
                Config.toolHostAllowEmptyHandEntity = oldEmptyHand;
            }
            check(
                "tool manipulator interacts with a villager",
                villagerResult != null && Boolean.TRUE.equals(villagerResult[0]));
            check("tool manipulator closes the villager trade", !villager.isTrading());
            villager.setDead();
            world.removeEntity(villager);

            // Right-click an actual block with an empty hand.
            world.setBlock(x, BASE_Y, BASE_Z - 1, Blocks.lever, 0, 3);
            access.getInventory()
                .setInventorySlotContents(0, null);
            Object[] leverResult = null;
            try {
                leverResult = tool.doUse(null, 2, false, 0);
            } catch (LuaException e) {
                leverResult = null;
            }
            check(
                "tool manipulator interacts with a block",
                leverResult != null && Boolean.TRUE.equals(leverResult[0]));

            boolean oldUse = Config.toolHostAllowUse;
            try {
                Config.toolHostAllowUse = false;
                Object[] blockedUse = null;
                try {
                    blockedUse = tool.doUse(null, 2, false, 0);
                } catch (LuaException e) {
                    blockedUse = null;
                }
                check(
                    "tool manipulator use policy is enforced",
                    blockedUse != null && Boolean.FALSE.equals(blockedUse[0]));
            } finally {
                Config.toolHostAllowUse = oldUse;
            }

            access.getInventory()
                .setInventorySlotContents(0, new ItemStack(Items.cooked_chicken, 2));
            Object[] eaten = null;
            try {
                eaten = tool.doUse(null, 2, false, 32);
            } catch (LuaException e) {
                eaten = null;
            }
            check("tool manipulator eats food", eaten != null && Boolean.TRUE.equals(eaten[0]));
            check(
                "tool manipulator consumes food",
                access.getInventory()
                    .getStackInSlot(0) != null
                    && access.getInventory()
                        .getStackInSlot(0).stackSize == 1);

            // Bucket fill: source only, replacement container goes back to the turtle.
            int wx = BASE_X + 44;
            world.setBlock(wx, BASE_Y, BASE_Z, ComputerCraft.Blocks.turtle, 0, 3);
            TileEntity waterTile = world.getTileEntity(wx, BASE_Y, BASE_Z);
            if (waterTile instanceof TileTurtle) {
                TileTurtle waterTurtle = (TileTurtle) waterTile;
                waterTurtle.createServerComputer();
                waterTurtle.updateEntity();
                dan200.computercraft.api.turtle.ITurtleAccess waterAccess = waterTurtle.getAccess();
                waterAccess.setDirection(2);
                waterAccess.setSelectedSlot(0);
                waterAccess.getInventory()
                    .setInventorySlotContents(0, new ItemStack(Items.bucket));
                world.setBlock(wx, BASE_Y, BASE_Z - 1, Blocks.water, 0, 3);
                IPeripheral waterPeripheral = manipulator.createPeripheral(waterAccess, TurtleSide.Right);
                check("bucket manipulator peripheral exists", waterPeripheral instanceof ToolManipulatorPeripheral);
                if (waterPeripheral instanceof ToolManipulatorPeripheral) {
                    boolean oldBucket = Config.toolHostAllowBucket;
                    try {
                        Config.toolHostAllowBucket = false;
                        Object[] blockedBucket = null;
                        try {
                            blockedBucket = ((ToolManipulatorPeripheral) waterPeripheral).doUse(null, 2, false, 0);
                        } catch (LuaException e) {
                            blockedBucket = null;
                        }
                        check(
                            "tool manipulator bucket policy is enforced",
                            blockedBucket != null && Boolean.FALSE.equals(blockedBucket[0]));
                    } finally {
                        Config.toolHostAllowBucket = oldBucket;
                    }
                    Object[] bucketResult = null;
                    try {
                        bucketResult = ((ToolManipulatorPeripheral) waterPeripheral).doUse(null, 2, false, 0);
                    } catch (LuaException e) {
                        bucketResult = null;
                    }
                    check(
                        "tool manipulator fills a bucket",
                        bucketResult != null && Boolean.TRUE.equals(bucketResult[0]));
                    check("tool manipulator removes the source", world.isAirBlock(wx, BASE_Y, BASE_Z - 1));
                    ItemStack held = waterAccess.getInventory()
                        .getStackInSlot(0);
                    check(
                        "tool manipulator returns a water bucket",
                        held != null && held.getItem() == Items.water_bucket);

                    // Pour the filled bucket into the supported air cell in front.
                    world.setBlock(wx, BASE_Y - 1, BASE_Z - 1, Blocks.stone, 0, 3);
                    Object[] pourResult = null;
                    try {
                        pourResult = ((ToolManipulatorPeripheral) waterPeripheral).doUse(null, 2, false, 0);
                    } catch (LuaException e) {
                        pourResult = null;
                    }
                    check("tool manipulator pours a bucket", pourResult != null && Boolean.TRUE.equals(pourResult[0]));
                    check(
                        "tool manipulator places the fluid",
                        world.getBlock(wx, BASE_Y, BASE_Z - 1)
                            .getMaterial() == Material.water);
                }
            }
        }
    }

    private static void checkToolHostRecipes(World world) {
        check("tool host item is registered", ContentRegistry.toolHost != null);
        if (ContentRegistry.toolHost == null) {
            return;
        }

        InventoryCrafting hostGrid = new InventoryCrafting(new Container() {

            @Override
            public boolean canInteractWith(EntityPlayer player) {
                return true;
            }
        }, 3, 3);
        for (int i = 0; i < 9; i++) {
            hostGrid.setInventorySlotContents(
                i,
                i % 2 == 0 ? new ItemStack(Items.gold_ingot) : new ItemStack(Items.diamond));
        }
        hostGrid.setInventorySlotContents(4, new ItemStack(Blocks.obsidian));
        ItemStack host = CraftingManager.getInstance()
            .findMatchingRecipe(hostGrid, world);
        check(
            "tool host recipe creates meta 0",
            host != null && host.getItem() == ContentRegistry.toolHost && host.getItemDamage() == 0);

        InventoryCrafting manipulatorGrid = new InventoryCrafting(new Container() {

            @Override
            public boolean canInteractWith(EntityPlayer player) {
                return true;
            }
        }, 3, 3);
        for (int i = 0; i < 9; i++) {
            manipulatorGrid.setInventorySlotContents(
                i,
                i % 2 == 0 ? new ItemStack(Items.gold_ingot) : new ItemStack(Items.diamond));
        }
        manipulatorGrid.setInventorySlotContents(4, new ItemStack(ContentRegistry.toolHost, 1, 0));
        ItemStack manipulator = CraftingManager.getInstance()
            .findMatchingRecipe(manipulatorGrid, world);
        check(
            "tool manipulator recipe creates meta 1",
            manipulator != null && manipulator.getItem() == ContentRegistry.toolHost
                && manipulator.getItemDamage() == 1);

        FakePlayer player = FakePlayerFactory.getMinecraft((net.minecraft.world.WorldServer) world);
        ContainerWorkbench workbench = new ContainerWorkbench(player.inventory, world, 0, 0, 0);
        for (int i = 0; i < 9; i++) {
            workbench.craftMatrix.setInventorySlotContents(
                i,
                i % 2 == 0 ? new ItemStack(Items.gold_ingot) : new ItemStack(Items.diamond));
        }
        workbench.craftMatrix.setInventorySlotContents(4, new ItemStack(Blocks.obsidian));
        ItemStack result = CraftingManager.getInstance()
            .findMatchingRecipe(workbench.craftMatrix, world);
        if (result != null) {
            ((SlotCrafting) workbench.inventorySlots.get(0)).onPickupFromSlot(player, result);
            for (int i = 0; i < 9; i++) {
                check("tool host recipe consumes ingredient " + i, workbench.craftMatrix.getStackInSlot(i) == null);
            }
        }
    }

    private static void checkSelftest(World world) {
        Selftest.Result result = Selftest.runAt((net.minecraft.world.WorldServer) world, BASE_X + 64, BASE_Y, BASE_Z);
        check("selftest has checks", result.getPassed() > 0);
        check(
            "selftest has no failures",
            result.getFailures()
                .isEmpty());
        for (String failure : result.getFailures()) {
            check("selftest failure: " + failure, false);
        }
    }

    private static int countItem(dan200.computercraft.api.turtle.ITurtleAccess access, Item item) {
        int total = 0;
        for (int i = 0; i < access.getInventory()
            .getSizeInventory(); i++) {
            ItemStack stack = access.getInventory()
                .getStackInSlot(i);
            if (stack != null && stack.getItem() == item) {
                total += stack.stackSize;
            }
        }
        return total;
    }

    private static final class DurationProbeItem extends Item {

        private static final DurationProbeItem INSTANCE = new DurationProbeItem();
        private static int lastDuration = -1;

        private DurationProbeItem() {
            setMaxStackSize(1);
        }

        @Override
        public int getMaxItemUseDuration(ItemStack stack) {
            return 72_000;
        }

        @Override
        public void onPlayerStoppedUsing(ItemStack stack, World world, net.minecraft.entity.player.EntityPlayer player,
            int duration) {
            lastDuration = duration;
        }
    }

}
