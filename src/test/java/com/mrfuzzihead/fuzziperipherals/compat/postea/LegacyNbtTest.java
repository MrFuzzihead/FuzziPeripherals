package com.mrfuzzihead.fuzziperipherals.compat.postea;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.compat.postea.LegacyNbt.RackModuleEntry;
import com.mrfuzzihead.fuzziperipherals.compat.postea.LegacyNbt.RackModuleKind;

class LegacyNbtTest {

    private static final Item APPLE = register("fuzziperipherals:legacy_test_apple", 320);
    private static final Item GEM = register("fuzziperipherals:legacy_test_gem", 321);
    private static final Item CARD = register("fuzziperipherals:legacy_test_card", 322);
    private static final Item TICKET = register("fuzziperipherals:legacy_test_ticket", 323);
    private static final Item EMERALD = register("fuzziperipherals:legacy_test_emerald", 324);
    private static final Item GOLD = register("fuzziperipherals:legacy_test_gold", 325);
    private static final Item DIAMOND = register("fuzziperipherals:legacy_test_diamond", 326);

    private static Item register(String name, int id) {
        Item item = new Item().setUnlocalizedName(name.replace(':', '_'));
        try {
            java.lang.reflect.Method addRaw = Item.itemRegistry.getClass()
                .getDeclaredMethod("addObjectRaw", int.class, String.class, Object.class);
            addRaw.setAccessible(true);
            addRaw.invoke(Item.itemRegistry, id, name, item);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not register legacy test item " + name, e);
        }
        return item;
    }

    private static final LegacyStacks.ItemResolver RESOLVER = new LegacyStacks.ItemResolver() {

        @Override
        public ItemStack resolveNamed(String name, int damage) {
            if ("minecraft:stone".equals(name)) {
                return new ItemStack(APPLE, 1, damage);
            }
            if ("minecraft:paper".equals(name)) {
                return new ItemStack(CARD, 1, damage);
            }
            if ("legacy:gem".equals(name)) {
                return new ItemStack(DIAMOND, 1, 0);
            }
            if ("PeripheralsPlusPlus:permCard".equals(name)) {
                return new ItemStack(CARD, 1, 0);
            }
            if ("Railcraft:routing.ticket".equals(name)) {
                return new ItemStack(TICKET, 1, 0);
            }
            return null;
        }

        @Override
        public ItemStack resolveLegacyId(int oldId, int damage) {
            if (oldId == 1234) {
                return new ItemStack(EMERALD, 1, 0);
            }
            if (oldId == 1235 || oldId == 70000) {
                return new ItemStack(GOLD, 1, 0);
            }
            if (oldId == Item.getIdFromItem(DIAMOND)) {
                return new ItemStack(DIAMOND, 1, damage);
            }
            return null;
        }
    };

    @Test
    void namedStackConvertsToNumericLiveStackAndKeepsTag() {
        NBTTagCompound old = new NBTTagCompound();
        old.setString("id", "minecraft:stone");
        old.setByte("Count", (byte) 5);
        old.setShort("Damage", (short) 2);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("custom", "kept");
        old.setTag("tag", tag);

        LegacyStacks.Result normal = LegacyStacks.convert(old, RESOLVER, false);
        assertTrue(normal.succeeded());
        assertFalse(normal.empty);
        ItemStack stack = ItemStack.loadItemStackFromNBT(normal.stack);
        assertNotNull(stack);
        assertEquals(APPLE, stack.getItem());
        assertEquals(5, stack.stackSize);
        assertEquals(2, stack.getItemDamage());
        assertEquals(
            "kept",
            stack.getTagCompound()
                .getString("custom"));

        LegacyStacks.Result normalized = LegacyStacks.convert(old, RESOLVER, true);
        assertTrue(normalized.succeeded());
        assertEquals(1, ItemStack.loadItemStackFromNBT(normalized.stack).stackSize);
        assertEquals(5, stack.stackSize, "conversion must not mutate the source stack");
    }

