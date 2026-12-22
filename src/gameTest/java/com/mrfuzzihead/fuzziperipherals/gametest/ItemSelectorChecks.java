package com.mrfuzzihead.fuzziperipherals.gametest;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.block.material.Material;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;

import com.mojang.authlib.GameProfile;
import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.selector.BlockItemSelector;
import com.mrfuzzihead.fuzziperipherals.content.selector.ContainerItemSelector;
import com.mrfuzzihead.fuzziperipherals.content.selector.SelectorOrientation;
import com.mrfuzzihead.fuzziperipherals.content.selector.TileItemSelector;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.core.gui.FuzziGuiHandler;

import dan200.computercraft.api.filesystem.IMount;
import dan200.computercraft.api.filesystem.IWritableMount;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;

/** Real block/peripheral checks for the item selector, including orientation, interaction, NBT and no-drop safety. */
final class ItemSelectorChecks {

    private static final int X = 110;
    private static final int Y = 120;
    private static final int Z = 8;
    private static final int ALT_X = 112;

    private ItemSelectorChecks() {}

    static void run(World world) {
        if (!Config.itemSelectorEnabled || !Config.coreEnabled || !Config.adaptersEnabled) {
            GameTestChecks.check("item selector block absent when disabled", ContentRegistry.itemSelector == null);
            GameTestChecks.check(
                "item selector adapter absent when disabled",
                !AdapterRegistry.isRegistered("fuzziperipherals_item_selector"));
            GameTestChecks.check("item selector recipe absent when disabled", findRecipe(world) == null);
            return;
        }
        GameTestChecks.check("item selector block is registered", ContentRegistry.itemSelector != null);
        if (!(ContentRegistry.itemSelector instanceof BlockItemSelector)) {
            GameTestChecks.check("item selector block type", false);
            return;
        }
        BlockItemSelector block = (BlockItemSelector) ContentRegistry.itemSelector;
        GameTestChecks.check("item selector uses ground material", block.getMaterial() == Material.ground);
        GameTestChecks.check("item selector hardness is 1.0", block.getBlockHardness(world, X, Y, Z) == 1.0F);
        checkTileRegistration();
        checkOrientationAndPlacement(world, block);

        prepareBlock(world, X, Y, Z, SelectorOrientation.UP_SOUTH.ordinal());
        TileEntity tile = world.getTileEntity(X, Y, Z);
        GameTestChecks.check("item selector tile exists", tile instanceof TileItemSelector);
        if (!(tile instanceof TileItemSelector)) {
            return;
        }
        TileItemSelector selector = (TileItemSelector) tile;
        GameTestChecks.check("item selector tile is not an inventory", !(selector instanceof IInventory));

        RecordingPlayer player = new RecordingPlayer((WorldServer) world, "SelectorTest");
        RecordingComputer computer = new RecordingComputer("right");
        selector.attach(computer);

        try {
            checkPeripheralApi(world, selector, computer, player, block);
            checkWorldInteraction(world, selector, computer, player, block);
            checkOrientationClick(world, block, selector, computer, player);
            checkNbt(world, selector);
            checkContainerRouting(world, player, block);
            checkNoDrops(world, block, selector);
            checkRecipe(world);
        } finally {
            selector.detach(computer);
            world.setBlockToAir(X, Y, Z);
            world.setBlockToAir(ALT_X, Y, Z);
            world.setBlockToAir(X, Y - 1, Z);
            world.setBlockToAir(ALT_X, Y - 1, Z);
        }
    }

    private static void checkTileRegistration() {
        NBTTagCompound probe = new NBTTagCompound();
        probe.setString("id", "fuzziperipherals:item_selector");
        TileEntity loaded = TileEntity.createAndLoadEntity(probe);
        GameTestChecks.check("item selector tile id is registered", loaded instanceof TileItemSelector);
    }

