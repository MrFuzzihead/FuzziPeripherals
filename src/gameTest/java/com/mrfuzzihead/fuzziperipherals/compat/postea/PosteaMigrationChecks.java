package com.mrfuzzihead.fuzziperipherals.compat.postea;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagFloat;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;
import com.mrfuzzihead.fuzziperipherals.bootstrap.ModuleRegistry;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.PosteaCompatModule;
import com.mrfuzzihead.fuzziperipherals.compat.postea.LegacyMappingTable.BlockRow;
import com.mrfuzzihead.fuzziperipherals.compat.postea.LegacyNbt.RackModuleEntry;
import com.mrfuzzihead.fuzziperipherals.compat.postea.LegacyNbt.RackModuleKind;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.rack.BlockPeripheralRack;
import com.mrfuzzihead.fuzziperipherals.content.rack.TilePeripheralRack;
import com.mrfuzzihead.fuzziperipherals.content.teleporter.BlockTeleporter;
import com.mrfuzzihead.fuzziperipherals.content.teleporter.TileTeleporter;
import com.mrfuzzihead.fuzziperipherals.gametest.GameTestChecks;

import cpw.mods.fml.common.Loader;

/**
 * Real Postea runtime checks. Postea types are accessed only by reflection so the same game test passes with and
 * without Postea installed (-PwithoutPostea).
 */
public final class PosteaMigrationChecks {

    private static final int X = 520;
    private static final int Y = 120;
    private static final int Z = 8;

    private PosteaMigrationChecks() {}

    public static void run(World world) {
        boolean posteaPresent = Loader.isModLoaded("postea");
        boolean expectedLoaded = Config.coreEnabled && Config.posteaMigrationEnabled && posteaPresent;
        GameTestChecks.check(
            "postea: module load state matches runtime",
            ModuleRegistry.isLoaded(PosteaCompatModule.ID) == expectedLoaded);
        if (!expectedLoaded) {
            GameTestChecks
                .check("postea: no mappings registered while unavailable", PosteaCompatReport.getBlockMappings() == 0);
            return;
        }
        GameTestChecks.check(
            "postea: all block mappings registered",
            PosteaCompatReport.getBlockMappings() == LegacyMappingTable.BLOCKS.size());
        GameTestChecks.check(
            "postea: all item mappings registered",
            PosteaCompatReport.getItemMappings() == LegacyMappingTable.ITEMS.size());
        GameTestChecks.check(
            "postea: all audited turtle upgrade ids active",
            PosteaCompatReport.getTurtleUpgradeIds() == LegacyUpgradeIds.turtleTargets()
                .size());
        GameTestChecks.check(
            "postea: all audited pocket upgrade ids active",
            PosteaCompatReport.getPocketUpgradeIds() == LegacyUpgradeIds.pocketTargets()
                .size());
        GameTestChecks.check(
            "postea: no legacy source mod skipped",
            PosteaCompatReport.getSkippedSources()
                .isEmpty());

        checkTileEntityRegistrations();
        checkTileEntityTransformerExecution(world);
        checkVersionedTransformerRegistration();
        checkVersionedCustomDataExecution();
        checkPlacementSnapshots(world);
        checkNumericComputerCraftItemIds();
        PosteaHandlerChecks.run(world);
    }

    private static void checkTileEntityRegistrations() {
        try {
            Class<?> registry = Class.forName("com.gtnewhorizons.postea.utility.TransformerRegistry");
            Method lookup = registry.getMethod("getTileEntityToNormalBlockTransformerFunction", String.class);
            boolean allRegistered = true;
            for (BlockRow row : LegacyMappingTable.BLOCKS) {
                Object value = lookup.invoke(null, row.oldTileId);
                if (!(value instanceof Collection) || ((Collection<?>) value).isEmpty()) {
                    allRegistered = false;
                    GameTestChecks.check("postea: tile transformer registered for " + row.oldTileId, false);
                }
            }
            GameTestChecks.check("postea: all block-row tile transformers registered", allRegistered);
        } catch (Throwable t) {
            GameTestChecks.check("postea: tile transformer registry readable: " + t, false);
        }
    }