    @Test
    void numericLegacyIdConvertsAndNamelessEntriesAreEmpty() {
        NBTTagCompound old = new NBTTagCompound();
        old.setShort("id", (short) 1234);
        old.setByte("Count", (byte) 3);
        old.setShort("Damage", (short) 0);
        LegacyStacks.Result result = LegacyStacks.convert(old, RESOLVER, false);
        assertTrue(result.succeeded());
        ItemStack stack = ItemStack.loadItemStackFromNBT(result.stack);
        assertNotNull(stack);
        assertEquals(EMERALD, stack.getItem());
        assertEquals(3, stack.stackSize);

        LegacyStacks.Result empty = LegacyStacks.convert(new NBTTagCompound(), RESOLVER, false);
        assertTrue(empty.succeeded());
        assertTrue(empty.empty);

        NBTTagCompound zero = new NBTTagCompound();
        zero.setString("id", "minecraft:stone");
        zero.setByte("Count", (byte) 0);
        assertTrue(LegacyStacks.convert(zero, RESOLVER, false).empty);

        NBTTagCompound missing = new NBTTagCompound();
        missing.setString("id", "missing:item");
        missing.setByte("Count", (byte) 1);
        LegacyStacks.Result failed = LegacyStacks.convert(missing, RESOLVER, false);
        assertFalse(failed.succeeded());
        assertTrue(failed.error.contains("missing:item"));
    }

    @Test
    void extendedLegacyIdIsResolvedFromIdExt() {
        NBTTagCompound old = new NBTTagCompound();
        old.setShort("id", (short) 0);
        old.setInteger("idExt", 70000);
        old.setByte("Count", (byte) 2);
        old.setShort("Damage", (short) 0);
        LegacyStacks.Result result = LegacyStacks.convert(old, RESOLVER, false);
        assertTrue(result.succeeded(), result.error);
        ItemStack stack = ItemStack.loadItemStackFromNBT(result.stack);
        assertNotNull(stack);
        assertEquals(GOLD, stack.getItem());
        assertEquals(2, stack.stackSize);
    }

    @Test
    void selectorConvertsStringIdsAndDropsEmptySlots() {
        NBTTagCompound old = tile("openperipheral_selector", 4, 65, -7);
        old.setTag("Stack0", namedStack("minecraft:stone", 4, 1));
        old.setTag("Stack2", numericStack(1234, 3));
        old.setTag("Stack3", new NBTTagCompound());
        old.setTag("Stack8", namedStack("legacy:gem", 1, 0));

        LegacyNbt.Result result = LegacyNbt.convertSelector(old, RESOLVER, "fuzziperipherals:item_selector");
        assertTrue(result.succeeded(), result.error);
        NBTTagCompound out = result.tag;
        assertEquals("fuzziperipherals:item_selector", out.getString("id"));
        assertEquals(4, out.getInteger("x"));
        assertEquals(65, out.getInteger("y"));
        assertEquals(-7, out.getInteger("z"));
        assertTrue(out.hasKey("Stack0", Constants.NBT.TAG_COMPOUND));
        assertTrue(out.hasKey("Stack2", Constants.NBT.TAG_COMPOUND));
        assertFalse(out.hasKey("Stack3"));
        assertFalse(out.hasKey("Stack1"));
        assertEquals(
            APPLE,
            ItemStack.loadItemStackFromNBT(out.getCompoundTag("Stack0"))
                .getItem());
        assertEquals(
            EMERALD,
            ItemStack.loadItemStackFromNBT(out.getCompoundTag("Stack2"))
                .getItem());
        assertEquals(
            DIAMOND,
            ItemStack.loadItemStackFromNBT(out.getCompoundTag("Stack8"))
                .getItem());
        assertEquals(1, ItemStack.loadItemStackFromNBT(out.getCompoundTag("Stack0")).stackSize);
    }

    @Test
    void selectorFailsWithoutMutatingInputWhenAnyStackIsUnresolved() {
        NBTTagCompound old = tile("openperipheral_selector", 1, 2, 3);
        old.setTag("Stack0", namedStack("minecraft:stone", 1, 0));
        old.setTag("Stack1", namedStack("missing:item", 1, 0));
        NBTTagCompound snapshot = (NBTTagCompound) old.copy();
        LegacyNbt.Result result = LegacyNbt.convertSelector(old, RESOLVER, "fuzziperipherals:item_selector");
        assertFalse(result.succeeded());
        assertTrue(result.error.contains("Stack1"));
        assertEquals(snapshot, old);
    }