    private static void checkOrientationAndPlacement(World world, BlockItemSelector block) {
        for (int side = 0; side < 6; side++) {
            int expected = SelectorOrientation.fromSurface(ForgeDirection.getOrientation(side))
                .ordinal();
            GameTestChecks.check(
                "item selector surface placement " + side,
                block.onBlockPlaced(world, X, Y, Z, side, 0.0F, 0.0F, 0.0F, 0) == expected);
        }

        prepareBlock(world, ALT_X, Y, Z, 0);
        FakePlayer placer = new FakePlayer((WorldServer) world, new GameProfile(UUID.randomUUID(), "SelectorPlacer"));
        placer.rotationYaw = 180.0F;
        placer.rotationPitch = 0.0F;
        block.onBlockPlacedBy(world, ALT_X, Y, Z, placer, new ItemStack(block));
        GameTestChecks.check(
            "item selector entity placement south-down",
            world.getBlockMetadata(ALT_X, Y, Z) == SelectorOrientation.SOUTH_DOWN.ordinal());

        placer.rotationPitch = 46.0F;
        block.onBlockPlacedBy(world, ALT_X, Y, Z, placer, new ItemStack(block));
        GameTestChecks.check(
            "item selector entity placement up-south",
            world.getBlockMetadata(ALT_X, Y, Z) == SelectorOrientation.UP_SOUTH.ordinal());

        placer.rotationYaw = 90.0F;
        placer.rotationPitch = 0.0F;
        block.onBlockPlacedBy(world, ALT_X, Y, Z, placer, new ItemStack(block));
        GameTestChecks.check(
            "item selector entity placement east-down",
            world.getBlockMetadata(ALT_X, Y, Z) == SelectorOrientation.EAST_DOWN.ordinal());
        GameTestChecks.check(
            "item selector has six valid rotation axes",
            block.getValidRotations(world, ALT_X, Y, Z).length == 6);

        world.setBlockMetadataWithNotify(ALT_X, Y, Z, SelectorOrientation.NORTH_DOWN.ordinal(), 3);
        GameTestChecks.check(
            "item selector tool rotation east",
            block.rotateBlock(world, ALT_X, Y, Z, ForgeDirection.EAST)
                && world.getBlockMetadata(ALT_X, Y, Z) == SelectorOrientation.EAST_DOWN.ordinal());
        GameTestChecks.check(
            "item selector tool rotation up",
            block.rotateBlock(world, ALT_X, Y, Z, ForgeDirection.UP)
                && world.getBlockMetadata(ALT_X, Y, Z) == SelectorOrientation.UP_SOUTH.ordinal());
        GameTestChecks.check(
            "item selector unknown rotation is rejected",
            !block.rotateBlock(world, ALT_X, Y, Z, ForgeDirection.UNKNOWN));
        world.setBlockToAir(ALT_X, Y, Z);
    }

