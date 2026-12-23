package com.mrfuzzihead.fuzziperipherals.compat.postea;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;

import com.mrfuzzihead.fuzziperipherals.compat.postea.LegacyMappingTable.BlockKind;
import com.mrfuzzihead.fuzziperipherals.compat.postea.LegacyMappingTable.BlockRow;
import com.mrfuzzihead.fuzziperipherals.compat.postea.LegacyMappingTable.ItemKind;
import com.mrfuzzihead.fuzziperipherals.compat.postea.LegacyMappingTable.ItemRow;
import com.mrfuzzihead.fuzziperipherals.compat.postea.LegacyMappingTable.Target;
import com.mrfuzzihead.fuzziperipherals.gametest.GameTestChecks;

/** Runtime Postea handler checks for every verified mapping row. Uses reflection to stay Postea-optional. */
final class PosteaHandlerChecks {

    private static final int TX = 540;
    private static final int TY = 120;
    private static final int TZ = 8;
    private static final int RACK_CHILD_ID = 601;
    private static final int RACK_ENVIRONMENT_ID = 602;
    private static final int RACK_INTERFACE_ID = 603;

    private PosteaHandlerChecks() {}

    static void run(World world) {
        checkAllTileEntityRows(world);
        checkAllItemRows();
    }

    private static void checkAllTileEntityRows(World world) {
        LegacyRuntimeContext runtime = PosteaCompat.runtimeForTests();
        Integer previousSensor = runtime.legacyBlockId("PeripheralsPlusPlus:playerSensor");
        Integer previousEnvironment = runtime.legacyBlockId("PeripheralsPlusPlus:environmentScanner");
        Integer previousInterface = runtime.legacyBlockId("PeripheralsPlusPlus:playerInterface");
        try {
            runtime.registerLegacyBlockId("PeripheralsPlusPlus:playerSensor", RACK_CHILD_ID);
            runtime.registerLegacyBlockId("PeripheralsPlusPlus:environmentScanner", RACK_ENVIRONMENT_ID);
            runtime.registerLegacyBlockId("PeripheralsPlusPlus:playerInterface", RACK_INTERFACE_ID);
            for (BlockRow row : LegacyMappingTable.BLOCKS) {
                checkTileEntityRow(world, runtime, row);
            }
        } finally {
            runtime.registerLegacyBlockId(
                "PeripheralsPlusPlus:playerSensor",
                previousSensor == null ? -1 : previousSensor.intValue());
            runtime.registerLegacyBlockId(
                "PeripheralsPlusPlus:environmentScanner",
                previousEnvironment == null ? -1 : previousEnvironment.intValue());
            runtime.registerLegacyBlockId(
                "PeripheralsPlusPlus:playerInterface",
                previousInterface == null ? -1 : previousInterface.intValue());
        }
    }