    @Test
    void ticketMachineConvertsInventoryOwnerAndMetadata() {
        NBTTagCompound old = tile("openperipheral_ticketmachine", 10, 64, 20);
        old.setString("owner", "Alice");
        old.setBoolean("hasTicket", true);
        old.setInteger("size", 3);
        NBTTagList items = new NBTTagList();
        items.appendTag(entry(0, namedStack("minecraft:paper", 5, 0)));
        items.appendTag(entry(1, new NBTTagCompound()));
        items.appendTag(entry(2, namedStack("Railcraft:routing.ticket", 2, 0)));
        old.setTag("Items", items);

        LegacyNbt.Result result = LegacyNbt.convertTicketMachine(old, RESOLVER, "fuzziperipherals:ticket_machine");
        assertTrue(result.succeeded(), result.error);
        NBTTagCompound out = result.tag;
        assertEquals("fuzziperipherals:ticket_machine", out.getString("id"));
        assertEquals("Alice", out.getString("owner"));
        assertFalse(out.hasKey("ownerId"));
        assertFalse(out.hasKey("hasTicket"));
        assertFalse(out.hasKey("size"));
        NBTTagList outItems = out.getTagList("Items", Constants.NBT.TAG_COMPOUND);
        assertEquals(2, outItems.tagCount());
        assertEquals(
            (byte) 0,
            outItems.getCompoundTagAt(0)
                .getByte("Slot"));
        assertEquals(
            (byte) 2,
            outItems.getCompoundTagAt(1)
                .getByte("Slot"));
        assertEquals(
            CARD,
            ItemStack.loadItemStackFromNBT(outItems.getCompoundTagAt(0))
                .getItem());
        assertEquals(5, ItemStack.loadItemStackFromNBT(outItems.getCompoundTagAt(0)).stackSize);
        assertEquals(
            TICKET,
            ItemStack.loadItemStackFromNBT(outItems.getCompoundTagAt(1))
                .getItem());
        assertEquals(1, LegacyNbt.ticketMachineMetadata(old));
    }

    @Test
    void ticketMachineRejectsInvalidSlotsAndUnresolvedStacks() {
        NBTTagCompound old = tile("openperipheral_ticketmachine", 0, 0, 0);
        NBTTagList items = new NBTTagList();
        items.appendTag(entry(3, namedStack("minecraft:paper", 1, 0)));
        old.setTag("Items", items);
        LegacyNbt.Result invalidSlot = LegacyNbt.convertTicketMachine(old, RESOLVER, "fuzziperipherals:ticket_machine");
        assertFalse(invalidSlot.succeeded());
        assertTrue(invalidSlot.error.contains("invalid slot"));

        NBTTagCompound missing = tile("openperipheral_ticketmachine", 0, 0, 0);
        NBTTagList badItems = new NBTTagList();
        badItems.appendTag(entry(0, namedStack("missing:item", 1, 0)));
        missing.setTag("Items", badItems);
        assertTrue(
            !LegacyNbt.convertTicketMachine(missing, RESOLVER, "fuzziperipherals:ticket_machine")
                .succeeded());
    }

    @Test
    void ticketMachineMetadataFallsBackToOutputSlot() {
        NBTTagCompound old = tile("openperipheral_ticketmachine", 0, 0, 0);
        NBTTagList items = new NBTTagList();
        items.appendTag(entry(2, namedStack("minecraft:paper", 1, 0)));
        old.setTag("Items", items);
        assertEquals(1, LegacyNbt.ticketMachineMetadata(old));
    }