    private static void checkPeripheralApi(World world, TileItemSelector selector, RecordingComputer computer,
        RecordingPlayer player, BlockItemSelector block) {
        IPeripheral p = IntegrationTestSupport.resolve(world, X, Y, Z);
        GameTestChecks.check("item selector resolves", p != null);
        GameTestChecks.check("item selector type is item_selector", p != null && "item_selector".equals(p.getType()));
        GameTestChecks.check(
            "item selector has the OpenPeripheral alias",
            IntegrationTestSupport.hasType(p, "openperipheral_selector"));
        for (String method : new String[] { "getSlot", "setSlot", "getSlots", "setSlots", "clear", "getGridSize" }) {
            GameTestChecks.check("item selector exposes " + method, IntegrationTestSupport.hasMethod(p, method));
        }
        GameTestChecks.check("no stale selector event", !computer.eventsContain("slot_click"));

        Object[] set = IntegrationTestSupport.call(p, "setSlot", 1, new ItemStack(Items.apple, 5));
        GameTestChecks.check("item selector setSlot succeeds", set != null && Boolean.TRUE.equals(set[0]));
        Object[] slot = IntegrationTestSupport.call(p, "getSlot", 1);
        GameTestChecks.check("item selector returns a display item", slot != null && slot[0] instanceof Map);
        if (slot != null && slot[0] instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<Object, Object> item = (Map<Object, Object>) slot[0];
            GameTestChecks.check(
                "item selector display count is one",
                Integer.valueOf(1)
                    .equals(item.get("count")));
            GameTestChecks.check(
                "item selector display qty is one",
                Integer.valueOf(1)
                    .equals(item.get("qty")));
            GameTestChecks.check("item selector item table has id", "minecraft:apple".equals(item.get("id")));
            GameTestChecks.check("item selector item table has name", item.get("name") != null);
            GameTestChecks.check("item selector item table has displayName", item.get("displayName") != null);
        }
        Object[] grid = IntegrationTestSupport.call(p, "getGridSize");
        GameTestChecks.check(
            "item selector grid is one",
            grid != null && Integer.valueOf(1)
                .equals(grid[0]));

        Map<Object, Object> legacyTable = new LinkedHashMap<>();
        legacyTable.put("id", "minecraft:redstone");
        legacyTable.put("qty", 7.0D);
        legacyTable.put("dmg", 0.0D);
        Object[] legacySet = IntegrationTestSupport.call(p, "setSlot", 2, legacyTable);
        GameTestChecks
            .check("item selector accepts legacy item table", legacySet != null && Boolean.TRUE.equals(legacySet[0]));
        Object[] legacySlot = IntegrationTestSupport.call(p, "getSlot", 2);
        GameTestChecks.check(
            "item selector legacy item table became redstone",
            legacySlot != null && legacySlot[0] instanceof Map
                && "minecraft:redstone".equals(((Map<?, ?>) legacySlot[0]).get("id")));
        Object[] grid2 = IntegrationTestSupport.call(p, "getGridSize");
        GameTestChecks.check(
            "item selector grid is two",
            grid2 != null && Integer.valueOf(2)
                .equals(grid2[0]));

        Map<Integer, ItemStack> slots = new LinkedHashMap<>();
        slots.put(3, new ItemStack(Blocks.stone, 16));
        Object[] setSlots = IntegrationTestSupport.call(p, "setSlots", slots);
        GameTestChecks.check("item selector setSlots succeeds", setSlots != null && Boolean.TRUE.equals(setSlots[0]));
        Object[] grid3 = IntegrationTestSupport.call(p, "getGridSize");
        GameTestChecks.check(
            "item selector grid is three",
            grid3 != null && Integer.valueOf(3)
                .equals(grid3[0]));
        GameTestChecks.check("item selector setSlots cleared slot 1", selector.getDisplay(0) == null);
        GameTestChecks.check(
            "item selector setSlots normalizes count",
            selector.getDisplay(2) != null && selector.getDisplay(2).stackSize == 1);

        Object[] cleared = IntegrationTestSupport.call(p, "clear");
        GameTestChecks.check("item selector clear succeeds", cleared != null && Boolean.TRUE.equals(cleared[0]));
        Object[] emptyGrid = IntegrationTestSupport.call(p, "getGridSize");
        GameTestChecks.check(
            "item selector clears the grid",
            emptyGrid != null && Integer.valueOf(0)
                .equals(emptyGrid[0]));
        GameTestChecks.check("item selector clear removed displays", selector.getDisplay(2) == null);
    }