    private static void checkTileEntityRow(World world, LegacyRuntimeContext runtime, BlockRow row) {
        Block targetBlock = PosteaCompat.targetBlock(row.target);
        String targetTileId = PosteaCompat.targetTileId(row.target);
        GameTestChecks.check(
            "postea: target content exists for block row " + row.oldName,
            targetBlock != null && targetTileId != null);
        if (targetBlock == null || targetTileId == null) {
            return;
        }
        Integer previous = runtime.legacyBlockId(row.oldName);
        int woolId = Block.getIdFromBlock(Blocks.wool);
        int validMeta = validMeta(row.kind);
        int expectedTargetMeta = expectedTargetMeta(row.kind, validMeta);
        try {
            runtime.registerLegacyBlockId(row.oldName, woolId);
            world.setBlock(TX, TY, TZ, Blocks.wool, validMeta, 3);
            NBTTagCompound oldTag = fixture(row, TX, TY, TZ, false);
            Object transformer = firstTransformer(row.oldTileId);
            Object blockInfo = invoke(transformer, oldTag, world, world.getChunkFromBlockCoords(TX, TZ));
            Object block = blockInfo == null ? null : field(blockInfo, "block");
            Object metadata = blockInfo == null ? null : field(blockInfo, "metadata");
            GameTestChecks.check(
                "postea: TE row " + row.oldName + " returns target block/meta",
                block == targetBlock && metadata instanceof Number
                    && ((Number) metadata).intValue() == expectedTargetMeta);
            Object tileFn = blockInfo == null ? null : field(blockInfo, "tileTransformer");
            NBTTagCompound converted = tileFn == null ? null : applyTileFn(tileFn, oldTag);
            GameTestChecks.check(
                "postea: TE row " + row.oldName + " converts NBT",
                converted != null && targetTileId.equals(converted.getString("id"))
                    && converted.getInteger("x") == TX
                    && converted.getInteger("y") == TY
                    && converted.getInteger("z") == TZ);
            checkConvertedFixture(row, converted);
            checkMetadataRange(world, runtime, row, transformer, validMeta);

            runtime.registerLegacyBlockId(row.oldName, Block.getIdFromBlock(Blocks.dirt));
            GameTestChecks.check(
                "postea: TE row " + row.oldName + " rejects mismatched block id",
                invoke(transformer, oldTag, world, world.getChunkFromBlockCoords(TX, TZ)) == null);
            runtime.registerLegacyBlockId(row.oldName, -1);
            GameTestChecks.check(
                "postea: TE row " + row.oldName + " rejects unresolved old id",
                invoke(transformer, oldTag, world, world.getChunkFromBlockCoords(TX, TZ)) == null);
            runtime.registerLegacyBlockId(row.oldName, woolId);

            world.setBlock(TX, TY, TZ, Blocks.wool, validMeta + 1, 3);
            GameTestChecks.check(
                "postea: TE row " + row.oldName + " rejects invalid metadata",
                invoke(transformer, oldTag, world, world.getChunkFromBlockCoords(TX, TZ)) == null);
            world.setBlock(TX, TY, TZ, Blocks.wool, validMeta, 3);

            if (supportsConversionFailure(row.kind)) {
                NBTTagCompound malformed = fixture(row, TX, TY, TZ, true);
                GameTestChecks.check(
                    "postea: TE row " + row.oldName + " leaves malformed NBT unconverted",
                    invoke(transformer, malformed, world, world.getChunkFromBlockCoords(TX, TZ)) == null);
            }
        } finally {
            runtime.registerLegacyBlockId(row.oldName, previous == null ? -1 : previous.intValue());
            world.setBlockToAir(TX, TY, TZ);
        }
    }

    private static void checkMetadataRange(World world, LegacyRuntimeContext runtime, BlockRow row, Object transformer,
        int validMeta) {
        int maxValidMeta = maxValidMeta(row.kind);
        if (maxValidMeta <= 0) {
            return;
        }
        int woolId = Block.getIdFromBlock(Blocks.wool);
        runtime.registerLegacyBlockId(row.oldName, woolId);
        boolean allMatch = true;
        for (int meta = 0; meta <= maxValidMeta; meta++) {
            world.setBlock(TX, TY, TZ, Blocks.wool, meta, 3);
            NBTTagCompound oldTag = fixture(row, TX, TY, TZ, false);
            Object blockInfo = invoke(transformer, oldTag, world, world.getChunkFromBlockCoords(TX, TZ));
            Object metadata = blockInfo == null ? null : field(blockInfo, "metadata");
            if (!(metadata instanceof Number) || ((Number) metadata).intValue() != expectedTargetMeta(row.kind, meta)) {
                allMatch = false;
            }
        }
        GameTestChecks.check("postea: TE row " + row.oldName + " preserves/converts every valid metadata", allMatch);
        world.setBlock(TX, TY, TZ, Blocks.wool, validMeta, 3);
    }