    @Test
    void playerInterfaceConvertsItemsListToCardsAndCopiesSides() {
        NBTTagCompound old = tile("playerInterfacePPP", 12, 70, 30);
        NBTTagList items = new NBTTagList();
        items.appendTag(new NBTTagCompound());
        NBTTagCompound card = namedStack("PeripheralsPlusPlus:permCard", 1, 0);
        NBTTagCompound cardTag = new NBTTagCompound();
        cardTag.setBoolean("getStacks", true);
        cardTag.setBoolean("withdraw", true);
        card.setTag("tag", cardTag);
        items.appendTag(card);
        items.appendTag(new NBTTagCompound());
        old.setTag("items", items);
        old.setString("inputSide", "NORTH");
        old.setString("outputSide", "SOUTH");

        LegacyNbt.Result result = LegacyNbt.convertPlayerInterface(old, RESOLVER, "fuzziperipherals:player_interface");
        assertTrue(result.succeeded(), result.error);
        NBTTagCompound out = result.tag;
        assertEquals("fuzziperipherals:player_interface", out.getString("id"));
        assertFalse(out.hasKey("items"));
        assertTrue(out.hasKey("card1", Constants.NBT.TAG_COMPOUND));
        assertFalse(out.hasKey("card0"));
        assertFalse(out.hasKey("card2"));
        ItemStack cardStack = ItemStack.loadItemStackFromNBT(out.getCompoundTag("card1"));
        assertEquals(CARD, cardStack.getItem());
        assertTrue(
            cardStack.getTagCompound()
                .getBoolean("getStacks"));
        assertEquals("NORTH", out.getString("inputSide"));
        assertEquals("SOUTH", out.getString("outputSide"));
    }

    @Test
    void playerInterfaceFailsOnMalformedOrUnresolvedCard() {
        NBTTagCompound old = tile("playerInterfacePPP", 0, 0, 0);
        NBTTagList items = new NBTTagList();
        for (int i = 0; i < 9; i++) {
            items.appendTag(i == 8 ? namedStack("minecraft:stone", 1, 0) : new NBTTagCompound());
        }
        old.setTag("items", items);
        LegacyNbt.Result tooMany = LegacyNbt.convertPlayerInterface(old, RESOLVER, "fuzziperipherals:player_interface");
        assertFalse(tooMany.succeeded());
        assertTrue(tooMany.error.contains("items[8]"));

        NBTTagCompound bad = tile("playerInterfacePPP", 0, 0, 0);
        NBTTagList badItems = new NBTTagList();
        badItems.appendTag(namedStack("missing:item", 1, 0));
        bad.setTag("items", badItems);
        assertFalse(
            LegacyNbt.convertPlayerInterface(bad, RESOLVER, "fuzziperipherals:player_interface")
                .succeeded());
    }

    @Test
    void teleporterConvertsLinksNameAndTierTwoCapacity() {
        NBTTagCompound old = tile("teleporterT2", 100, 64, 100);
        old.setString("tTag", "Home");
        NBTTagList links = new NBTTagList();
        links.appendTag(oldLink(10, 20, 30, -1));
        links.appendTag(oldLink(40, 50, 60, 1));
        old.setTag("links", links);

        LegacyNbt.Result result = LegacyNbt.convertTeleporter(old, true, "fuzziperipherals:teleporter");
        assertTrue(result.succeeded(), result.error);
        NBTTagCompound out = result.tag;
        assertEquals("fuzziperipherals:teleporter", out.getString("id"));
        assertEquals(8, out.getInteger("maxLinks"));
        NBTTagList converted = out.getTagList("links", Constants.NBT.TAG_COMPOUND);
        assertEquals(2, converted.tagCount());
        NBTTagCompound first = converted.getCompoundTagAt(0);
        assertEquals(10, first.getInteger("x"));
        assertEquals(20, first.getInteger("y"));
        assertEquals(30, first.getInteger("z"));
        assertEquals(-1, first.getInteger("dim"));
        assertEquals("Home", first.getString("name"));
        assertFalse(old.hasKey("maxLinks"), "source NBT is not mutated");

        LegacyNbt.Result base = LegacyNbt
            .convertTeleporter(tile("teleporter", 0, 0, 0), false, "fuzziperipherals:teleporter");
        assertTrue(base.succeeded());
        assertEquals(1, base.tag.getInteger("maxLinks"));
        assertFalse(
            base.tag.getTagList("links", Constants.NBT.TAG_COMPOUND)
                .tagCount() > 0);
    }