    private static void checkWorldInteraction(World world, TileItemSelector selector, RecordingComputer computer,
        RecordingPlayer player, BlockItemSelector block) {
        world.setBlockMetadataWithNotify(X, Y, Z, SelectorOrientation.UP_SOUTH.ordinal(), 3);
        selector.setDisplay(0, new ItemStack(Items.apple));
        computer.events.clear();
        player.openGuiCalls = 0;
        player.setSneaking(false);

        GameTestChecks.check(
            "item selector block activation occupied slot succeeds",
            block.onBlockActivated(world, X, Y, Z, player, 1, 0.5F, 1.0F, 0.5F));
        GameTestChecks.check("item selector occupied click fires one event", computer.events.size() == 1);
        GameTestChecks
            .check("item selector occupied event has slot and name", computer.lastEventIs("slot_click", 1, "right"));
        GameTestChecks.check("item selector occupied click does not open GUI", player.openGuiCalls == 0);

        // Slot 0 is visible but empty in the 2x2 grid, so clicking it must neither fire nor open the GUI.
        selector.setDisplays(new ItemStack[] { null, new ItemStack(Items.stick) });
        computer.events.clear();
        GameTestChecks.check(
            "item selector block activation empty slot succeeds",
            block.onBlockActivated(world, X, Y, Z, player, 1, 0.33F, 1.0F, 0.33F));
        GameTestChecks.check("item selector empty visible slot fires no event", computer.events.isEmpty());
        GameTestChecks.check("item selector empty visible slot does not open GUI", player.openGuiCalls == 0);

        block.onBlockActivated(world, X, Y, Z, player, 1, 0.67F, 1.0F, 0.33F);
        GameTestChecks.check(
            "item selector second occupied slot fires two-based event",
            computer.lastEventIs("slot_click", 2, "right"));

        computer.events.clear();
        player.setSneaking(true);
        block.onBlockActivated(world, X, Y, Z, player, 1, 0.67F, 1.0F, 0.33F);
        GameTestChecks.check("item selector sneak click fires no event", computer.events.isEmpty());
        GameTestChecks.check("item selector sneak click does not open GUI", player.openGuiCalls == 0);
        player.setSneaking(false);

        block.onBlockActivated(world, X, Y, Z, player, 1, 0.1F, 1.0F, 0.1F);
        GameTestChecks.check("item selector click outside grid opens GUI", player.openGuiCalls == 1);
        GameTestChecks.check("item selector click outside grid fires no event", computer.events.isEmpty());
    }

    private static void checkOrientationClick(World world, BlockItemSelector block, TileItemSelector selector,
        RecordingComputer computer, RecordingPlayer player) {
        selector.setDisplays(
            new ItemStack[] { null, null, null, null, new ItemStack(Items.apple), null, null, null,
                new ItemStack(Items.stick) });
        world.setBlockMetadataWithNotify(X, Y, Z, SelectorOrientation.NORTH_DOWN.ordinal(), 3);
        computer.events.clear();
        player.openGuiCalls = 0;
        GameTestChecks.check(
            "item selector north-face click activates",
            block.onBlockActivated(world, X, Y, Z, player, 2, 0.5F, 0.5F, 0.0F));
        GameTestChecks.check(
            "item selector north-face click maps to middle slot",
            computer.lastEventIs("slot_click", 5, "right"));
        GameTestChecks.check("item selector north-face click does not open GUI", player.openGuiCalls == 0);

        world.setBlockMetadataWithNotify(X, Y, Z, SelectorOrientation.UP_SOUTH.ordinal(), 3);
        selector.setDisplays(
            new ItemStack[] { null, null, null, null, new ItemStack(Items.apple), null, null, null,
                new ItemStack(Items.stick) });
        computer.events.clear();
        GameTestChecks.check(
            "item selector top-face middle click activates",
            block.onBlockActivated(world, X, Y, Z, player, 1, 0.5F, 1.0F, 0.5F));
        GameTestChecks.check(
            "item selector top-face middle click maps to slot four",
            computer.lastEventIs("slot_click", 5, "right"));
    }