    private static int maxValidMeta(BlockKind kind) {
        switch (kind) {
            case PIM_TILE:
                return 1;
            case SELECTOR:
                return 11;
            case TICKET_MACHINE:
                return 3;
            case TELEPORTER_T1:
            case TELEPORTER_T2:
                return 5;
            default:
                return 0;
        }
    }

    private static void checkConvertedFixture(BlockRow row, NBTTagCompound converted) {
        if (converted == null) {
            return;
        }
        switch (row.kind) {
            case SELECTOR:
                GameTestChecks.check(
                    "postea: selector converted stack0 loads",
                    ItemStack.loadItemStackFromNBT(converted.getCompoundTag("Stack0")) != null);
                break;
            case TICKET_MACHINE:
                NBTTagList items = converted.getTagList("Items", Constants.NBT.TAG_COMPOUND);
                GameTestChecks.check(
                    "postea: ticket machine converted output loads",
                    items.tagCount() == 1 && ItemStack.loadItemStackFromNBT(items.getCompoundTagAt(0)) != null
                        && converted.hasKey("owner", Constants.NBT.TAG_STRING));
                break;
            case TELEPORTER_T1:
            case TELEPORTER_T2:
                GameTestChecks.check(
                    "postea: teleporter converted link loads",
                    converted.getTagList("links", Constants.NBT.TAG_COMPOUND)
                        .tagCount() == 1
                        && converted.getInteger("maxLinks") == (row.kind == BlockKind.TELEPORTER_T2 ? 8 : 1));
                break;
            case PLAYER_INTERFACE:
                GameTestChecks.check(
                    "postea: player interface converted card loads",
                    ItemStack.loadItemStackFromNBT(converted.getCompoundTag("card0")) != null);
                break;
            case PERIPHERAL_RACK:
                NBTTagList rackModules = converted.getTagList("modules", Constants.NBT.TAG_COMPOUND);
                GameTestChecks.check("postea: rack converted three modules exist", rackModules.tagCount() == 3);
                GameTestChecks.check(
                    "postea: rack converted player interface card loads",
                    rackModules.tagCount() == 3 && ItemStack.loadItemStackFromNBT(
                        rackModules.getCompoundTagAt(2)
                            .getCompoundTag("tile")
                            .getCompoundTag("card0"))
                        != null);
                break;
            case ME_BRIDGE:
                GameTestChecks.check(
                    "postea: me bridge converted node exists",
                    converted.hasKey("node", Constants.NBT.TAG_COMPOUND));
                break;
            default:
                break;
        }
    }

    private static void checkAllItemRows() {
        LegacyRuntimeContext runtime = PosteaCompat.runtimeForTests();
        Integer previousSensor = runtime.legacyBlockId("PeripheralsPlusPlus:playerSensor");
        Integer previousEnvironment = runtime.legacyBlockId("PeripheralsPlusPlus:environmentScanner");
        Integer previousInterface = runtime.legacyBlockId("PeripheralsPlusPlus:playerInterface");
        try {
            runtime.registerLegacyBlockId("PeripheralsPlusPlus:playerSensor", RACK_CHILD_ID);
            runtime.registerLegacyBlockId("PeripheralsPlusPlus:environmentScanner", RACK_ENVIRONMENT_ID);
            runtime.registerLegacyBlockId("PeripheralsPlusPlus:playerInterface", RACK_INTERFACE_ID);
            for (ItemRow row : LegacyMappingTable.ITEMS) {
                checkItemRow(runtime, row);
            }
        } finally {
            runtime.registerLegacyBlockId(
                "PeripheralsPlusPlus:playerSensor",
                previousSensor == null ? -1 : previousSensor.intValue());
            runtime.registerLegacyBlockId(
                "PeripheralsPlusPlus:environmentScanner",
                previousEnvironment == null ? -1 : previousEnvironment.intValue());
            runtime.registerLegacyBlockId(
                "PeripheralsPlusPlus:playerInterface",
                previousInterface == null ? -1 : previousInterface.intValue());
        }
    }