    @Test
    void teleporterPreservesOverCapacityLegacyBaseLinksAndRejectsBrokenLinks() {
        NBTTagCompound old = tile("teleporter", 0, 0, 0);
        NBTTagList links = new NBTTagList();
        links.appendTag(oldLink(1, 2, 3, 0));
        links.appendTag(oldLink(4, 5, 6, 0));
        old.setTag("links", links);
        LegacyNbt.Result converted = LegacyNbt.convertTeleporter(old, false, "fuzziperipherals:teleporter");
        assertTrue(converted.succeeded());
        assertEquals(2, converted.tag.getInteger("maxLinks"));
        assertEquals(
            2,
            converted.tag.getTagList("links", Constants.NBT.TAG_COMPOUND)
                .tagCount());

        NBTTagCompound broken = tile("teleporter", 0, 0, 0);
        NBTTagList brokenList = new NBTTagList();
        NBTTagCompound incomplete = new NBTTagCompound();
        incomplete.setInteger("linkX", 1);
        brokenList.appendTag(incomplete);
        broken.setTag("links", brokenList);
        LegacyNbt.Result failed = LegacyNbt.convertTeleporter(broken, true, "fuzziperipherals:teleporter");
        assertFalse(failed.succeeded());
        assertTrue(failed.error.contains("links[0]"));
    }

    @Test
    void meBridgeCopiesNodeAndDropsUnknownFields() {
        NBTTagCompound old = tile("meBridge", 3, 4, 5);
        NBTTagCompound node = new NBTTagCompound();
        node.setInteger("id", 42);
        old.setTag("node", node);
        old.setInteger("unrelated", 9);

        LegacyNbt.Result result = LegacyNbt.convertMEBridge(old, "fuzziperipherals:me_bridge");
        assertTrue(result.succeeded());
        assertEquals(
            42,
            result.tag.getCompoundTag("node")
                .getInteger("id"));
        assertFalse(result.tag.hasKey("unrelated"));
        node.setInteger("id", 99);
        assertEquals(
            42,
            result.tag.getCompoundTag("node")
                .getInteger("id"),
            "node must be a copy");
    }

    @Test
    void bareTileKeepsOnlyTargetIdAndPosition() {
        NBTTagCompound old = tile("openperipheral_sensor", 7, 8, 9);
        old.setString("stale", "value");
        LegacyNbt.Result result = LegacyNbt.convertBareTile(old, "fuzziperipherals:sensor");
        assertTrue(result.succeeded());
        assertEquals("fuzziperipherals:sensor", result.tag.getString("id"));
        assertEquals(7, result.tag.getInteger("x"));
        assertEquals(8, result.tag.getInteger("y"));
        assertEquals(9, result.tag.getInteger("z"));
        assertFalse(result.tag.hasKey("stale"));
    }

    @Test
    void rackConvertsSupportedModulesAndPlayerInterfaceCards() {
        NBTTagCompound old = tile("peripheralContainer", 50, 60, 70);
        old.setIntArray("ids", new int[] { 111, 222 });
        NBTTagCompound child = new NBTTagCompound();
        NBTTagList items = new NBTTagList();
        items.appendTag(namedStack("PeripheralsPlusPlus:permCard", 1, 0));
        child.setTag("items", items);
        old.setTag("playerInterfacePPP", child);

        Map<Integer, RackModuleEntry> modules = new LinkedHashMap<>();
        modules.put(111, new RackModuleEntry(RackModuleKind.SENSOR, new ItemStack(APPLE, 1, 0), "playerSensor"));
        modules.put(
            222,
            new RackModuleEntry(RackModuleKind.PLAYER_INTERFACE, new ItemStack(DIAMOND, 1, 0), "playerInterfacePPP"));

        LegacyNbt.Result result = LegacyNbt
            .convertPeripheralRack(old, modules, RESOLVER, 6, "fuzziperipherals:peripheral_rack");
        assertTrue(result.succeeded(), result.error);
        NBTTagCompound out = result.tag;
        assertEquals("fuzziperipherals:peripheral_rack", out.getString("id"));
        NBTTagList outModules = out.getTagList("modules", Constants.NBT.TAG_COMPOUND);
        assertEquals(2, outModules.tagCount());
        NBTTagCompound first = outModules.getCompoundTagAt(0);
        assertEquals(
            APPLE,
            ItemStack.loadItemStackFromNBT(first.getCompoundTag("item"))
                .getItem());
        assertFalse(first.hasKey("tile"));
        NBTTagCompound second = outModules.getCompoundTagAt(1);
        assertEquals(
            DIAMOND,
            ItemStack.loadItemStackFromNBT(second.getCompoundTag("item"))
                .getItem());
        assertTrue(second.hasKey("tile", Constants.NBT.TAG_COMPOUND));
        assertTrue(
            second.getCompoundTag("tile")
                .hasKey("card0", Constants.NBT.TAG_COMPOUND));
    }