    private static void checkTileEntityTransformerExecution(World world) {
        try {
            Class<?> registry = Class.forName("com.gtnewhorizons.postea.utility.TransformerRegistry");
            Method lookup = registry.getMethod("getTileEntityToNormalBlockTransformerFunction", String.class);
            BlockRow selectorRow = null;
            for (BlockRow row : LegacyMappingTable.BLOCKS) {
                if (row.kind == LegacyMappingTable.BlockKind.SELECTOR) {
                    selectorRow = row;
                }
            }
            if (selectorRow == null || ContentRegistry.itemSelector == null) {
                return;
            }
            int tx = X + 4;
            int ty = Y - 1;
            int tz = Z;
            world.setBlock(tx, ty, tz, Blocks.stone, 0, 3);
            LegacyRuntimeContext runtime = PosteaCompat.runtimeForTests();
            Integer previous = runtime.legacyBlockId(selectorRow.oldName);
            runtime.registerLegacyBlockId(selectorRow.oldName, Block.getIdFromBlock(Blocks.stone));
            try {
                Object handlers = lookup.invoke(null, selectorRow.oldTileId);
                Object transformer = null;
                if (handlers instanceof Collection) {
                    for (Object candidate : (Collection<?>) handlers) {
                        transformer = candidate;
                        break;
                    }
                }
                NBTTagCompound old = new NBTTagCompound();
                old.setString("id", selectorRow.oldTileId);
                old.setInteger("x", tx);
                old.setInteger("y", ty);
                old.setInteger("z", tz);
                NBTTagCompound stack = new NBTTagCompound();
                stack.setString("id", "minecraft:stone");
                stack.setByte("Count", (byte) 1);
                stack.setShort("Damage", (short) 0);
                old.setTag("Stack0", stack);
                Class<?> triFunction = Class.forName("com.gtnewhorizons.postea.api.TriFunction");
                Object blockInfo = transformer == null ? null
                    : triFunction.getMethod("apply", Object.class, Object.class, Object.class)
                        .invoke(transformer, old, world, world.getChunkFromBlockCoords(tx, tz));
                Object block = blockInfo == null ? null
                    : blockInfo.getClass()
                        .getField("block")
                        .get(blockInfo);
                Object metadata = blockInfo == null ? null
                    : blockInfo.getClass()
                        .getField("metadata")
                        .get(blockInfo);
                Object tileFn = blockInfo == null ? null
                    : blockInfo.getClass()
                        .getField("tileTransformer")
                        .get(blockInfo);
                NBTTagCompound converted = tileFn instanceof java.util.function.Function
                    ? (NBTTagCompound) ((java.util.function.Function) tileFn).apply(old)
                    : null;
                GameTestChecks.check(
                    "postea: registered TE transformer returns target selector block",
                    block == ContentRegistry.itemSelector && metadata instanceof Number
                        && ((Number) metadata).intValue() == 0);
                GameTestChecks.check(
                    "postea: registered TE transformer returns converted selector TE NBT",
                    converted != null && (FuzziPeripherals.MODID + ":item_selector").equals(converted.getString("id"))
                        && converted.hasKey("Stack0", 10)
                        && ItemStack.loadItemStackFromNBT(converted.getCompoundTag("Stack0")) != null);
                runtime.registerLegacyBlockId(selectorRow.oldName, previous == null ? -1 : previous.intValue());
            } finally {
                runtime.registerLegacyBlockId(selectorRow.oldName, previous == null ? -1 : previous.intValue());
                world.setBlockToAir(tx, ty, tz);
            }
        } catch (Throwable t) {
            GameTestChecks.check("postea: registered TE transformer executes: " + t, false);
        }
    }

    private static void checkVersionedTransformerRegistration() {
        try {
            Class<?> manager = Class.forName("com.gtnewhorizons.postea.api.VersionedReplacementManager");
            Method transformers = manager.getMethod("transformers");
            Object listValue = transformers.invoke(null);
            boolean found = false;
            if (listValue instanceof Iterable) {
                for (Object transformer : (Iterable<?>) listValue) {
                    Method key = transformer.getClass()
                        .getMethod("key");
                    Object keyValue = key.invoke(transformer);
                    if (LegacyUpgradeTransformer.KEY.equals(keyValue)) {
                        found = true;
                        Method currentVersion = transformer.getClass()
                            .getMethod("currentVersion");
                        GameTestChecks.check(
                            "postea: upgrade transformer is versioned",
                            ((Number) currentVersion.invoke(transformer)).intValue()
                                == LegacyUpgradeTransformer.VERSION);
                    }
                }
            }
            GameTestChecks.check("postea: versioned upgrade transformer registered", found);
        } catch (Throwable t) {
            GameTestChecks.check("postea: versioned transformer registry readable: " + t, false);
        }
    }