    private static void checkItemRow(LegacyRuntimeContext runtime, ItemRow row) {
        List<Object> handlers = itemHandlers(row.oldName);
        GameTestChecks.check("postea: item handler exists for " + row.oldName, !handlers.isEmpty());
        if (handlers.isEmpty()) {
            return;
        }
        Item targetItem = row.kind == ItemKind.REPEATER_LINKER_PAYLOAD ? null : PosteaCompat.targetItem(row.target);
        if (row.kind != ItemKind.REPEATER_LINKER_PAYLOAD) {
            GameTestChecks.check(
                "postea: target item exists for " + row.oldName,
                targetItem != null && Item.getIdFromItem(targetItem) > 0);
            if (targetItem == null || Item.getIdFromItem(targetItem) <= 0) {
                return;
            }
        }
        if (row.kind == ItemKind.SIMPLE) {
            checkSimpleItemRow(row, handlers, targetItem);
        } else if (row.kind == ItemKind.TELEPORTER_T2_PAYLOAD) {
            checkT2ItemRow(handlers, targetItem, Item.getIdFromItem(targetItem));
        } else if (row.kind == ItemKind.RACK_SNAPSHOT) {
            checkRackItemRow(runtime, handlers, targetItem, Item.getIdFromItem(targetItem));
        } else if (row.kind == ItemKind.REPEATER_LINKER_PAYLOAD) {
            checkRepeaterItemRow(handlers);
        }
    }

    private static void checkSimpleItemRow(ItemRow row, List<Object> handlers, Item targetItem) {
        int oldDamage = 1;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("postea_marker", "keep");
        NBTTagCompound stack = itemStack(12345, oldDamage, tag);
        GameTestChecks.check(
            "postea: simple item mapping applies for " + row.oldName,
            applyHandlers(handlers, row.oldName, stack));
        GameTestChecks.check(
            "postea: simple item target id/meta for " + row.oldName,
            LegacyStacks.numericId(stack) == Item.getIdFromItem(targetItem)
                && stack.getShort("Damage") == (short) (row.preserveMeta ? oldDamage : 0)
                && stack.hasKey("tag", Constants.NBT.TAG_COMPOUND)
                && "keep".equals(
                    stack.getCompoundTag("tag")
                        .getString("postea_marker")));
    }

    private static void checkT2ItemRow(List<Object> handlers, Item targetItem, int targetId) {
        NBTTagCompound tag = new NBTTagCompound();
        NBTTagCompound display = new NBTTagCompound();
        display.setString("Name", "T2 Snapshot");
        tag.setTag("display", display);
        NBTTagCompound stack = itemStack(12345, 4, tag);
        GameTestChecks.check(
            "postea: T2 item payload applies",
            applyHandlers(handlers, "PeripheralsPlusPlus:teleporterT2", stack));
        NBTTagCompound tile = stack.getCompoundTag("tag")
            .getCompoundTag("tile");
        GameTestChecks.check("postea: T2 item payload writes target id", LegacyStacks.numericId(stack) == targetId);
        GameTestChecks.check("postea: T2 item payload resets damage", stack.getShort("Damage") == 0);
        GameTestChecks.check("postea: T2 item payload writes capacity", tile.getInteger("maxLinks") == 8);
        GameTestChecks.check(
            "postea: T2 item payload preserves display",
            "T2 Snapshot".equals(
                stack.getCompoundTag("tag")
                    .getCompoundTag("display")
                    .getString("Name")));
        GameTestChecks
            .check("postea: T2 target item is teleporter", targetItem == PosteaCompat.targetItem(Target.TELEPORTER));
    }