    @Test
    void rackLeavesUnsupportedOrOversizedContainersUnconverted() {
        NBTTagCompound old = tile("peripheralContainer", 0, 0, 0);
        old.setIntArray("ids", new int[] { 111, 999 });
        Map<Integer, RackModuleEntry> modules = Collections
            .singletonMap(111, new RackModuleEntry(RackModuleKind.SENSOR, new ItemStack(APPLE, 1, 0), "playerSensor"));
        LegacyNbt.Result unsupported = LegacyNbt
            .convertPeripheralRack(old, modules, RESOLVER, 6, "fuzziperipherals:peripheral_rack");
        assertFalse(unsupported.succeeded());
        assertTrue(unsupported.error.contains("999"));

        NBTTagCompound crowded = tile("peripheralContainer", 0, 0, 0);
        crowded.setIntArray("ids", new int[] { 111, 111, 111 });
        LegacyNbt.Result tooMany = LegacyNbt
            .convertPeripheralRack(crowded, modules, RESOLVER, 2, "fuzziperipherals:peripheral_rack");
        assertFalse(tooMany.succeeded());
        assertTrue(tooMany.error.contains("3 modules"));

        NBTTagCompound empty = tile("peripheralContainer", 0, 0, 0);
        LegacyNbt.Result emptyResult = LegacyNbt
            .convertPeripheralRack(empty, modules, RESOLVER, 6, "fuzziperipherals:peripheral_rack");
        assertTrue(emptyResult.succeeded());
        assertEquals(
            0,
            emptyResult.tag.getTagList("modules", Constants.NBT.TAG_COMPOUND)
                .tagCount());
    }

    @Test
    void repeaterLinkerPayloadMovesSourceFieldsAndRemovesStaleLore() {
        NBTTagCompound stack = new NBTTagCompound();
        stack.setShort("id", (short) 1);
        stack.setByte("Count", (byte) 1);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("p++LinkX", 10);
        tag.setInteger("p++LinkY", 20);
        tag.setInteger("p++LinkZ", 30);
        tag.setInteger("p++LinkDim", -1);
        tag.setString("unrelated", "keep");
        NBTTagCompound display = new NBTTagCompound();
        display.setString("Name", "Custom Name");
        NBTTagList lore = new NBTTagList();
        lore.appendTag(new net.minecraft.nbt.NBTTagString("Turtle Teleporter Link"));
        display.setTag("Lore", lore);
        tag.setTag("display", display);
        stack.setTag("tag", tag);
        assertTrue(LegacyNbt.convertRepeaterLinkerPayload(stack));
        NBTTagCompound out = stack.getCompoundTag("tag");
        assertEquals(-1, out.getInteger("sourceDim"));
        assertEquals(10, out.getInteger("sourceX"));
        assertEquals(20, out.getInteger("sourceY"));
        assertEquals(30, out.getInteger("sourceZ"));
        assertEquals("keep", out.getString("unrelated"));
        assertFalse(out.hasKey("p++LinkX"));
        assertFalse(
            out.getCompoundTag("display")
                .hasKey("Lore"));
        assertEquals(
            "Custom Name",
            out.getCompoundTag("display")
                .getString("Name"));
        assertFalse(LegacyNbt.convertRepeaterLinkerPayload(stack));
    }

    @Test
    void tierTwoTeleporterItemPayloadAddsCapacityAndPreservesOtherTag() {
        NBTTagCompound stack = new NBTTagCompound();
        NBTTagCompound tag = new NBTTagCompound();
        NBTTagCompound display = new NBTTagCompound();
        display.setString("Name", "T2");
        tag.setTag("display", display);
        stack.setTag("tag", tag);
        assertTrue(LegacyNbt.convertTierTwoTeleporterItemPayload(stack, "fuzziperipherals:teleporter"));
        NBTTagCompound tile = stack.getCompoundTag("tag")
            .getCompoundTag("tile");
        assertEquals("fuzziperipherals:teleporter", tile.getString("id"));
        assertEquals(8, tile.getInteger("maxLinks"));
        assertEquals(
            "T2",
            stack.getCompoundTag("tag")
                .getCompoundTag("display")
                .getString("Name"));
    }