    private static void checkNbt(World world, TileItemSelector selector) {
        selector.setDisplays(
            new ItemStack[] { new ItemStack(Items.apple, 5), null, null, null, new ItemStack(Items.stick, 3) });
        selector.xCoord = X;
        selector.yCoord = Y;
        selector.zCoord = Z;

        NBTTagCompound tag = new NBTTagCompound();
        selector.writeToNBT(tag);
        GameTestChecks.check("item selector writes Stack0 canonical key", tag.hasKey("Stack0", 10));
        GameTestChecks.check("item selector writes Stack4 canonical key", tag.hasKey("Stack4", 10));
        GameTestChecks.check("item selector does not write legacy slot0 key", !tag.hasKey("slot0", 10));

        TileEntity loadedEntity = TileEntity.createAndLoadEntity(tag);
        GameTestChecks
            .check("item selector NBT createAndLoadEntity round-trips", loadedEntity instanceof TileItemSelector);
        if (loadedEntity instanceof TileItemSelector) {
            TileItemSelector loaded = (TileItemSelector) loadedEntity;
            GameTestChecks.check(
                "item selector NBT preserves slot zero item",
                loaded.getDisplay(0) != null && loaded.getDisplay(0)
                    .getItem() == Items.apple && loaded.getDisplay(0).stackSize == 1);
            GameTestChecks.check(
                "item selector NBT preserves slot four item",
                loaded.getDisplay(4) != null && loaded.getDisplay(4)
                    .getItem() == Items.stick);
            GameTestChecks.check("item selector NBT reconstructs grid size", loaded.getGridSize() == 2);
        }

        NBTTagCompound legacy = new NBTTagCompound();
        legacy.setString("id", "fuzziperipherals:item_selector");
        legacy.setInteger("x", X);
        legacy.setInteger("y", Y);
        legacy.setInteger("z", Z);
        NBTTagCompound legacyItem = new NBTTagCompound();
        new ItemStack(Items.redstone, 9).writeToNBT(legacyItem);
        legacy.setTag("slot4", legacyItem);
        TileEntity legacyLoaded = TileEntity.createAndLoadEntity(legacy);
        GameTestChecks.check(
            "item selector legacy slotN NBT loads",
            legacyLoaded instanceof TileItemSelector && ((TileItemSelector) legacyLoaded).getDisplay(4) != null
                && ((TileItemSelector) legacyLoaded).getDisplay(4)
                    .getItem() == Items.redstone
                && ((TileItemSelector) legacyLoaded).getDisplay(4).stackSize == 1);

        // Metadata is separate from tile NBT and must survive a block metadata write/read.
        world.setBlockMetadataWithNotify(X, Y, Z, SelectorOrientation.DOWN_WEST.ordinal(), 3);
        GameTestChecks.check(
            "item selector block metadata persists independently",
            world.getBlockMetadata(X, Y, Z) == SelectorOrientation.DOWN_WEST.ordinal());
        world.setBlockMetadataWithNotify(X, Y, Z, SelectorOrientation.UP_SOUTH.ordinal(), 3);
    }

    private static void checkContainerRouting(World world, RecordingPlayer player, BlockItemSelector block) {
        FuzziGuiHandler handler = new FuzziGuiHandler();
        Object serverGui = handler.getServerGuiElement(BlockItemSelector.GUI_ID, player, world, X, Y, Z);
        GameTestChecks.check("item selector opens its server container", serverGui instanceof ContainerItemSelector);
        if (serverGui instanceof ContainerItemSelector) {
            ContainerItemSelector container = (ContainerItemSelector) serverGui;
            GameTestChecks.check(
                "item selector container has nine ghost slots",
                container.inventorySlots.size() == 45 && container.getSlot(0)
                    .getSlotIndex() == 0);
            GameTestChecks.check(
                "item selector container blocks ghost automation",
                !container.canDragIntoSlot(container.getSlot(0)));
        }
    }

    private static void checkNoDrops(World world, BlockItemSelector block, TileItemSelector selector) {
        selector.setDisplays(
            new ItemStack[] { new ItemStack(Items.apple, 4), null, null, null, new ItemStack(Items.redstone, 3) });
        int meta = world.getBlockMetadata(X, Y, Z);
        List<ItemStack> drops = block.getDrops(world, X, Y, Z, meta, 0);
        GameTestChecks.check("item selector break drops only the block", drops.size() == 1);
        if (drops.size() == 1) {
            GameTestChecks.check(
                "item selector break drop is the selector block",
                drops.get(0)
                    .getItem() == Item.getItemFromBlock(block));
        }

        world.setBlockToAir(X, Y, Z);
        boolean foundDisplayDrop = false;
        for (Object entity : world.loadedEntityList) {
            if (!(entity instanceof EntityItem)) {
                continue;
            }
            EntityItem item = (EntityItem) entity;
            if (item.posX > X - 3 && item.posX < X + 4
                && item.posY > Y - 3
                && item.posY < Y + 4
                && item.posZ > Z - 3
                && item.posZ < Z + 4) {
                ItemStack stack = item.getEntityItem();
                if (stack != null && (stack.getItem() == Items.apple || stack.getItem() == Items.redstone)) {
                    foundDisplayDrop = true;
                }
            }
        }
        GameTestChecks.check("item selector break drops no display stacks", !foundDisplayDrop);
    }