    private static void checkRackItemRow(LegacyRuntimeContext runtime, List<Object> handlers, Item targetItem,
        int targetId) {
        NBTTagCompound oldRoot = new NBTTagCompound();
        oldRoot.setIntArray("ids", new int[] { RACK_CHILD_ID, RACK_ENVIRONMENT_ID, RACK_INTERFACE_ID });
        NBTTagCompound interfaceChild = new NBTTagCompound();
        NBTTagList interfaceItems = new NBTTagList();
        interfaceItems.appendTag(namedStack("PeripheralsPlusPlus:permCard", 1, 0));
        interfaceChild.setTag("items", interfaceItems);
        oldRoot.setTag("playerInterfacePPP", interfaceChild);
        NBTTagCompound stack = itemStack(12345, 4, oldRoot);
        GameTestChecks.check(
            "postea: rack item payload applies",
            applyHandlers(handlers, "PeripheralsPlusPlus:peripheralContainer", stack));
        NBTTagCompound tile = stack.getCompoundTag("tag")
            .getCompoundTag("tile");
        GameTestChecks.check("postea: rack item payload writes target id", LegacyStacks.numericId(stack) == targetId);
        GameTestChecks.check("postea: rack item payload resets damage", stack.getShort("Damage") == 0);
        NBTTagList rackModules = tile.getTagList("modules", Constants.NBT.TAG_COMPOUND);
        GameTestChecks.check("postea: rack item payload writes module list", rackModules.tagCount() == 3);
        GameTestChecks.check(
            "postea: rack item payload writes player interface tile",
            rackModules.tagCount() == 3 && ItemStack.loadItemStackFromNBT(
                rackModules.getCompoundTagAt(2)
                    .getCompoundTag("tile")
                    .getCompoundTag("card0"))
                != null);

        NBTTagCompound badRoot = new NBTTagCompound();
        badRoot.setIntArray("ids", new int[] { 9999 });
        NBTTagCompound badStack = itemStack(12345, 4, badRoot);
        GameTestChecks.check(
            "postea: rack item handler refuses unsupported contents",
            !applyHandlers(handlers, "PeripheralsPlusPlus:peripheralContainer", badStack)
                && LegacyStacks.numericId(badStack) == 12345
                && badStack.getShort("Damage") == 4);
        GameTestChecks.check(
            "postea: rack target item is peripheral rack",
            targetItem == PosteaCompat.targetItem(Target.PERIPHERAL_RACK));
    }

    private static void checkRepeaterItemRow(List<Object> handlers) {
        Item linker = PosteaCompat.targetItem(Target.TELEPORTER_LINKER);
        GameTestChecks
            .check("postea: teleporter linker target exists", linker != null && Item.getIdFromItem(linker) > 0);
        if (linker == null) {
            return;
        }
        NBTTagCompound plainTag = new NBTTagCompound();
        plainTag.setString("custom", "keep");
        NBTTagCompound plain = itemStack(12345, 0, plainTag);
        GameTestChecks.check(
            "postea: plain repeater is not converted",
            !applyHandlers(handlers, "minecraft:repeater", plain) && LegacyStacks.numericId(plain) == 12345
                && "keep".equals(
                    plain.getCompoundTag("tag")
                        .getString("custom")));

        NBTTagCompound pendingTag = new NBTTagCompound();
        pendingTag.setInteger("p++LinkX", 10);
        pendingTag.setInteger("p++LinkY", 20);
        pendingTag.setInteger("p++LinkZ", 30);
        pendingTag.setInteger("p++LinkDim", -1);
        NBTTagCompound pending = itemStack(12345, 0, pendingTag);
        boolean applied = applyHandlers(handlers, "minecraft:repeater", pending);
        GameTestChecks.check("postea: pending repeater handler applies", applied);
        GameTestChecks.check(
            "postea: pending repeater writes target id",
            LegacyStacks.numericId(pending) == Item.getIdFromItem(linker));
        GameTestChecks.check("postea: pending repeater resets damage", pending.getShort("Damage") == 0);
        GameTestChecks.check(
            "postea: pending repeater moves source fields",
            pending.getCompoundTag("tag")
                .getInteger("sourceDim") == -1
                && !pending.getCompoundTag("tag")
                    .hasKey("p++LinkX"));
    }