    @Test
    void rackItemPayloadCreatesTileSnapshotAndRejectsUnsupportedContents() {
        Map<Integer, RackModuleEntry> modules = new LinkedHashMap<>();
        modules.put(111, new RackModuleEntry(RackModuleKind.SENSOR, new ItemStack(APPLE, 1, 0), "playerSensor"));
        NBTTagCompound stack = new NBTTagCompound();
        NBTTagCompound oldRoot = tile("peripheralContainer", 3, 4, 5);
        oldRoot.setIntArray("ids", new int[] { 111 });
        stack.setTag("tag", oldRoot);
        LegacyNbt.Result converted = LegacyNbt
            .convertPeripheralContainerItemPayload(stack, modules, RESOLVER, 6, "fuzziperipherals:peripheral_rack");
        assertTrue(converted.succeeded(), converted.error);
        assertFalse(
            stack.getCompoundTag("tag")
                .hasKey("ids"));
        NBTTagCompound tile = stack.getCompoundTag("tag")
            .getCompoundTag("tile");
        assertEquals("fuzziperipherals:peripheral_rack", tile.getString("id"));
        assertEquals(
            1,
            tile.getTagList("modules", Constants.NBT.TAG_COMPOUND)
                .tagCount());

        NBTTagCompound bad = new NBTTagCompound();
        NBTTagCompound badRoot = tile("peripheralContainer", 3, 4, 5);
        badRoot.setIntArray("ids", new int[] { 999 });
        bad.setTag("tag", badRoot);
        NBTTagCompound unchanged = (NBTTagCompound) bad.copy();
        LegacyNbt.Result failed = LegacyNbt
            .convertPeripheralContainerItemPayload(bad, modules, RESOLVER, 6, "fuzziperipherals:peripheral_rack");
        assertFalse(failed.succeeded());
        assertEquals(unchanged, bad);
    }

    @Test
    void malformedLegacyListsAreRejectedWithoutMutation() {
        NBTTagCompound selector = tile("openperipheral_selector", 0, 0, 0);
        selector.setString("Stack0", "not a compound");
        assertFalse(
            LegacyNbt.convertSelector(selector, RESOLVER, "fuzziperipherals:item_selector")
                .succeeded());

        NBTTagCompound ticket = tile("openperipheral_ticketmachine", 0, 0, 0);
        ticket.setString("Items", "not a list");
        assertFalse(
            LegacyNbt.convertTicketMachine(ticket, RESOLVER, "fuzziperipherals:ticket_machine")
                .succeeded());

        NBTTagCompound playerInterface = tile("playerInterfacePPP", 0, 0, 0);
        playerInterface.setInteger("items", 1);
        assertFalse(
            LegacyNbt.convertPlayerInterface(playerInterface, RESOLVER, "fuzziperipherals:player_interface")
                .succeeded());

        NBTTagCompound teleporter = tile("teleporter", 0, 0, 0);
        teleporter.setString("links", "not a list");
        assertFalse(
            LegacyNbt.convertTeleporter(teleporter, false, "fuzziperipherals:teleporter")
                .succeeded());

        NBTTagCompound rack = tile("peripheralContainer", 0, 0, 0);
        rack.setString("ids", "not an array");
        assertFalse(
            LegacyNbt
                .convertPeripheralRack(
                    rack,
                    Collections.<Integer, RackModuleEntry>emptyMap(),
                    RESOLVER,
                    6,
                    "fuzziperipherals:peripheral_rack")
                .succeeded());
    }

    private static NBTTagCompound tile(String id, int x, int y, int z) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("id", id);
        tag.setInteger("x", x);
        tag.setInteger("y", y);
        tag.setInteger("z", z);
        return tag;
    }

    private static NBTTagCompound namedStack(String id, int count, int damage) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("id", id);
        tag.setByte("Count", (byte) count);
        tag.setShort("Damage", (short) damage);
        return tag;
    }

    private static NBTTagCompound numericStack(int id, int count) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setShort("id", (short) id);
        tag.setByte("Count", (byte) count);
        tag.setShort("Damage", (short) 0);
        return tag;
    }

    private static NBTTagCompound entry(int slot, NBTTagCompound stack) {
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