    private static void checkVersionedCustomDataExecution() {
        try {
            Class<?> manager = Class.forName("com.gtnewhorizons.postea.api.CustomDataReplacementManager");
            Method transform = manager.getMethod("transform", String.class, NBTTagCompound.class);
            NBTTagCompound root = new NBTTagCompound();
            root.setTag("turtle", stack("ComputerCraft:CC-TurtleExpanded", 0, turtleTag(102, 108)));
            root.setTag("pocket", stack("ComputerCraft:pocketComputer", 0, pocketTag(8)));
            transform.invoke(null, "fuzziperipherals:postea-check", root);
            NBTTagCompound turtle = root.getCompoundTag("turtle")
                .getCompoundTag("tag");
            NBTTagCompound pocket = root.getCompoundTag("pocket")
                .getCompoundTag("tag");
            GameTestChecks
                .check("postea: turtle string-id left upgrade rewritten", turtle.getShort("leftUpgrade") == 402);
            GameTestChecks
                .check("postea: turtle string-id right upgrade rewritten", turtle.getShort("rightUpgrade") == 410);
            GameTestChecks.check("postea: turtle upgrade data preserved", turtle.getInteger("fuelLevel") == 12);
            GameTestChecks.check("postea: pocket upgrade rewritten", pocket.getInteger("upgrade") == 20);
            GameTestChecks.check(
                "postea: pocket legacy container list renamed",
                !pocket.hasKey("upgrades") && pocket.hasKey(LegacyUpgradeNbt.POCKET_UPGRADES_KEY));
            NBTTagList list = pocket.getTagList(LegacyUpgradeNbt.POCKET_UPGRADES_KEY, 5);
            GameTestChecks.check(
                "postea: pocket container ids migrated and deduplicated",
                list.tagCount() == 2 && (int) list.func_150308_e(0) == 21 && (int) list.func_150308_e(1) == 999);
            NBTTagCompound stamps = root.getCompoundTag("POSTEA_VERSIONS");
            GameTestChecks.check(
                "postea: upgrade transformer stamped current version",
                stamps.getInteger(LegacyUpgradeTransformer.KEY) == LegacyUpgradeTransformer.VERSION);

            NBTTagList before = (NBTTagList) list.copy();
            transform.invoke(null, "fuzziperipherals:postea-check", root);
            GameTestChecks.check(
                "postea: already-stamped custom data is idempotent",
                root.getCompoundTag("pocket")
                    .getCompoundTag("tag")
                    .getTagList(LegacyUpgradeNbt.POCKET_UPGRADES_KEY, 5)
                    .tagCount() == before.tagCount());

            NBTTagCompound newer = new NBTTagCompound();
            newer.setTag("turtle", stack("ComputerCraft:CC-TurtleExpanded", 0, turtleTag(102, 108)));
            NBTTagCompound newerStamps = new NBTTagCompound();
            newerStamps.setInteger(LegacyUpgradeTransformer.KEY, LegacyUpgradeTransformer.VERSION + 1);
            newer.setTag("POSTEA_VERSIONS", newerStamps);
            boolean newerRejected = false;
            String message = "";
            try {
                transform.invoke(null, "fuzziperipherals:postea-check-newer", newer);
            } catch (InvocationTargetException e) {
                Throwable cause = e.getCause() == null ? e : e.getCause();
                message = String.valueOf(cause) + " " + String.valueOf(cause.getMessage());
                newerRejected = message.contains("cannot downgrade") || message.contains(LegacyUpgradeTransformer.KEY);
            }
            GameTestChecks.check("postea: newer data version fails clearly", newerRejected);
            GameTestChecks.check(
                "postea: failed newer-version transform leaves data unchanged",
                newer.getCompoundTag("turtle")
                    .getCompoundTag("tag")
                    .getShort("leftUpgrade") == 102 && newerStamps.getInteger(LegacyUpgradeTransformer.KEY) == 2);
        } catch (Throwable t) {
            GameTestChecks.check("postea: custom data transform executes: " + t, false);
        }
    }