    private static Object firstTransformer(String oldTileId) {
        try {
            Class<?> registry = Class.forName("com.gtnewhorizons.postea.utility.TransformerRegistry");
            Method lookup = registry.getMethod("getTileEntityToNormalBlockTransformerFunction", String.class);
            Object handlers = lookup.invoke(null, oldTileId);
            if (handlers instanceof Collection) {
                for (Object candidate : (Collection<?>) handlers) {
                    return candidate;
                }
            }
        } catch (Throwable t) {
            GameTestChecks.check("postea: could not inspect TE transformer " + oldTileId + ": " + t, false);
        }
        return null;
    }

    private static Object invoke(Object transformer, NBTTagCompound tag, World world, Object chunk) {
        if (transformer == null) {
            return null;
        }
        try {
            Class<?> tri = Class.forName("com.gtnewhorizons.postea.api.TriFunction");
            return tri.getMethod("apply", Object.class, Object.class, Object.class)
                .invoke(transformer, tag, world, chunk);
        } catch (Throwable t) {
            GameTestChecks.check("postea: TE transformer invocation failed: " + t, false);
            return null;
        }
    }

    private static Object field(Object target, String name) {
        try {
            Field field = target.getClass()
                .getField(name);
            return field.get(target);
        } catch (Throwable t) {
            GameTestChecks.check("postea: BlockInfo field " + name + " readable: " + t, false);
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private static NBTTagCompound applyTileFn(Object tileFn, NBTTagCompound oldTag) {
        try {
            return (NBTTagCompound) ((java.util.function.Function<NBTTagCompound, NBTTagCompound>) tileFn)
                .apply(oldTag);
        } catch (Throwable t) {
            GameTestChecks.check("postea: tile transformer failed: " + t, false);
            return null;
        }
    }

    private static List<Object> itemHandlers(String oldName) {
        List<Object> result = new ArrayList<>();
        try {
            Class<?> registry = Class.forName("com.gtnewhorizons.postea.utility.TransformerRegistry");
            Field field = registry.getDeclaredField("ITEM_REPLACEMENT_MAP");
            field.setAccessible(true);
            Object multimap = field.get(null);
            Object values = multimap.getClass()
                .getMethod("get", Object.class)
                .invoke(multimap, oldName);
            if (values instanceof Iterable) {
                for (Object handler : (Iterable<?>) values) {
                    result.add(handler);
                }
            }
            return result;
        } catch (Throwable t) {
            GameTestChecks.check("postea: item handler registry readable for " + oldName + ": " + t, false);
            return Collections.emptyList();
        }
    }

    private static boolean applyHandlers(List<Object> handlers, String oldName, NBTTagCompound stack) {
        try {
            Class<?> iface = Class.forName("com.gtnewhorizons.postea.api.IItemStackTransformationHandler");
            Method apply = iface.getMethod("apply", String.class, NBTTagCompound.class);
            for (Object handler : handlers) {
                Object result = apply.invoke(handler, oldName, stack);
                if (Boolean.TRUE.equals(result)) {
                    return true;
                }
            }
            return false;
        } catch (Throwable t) {
            GameTestChecks.check("postea: item handler invocation failed for " + oldName + ": " + t, false);
            return false;
        }
    }

    private static NBTTagCompound itemStack(int oldId, int damage, NBTTagCompound tag) {
        NBTTagCompound stack = new NBTTagCompound();
        stack.setShort("id", (short) oldId);
        stack.setByte("Count", (byte) 1);
        stack.setShort("Damage", (short) damage);
        stack.setTag("tag", (NBTTagCompound) tag.copy());
        return stack;
    }

    private static int validMeta(BlockKind kind) {
        switch (kind) {
            case PIM_TILE:
                return 1;
            case SELECTOR:
                return 11;
            case TICKET_MACHINE:
                return 3;
            case TELEPORTER_T1:
            case TELEPORTER_T2:
                return 5;
            default:
                return 0;
        }
    }

    private static int expectedTargetMeta(BlockKind kind, int validMeta) {
        switch (kind) {
            case SELECTOR:
            case TELEPORTER_T1:
            case TELEPORTER_T2:
                return validMeta;
            case TICKET_MACHINE:
                return 1;
            default:
                return 0;
        }
    }

    private static boolean supportsConversionFailure(BlockKind kind) {
        switch (kind) {
            case SELECTOR:
            case TICKET_MACHINE:
            case TELEPORTER_T1:
            case TELEPORTER_T2:
            case PLAYER_INTERFACE:
            case PERIPHERAL_RACK:
                return true;
            default:
                return false;
        }
    }

    private static NBTTagCompound fixture(BlockRow row, int x, int y, int z, boolean malformed) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("id", row.oldTileId);
        tag.setInteger("x", x);
        tag.setInteger("y", y);
        tag.setInteger("z", z);
        switch (row.kind) {
            case SELECTOR:
                if (malformed) {
                    tag.setString("Stack0", "bad");
                } else {
                    tag.setTag("Stack0", namedStack("minecraft:stone", 1, 0));
                }
                break;
            case TICKET_MACHINE:
                if (malformed) {
                    tag.setString("Items", "bad");
                } else {
                    tag.setString("owner", "PosteaTester");
                    tag.setBoolean("hasTicket", true);
                    NBTTagList items = new NBTTagList();
                    items.appendTag(ticketEntry(2, namedStack("minecraft:paper", 1, 0)));
                    tag.setTag("Items", items);
                }
                break;
            case TELEPORTER_T1:
            case TELEPORTER_T2:
                if (malformed) {
                    tag.setString("links", "bad");
                } else {
                    tag.setString("tTag", "Home");
                    NBTTagList links = new NBTTagList();
                    links.appendTag(oldLink(3, 4, 5, -1));
                    tag.setTag("links", links);
                }
                break;
            case PLAYER_INTERFACE:
                if (malformed) {
                    tag.setString("items", "bad");
                } else {
                    NBTTagList items = new NBTTagList();
                    items.appendTag(namedStack("PeripheralsPlusPlus:permCard", 1, 0));
                    tag.setTag("items", items);
                }
                break;
            case PERIPHERAL_RACK:
                if (malformed) {
                    tag.setIntArray("ids", new int[] { 9999 });
                } else {
                    tag.setIntArray("ids", new int[] { RACK_CHILD_ID, RACK_ENVIRONMENT_ID, RACK_INTERFACE_ID });
                    NBTTagCompound child = new NBTTagCompound();
                    NBTTagList items = new NBTTagList();
                    items.appendTag(namedStack("PeripheralsPlusPlus:permCard", 1, 0));
                    child.setTag("items", items);
                    tag.setTag("playerInterfacePPP", child);
                }
                break;
            case ME_BRIDGE:
                NBTTagCompound node = new NBTTagCompound();
                node.setInteger("id", 42);
                tag.setTag("node", node);
                break;
            default:
                break;
        }
        return tag;
    }

    private static NBTTagCompound namedStack(String id, int count, int damage) {
        NBTTagCompound stack = new NBTTagCompound();
        stack.setString("id", id);
        stack.setByte("Count", (byte) count);
        stack.setShort("Damage", (short) damage);
        return stack;
    }

    private static NBTTagCompound ticketEntry(int slot, NBTTagCompound stack) {
        NBTTagCompound entry = (NBTTagCompound) stack.copy();
        entry.setByte("Slot", (byte) slot);
        return entry;
    }

    private static NBTTagCompound oldLink(int x, int y, int z, int dim) {
        NBTTagCompound link = new NBTTagCompound();
        link.setInteger("linkX", x);
        link.setInteger("linkY", y);
        link.setInteger("linkZ", z);
        link.setInteger("linkDim", dim);
        return link;
    }
}