    private static void checkRecipe(World world) {
        if (!eligibleForRecipe()) {
            GameTestChecks.check("item selector recipe disabled when crafting=false", findRecipe(world) == null);
            return;
        }
        ItemStack crafted = findRecipe(world);
        GameTestChecks.check(
            "item selector recipe is registered",
            crafted != null
                && crafted.getItem() == net.minecraft.item.Item.getItemFromBlock(ContentRegistry.itemSelector));
    }

    private static boolean eligibleForRecipe() {
        return Config.itemSelectorEnabled && Config.coreEnabled
            && Config.adaptersEnabled
            && Config.itemSelectorCrafting
            && ContentRegistry.itemSelector != null;
    }

    private static ItemStack findRecipe(World world) {
        InventoryCrafting recipeGrid = new InventoryCrafting(new Container() {

            @Override
            public boolean canInteractWith(EntityPlayer player) {
                return true;
            }
        }, 3, 3);
        ItemStack[] recipe = new ItemStack[] { new ItemStack(Items.iron_ingot), new ItemStack(Blocks.glass_pane),
            new ItemStack(Items.iron_ingot), new ItemStack(Blocks.glass_pane), new ItemStack(Items.redstone),
            new ItemStack(Blocks.glass_pane), new ItemStack(Items.iron_ingot), new ItemStack(Blocks.glass_pane),
            new ItemStack(Items.iron_ingot) };
        for (int i = 0; i < recipe.length; i++) {
            recipeGrid.setInventorySlotContents(i, recipe[i]);
        }
        return CraftingManager.getInstance()
            .findMatchingRecipe(recipeGrid, world);
    }

    private static void prepareBlock(World world, int x, int y, int z, int metadata) {
        world.setBlock(x, y - 1, z, Blocks.stone);
        world.setBlock(x, y, z, ContentRegistry.itemSelector, metadata, 3);
    }

    private static final class RecordingComputer implements IComputerAccess {

        final List<Object[]> events = new ArrayList<>();
        private final String name;

        private RecordingComputer(String name) {
            this.name = name;
        }

        boolean eventsContain(String event) {
            for (Object[] entry : events) {
                if (event.equals(entry[0])) {
                    return true;
                }
            }
            return false;
        }

        boolean lastEventIs(String event, int slot, String peripheralName) {
            if (events.isEmpty()) {
                return false;
            }
            Object[] entry = events.get(events.size() - 1);
            if (!event.equals(entry[0]) || !(entry[1] instanceof Object[])) {
                return false;
            }
            Object[] args = (Object[]) entry[1];
            return args.length == 2 && Integer.valueOf(slot)
                .equals(args[0]) && peripheralName.equals(args[1]);
        }

        @Override
        public String mount(String location, IMount mount) {
            return location;
        }

        @Override
        public String mount(String location, IMount mount, String label) {
            return location;
        }

        @Override
        public String mountWritable(String location, IWritableMount mount) {
            return location;
        }

        @Override
        public String mountWritable(String location, IWritableMount mount, String label) {
            return location;
        }

        @Override
        public void unmount(String location) {}

        @Override
        public int getID() {
            return 7;
        }

        @Override
        public void queueEvent(String event, Object[] args) {
            events.add(new Object[] { event, args });
        }

        @Override
        public String getAttachmentName() {
            return name;
        }
    }

    private static final class RecordingPlayer extends FakePlayer {

        int openGuiCalls;

        private RecordingPlayer(WorldServer world, String name) {
            super(world, new GameProfile(UUID.randomUUID(), name));
        }

        @Override
        public void openGui(Object mod, int modGuiId, World world, int x, int y, int z) {
            openGuiCalls++;
        }
    }
}