    private static void checkPlacementSnapshots(World world) {
        if (!(world instanceof WorldServer)) {
            return;
        }
        WorldServer serverWorld = (WorldServer) world;
        FakePlayer player = FakePlayerFactory.getMinecraft(serverWorld);
        if (ContentRegistry.teleporter != null) {
            ItemStack stack = new ItemStack(ContentRegistry.teleporter);
            NBTTagCompound root = new NBTTagCompound();
            stack.writeToNBT(root);
            boolean payload = LegacyNbt
                .convertTierTwoTeleporterItemPayload(root, FuzziPeripherals.MODID + ":teleporter");
            ItemStack migrated = payload ? ItemStack.loadItemStackFromNBT(root) : null;
            world.setBlock(X, Y, Z, ContentRegistry.teleporter, 5, 3);
            if (migrated != null) {
                ((BlockTeleporter) ContentRegistry.teleporter).onBlockPlacedBy(world, X, Y, Z, player, migrated);
            }
            TileEntity tile = world.getTileEntity(X, Y, Z);
            GameTestChecks.check(
                "postea: migrated T2 item places an 8-link teleporter",
                tile instanceof TileTeleporter && ((TileTeleporter) tile).getMaxLinks() == 8);
            world.setBlockToAir(X, Y, Z);
        }
        if (ContentRegistry.peripheralRack != null && ContentRegistry.sensor != null) {
            NBTTagCompound oldContainer = new NBTTagCompound();
            oldContainer.setIntArray("ids", new int[] { 901 });
            NBTTagCompound stackRoot = new NBTTagCompound();
            Item rackItem = Item.getItemFromBlock(ContentRegistry.peripheralRack);
            stackRoot.setShort("id", (short) Item.getIdFromItem(rackItem));
            stackRoot.setByte("Count", (byte) 1);
            stackRoot.setShort("Damage", (short) 0);
            stackRoot.setTag("tag", oldContainer);
            Map<Integer, RackModuleEntry> modules = Collections.singletonMap(
                901,
                new RackModuleEntry(
                    RackModuleKind.SENSOR,
                    new ItemStack(Item.getItemFromBlock(ContentRegistry.sensor), 1, 0),
                    "playerSensor"));
            LegacyNbt.Result converted = LegacyNbt.convertPeripheralContainerItemPayload(
                stackRoot,
                modules,
                null,
                6,
                FuzziPeripherals.MODID + ":peripheral_rack");
            ItemStack migrated = converted.succeeded() ? ItemStack.loadItemStackFromNBT(stackRoot) : null;
            GameTestChecks
                .check("postea: rack item snapshot conversion succeeds", converted.succeeded() && migrated != null);
            world.setBlock(X + 2, Y, Z, ContentRegistry.peripheralRack, 0, 3);
            if (migrated != null) {
                ((BlockPeripheralRack) ContentRegistry.peripheralRack)
                    .onBlockPlacedBy(world, X + 2, Y, Z, player, migrated);
            }
            TileEntity rack = world.getTileEntity(X + 2, Y, Z);
            GameTestChecks.check(
                "postea: migrated rack item places a working sensor module",
                rack instanceof TilePeripheralRack && "sensor".equals(((TilePeripheralRack) rack).getModuleType(0)));
            world.setBlockToAir(X + 2, Y, Z);
        }
    }

    private static void checkNumericComputerCraftItemIds() {
        try {
            Class<?> manager = Class.forName("com.gtnewhorizons.postea.api.CustomDataReplacementManager");
            Method transform = manager.getMethod("transform", String.class, NBTTagCompound.class);
            Item turtleItem = Item.getItemFromBlock(dan200.computercraft.ComputerCraft.Blocks.turtleExpanded);
            Item pocketItem = dan200.computercraft.ComputerCraft.Items.pocketComputer;
            int turtleId = Item.getIdFromItem(turtleItem);
            int pocketId = Item.getIdFromItem(pocketItem);
            NBTTagCompound root = new NBTTagCompound();
            NBTTagCompound turtle = new NBTTagCompound();
            turtle.setShort("id", (short) turtleId);
            turtle.setByte("Count", (byte) 1);
            turtle.setShort("Damage", (short) 0);
            turtle.setTag("tag", turtleTag(102, 108));
            root.setTag("numericTurtle", turtle);
            NBTTagCompound pocket = new NBTTagCompound();
            pocket.setShort("id", (short) pocketId);
            pocket.setByte("Count", (byte) 1);
            pocket.setShort("Damage", (short) 0);
            pocket.setTag("tag", pocketTag(7));
            root.setTag("numericPocket", pocket);
            transform.invoke(null, "fuzziperipherals:postea-check-numeric", root);
            GameTestChecks.check(
                "postea: numeric-id turtle upgrades rewritten",
                root.getCompoundTag("numericTurtle")
                    .getCompoundTag("tag")
                    .getShort("leftUpgrade") == 402);
            GameTestChecks.check(
                "postea: numeric-id pocket upgrade rewritten",
                root.getCompoundTag("numericPocket")
                    .getCompoundTag("tag")
                    .getInteger("upgrade") == 21);
        } catch (Throwable t) {
            GameTestChecks.check("postea: numeric ComputerCraft item id rewrite executes: " + t, false);
        }
    }

    private static NBTTagCompound stack(String id, int damage, NBTTagCompound tag) {
        NBTTagCompound stack = new NBTTagCompound();
        stack.setString("id", id);
        stack.setByte("Count", (byte) 1);
        stack.setShort("Damage", (short) damage);
        stack.setTag("tag", tag);
        return stack;
    }

    private static NBTTagCompound turtleTag(int left, int right) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setShort("leftUpgrade", (short) left);
        tag.setShort("rightUpgrade", (short) right);
        tag.setInteger("fuelLevel", 12);
        return tag;
    }

    private static NBTTagCompound pocketTag(int upgrade) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("upgrade", upgrade);
        NBTTagList upgrades = new NBTTagList();
        upgrades.appendTag(new NBTTagFloat(7f));
        upgrades.appendTag(new NBTTagFloat(999f));
        tag.setTag("upgrades", upgrades);
        return tag;
    }
}
