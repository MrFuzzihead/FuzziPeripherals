package com.mrfuzzihead.fuzziperipherals.compat.postea;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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

class LegacyNbtCoverageTest {

    private static final Item ITEM = register("fuzziperipherals:edge_test_item", 340);

    private static final LegacyStacks.ItemResolver RESOLVER = new LegacyStacks.ItemResolver() {

        @Override
        public ItemStack resolveNamed(String name, int damage) {
            if ("minecraft:edge".equals(name)) {
                return new ItemStack(ITEM, 1, damage);
            }
            if ("PeripheralsPlusPlus:permCard".equals(name)) {
                return new ItemStack(ITEM, 1, 0);
            }
            return null;
        }

        @Override
        public ItemStack resolveLegacyId(int oldId, int damage) {
            return oldId == 4444 ? new ItemStack(ITEM, 1, 0) : null;
        }
    };

    @Test
    void cleanTileTagHandlesNullAndPartialCoordinates() {
        NBTTagCompound noOld = LegacyNbt.cleanTileTag("target:id", null);
        assertEquals("target:id", noOld.getString("id"));
        assertFalse(noOld.hasKey("x"));

        NBTTagCompound partial = new NBTTagCompound();
        partial.setInteger("x", 1);
        partial.setInteger("y", 2);
        NBTTagCompound partialOut = LegacyNbt.cleanTileTag("target:id", partial);
        assertFalse(partialOut.hasKey("z"));
        assertFalse(partialOut.hasKey("x"));

        NBTTagCompound full = tile("old:id", 1, 2, 3);
        NBTTagCompound fullOut = LegacyNbt.cleanTileTag("target:id", full);
        assertEquals(1, fullOut.getInteger("x"));
        assertEquals(2, fullOut.getInteger("y"));
        assertEquals(3, fullOut.getInteger("z"));
    }

    @Test
    void stackConverterCoversEmptyIdsMissingCountBytesTagsAndTemplateBranches() throws Exception {
        NBTTagCompound emptyId = new NBTTagCompound();
        emptyId.setString("id", "");
        emptyId.setByte("Count", (byte) 1);
        LegacyStacks.Result emptyIdResult = LegacyStacks.convert(emptyId, RESOLVER, false);
        assertFalse(emptyIdResult.succeeded());
        assertTrue(emptyIdResult.error.contains("empty item id"));

        NBTTagCompound missingCount = new NBTTagCompound();
        missingCount.setString("id", "minecraft:edge");
        assertTrue(LegacyStacks.convert(missingCount, RESOLVER, false).empty);

        NBTTagCompound intId = new NBTTagCompound();
        intId.setInteger("id", 4444);
        intId.setByte("Count", (byte) 1);
        assertEquals(4444, LegacyStacks.numericId(intId));
        LegacyStacks.Result intIdResult = LegacyStacks.convert(intId, RESOLVER, false);
        assertTrue(intIdResult.succeeded(), intIdResult.error);
        assertEquals(
            ITEM,
            ItemStack.loadItemStackFromNBT(intIdResult.stack)
                .getItem());

        NBTTagCompound unsigned = new NBTTagCompound();
        unsigned.setByte("id", (byte) 5);
        assertEquals(5, LegacyStacks.numericId(unsigned));
        assertEquals(0, LegacyStacks.numericId(new NBTTagCompound()));

        NBTTagCompound missingDamage = new NBTTagCompound();
        missingDamage.setString("id", "minecraft:edge");
        missingDamage.setByte("Count", (byte) 1);
        NBTTagCompound emptyTag = new NBTTagCompound();
        missingDamage.setTag("tag", emptyTag);
        LegacyStacks.Result noDamage = LegacyStacks.convert(missingDamage, RESOLVER, false);
        assertTrue(noDamage.succeeded());
        ItemStack loaded = ItemStack.loadItemStackFromNBT(noDamage.stack);
        assertNotNull(loaded);
        assertEquals(0, loaded.getItemDamage());
        assertNull(loaded.getTagCompound());

        NBTTagCompound stringTag = new NBTTagCompound();
        stringTag.setString("id", "minecraft:edge");
        stringTag.setByte("Count", (byte) 1);
        stringTag.setString("tag", "not-a-compound");
        assertTrue(
            LegacyStacks.convert(stringTag, RESOLVER, false)
                .succeeded());

        ItemStack negativeTemplate = new ItemStack(ITEM, 1, 0);
        java.lang.reflect.Field damageField = ItemStack.class.getDeclaredField("itemDamage");
        damageField.setAccessible(true);
        damageField.setInt(negativeTemplate, -1);
        LegacyStacks.ItemResolver negativeResolver = new LegacyStacks.ItemResolver() {

            @Override
            public ItemStack resolveNamed(String name, int damage) {
                return negativeTemplate;
            }

            @Override
            public ItemStack resolveLegacyId(int oldId, int damage) {
                return negativeTemplate;
            }
        };
        NBTTagCompound negativeInput = new NBTTagCompound();
        negativeInput.setString("id", "minecraft:edge");
        negativeInput.setByte("Count", (byte) 1);
        negativeInput.setShort("Damage", (short) 7);
        LegacyStacks.Result negativeResult = LegacyStacks.convert(negativeInput, negativeResolver, false);
        assertTrue(negativeResult.succeeded());
        assertEquals(
            7,
            ItemStack.loadItemStackFromNBT(negativeResult.stack)
                .getItemDamage());

        ItemStack noItemTemplate = new ItemStack((Item) null, 1, 0);
        LegacyStacks.ItemResolver noItemResolver = new LegacyStacks.ItemResolver() {

            @Override
            public ItemStack resolveNamed(String name, int damage) {
                return noItemTemplate;
            }

            @Override
            public ItemStack resolveLegacyId(int oldId, int damage) {
                return noItemTemplate;
            }
        };
        LegacyStacks.Result noItem = LegacyStacks.convert(negativeInput, noItemResolver, false);
        assertFalse(noItem.succeeded());
        assertTrue(noItem.error.contains("unresolved item id minecraft:edge"));
    }

    @Test
    void ticketMachineHandlesEmptyEntriesMissingOwnerAndMetadataEdges() {
        NBTTagCompound noOwner = tile("openperipheral_ticketmachine", 0, 0, 0);
        NBTTagList items = new NBTTagList();
        items.appendTag(new NBTTagCompound());
        items.appendTag(entry(1, namedStack("minecraft:edge", 1, 0)));
        noOwner.setTag("Items", items);
        noOwner.setString("owner", "not-a-string-placeholder");
        noOwner.setInteger("owner", 5);
        LegacyNbt.Result result = LegacyNbt.convertTicketMachine(noOwner, RESOLVER, "fuzziperipherals:ticket_machine");
        assertTrue(result.succeeded(), result.error);
        assertFalse(result.tag.hasKey("owner"));
        assertEquals(
            1,
            result.tag.getTagList("Items", Constants.NBT.TAG_COMPOUND)
                .tagCount());

        NBTTagCompound noItems = tile("openperipheral_ticketmachine", 0, 0, 0);
        assertTrue(
            LegacyNbt.convertTicketMachine(noItems, RESOLVER, "fuzziperipherals:ticket_machine")
                .succeeded());

        assertEquals(0, LegacyNbt.ticketMachineMetadata(null));
        assertEquals(0, LegacyNbt.ticketMachineMetadata(new NBTTagCompound()));
        NBTTagCompound flagOnly = new NBTTagCompound();
        flagOnly.setBoolean("hasTicket", true);
        assertEquals(1, LegacyNbt.ticketMachineMetadata(flagOnly));
        NBTTagCompound zeroOutput = new NBTTagCompound();
        NBTTagList zeroItems = new NBTTagList();
        NBTTagCompound emptyOutput = new NBTTagCompound();
        emptyOutput.setByte("Slot", (byte) 2);
        emptyOutput.setByte("Count", (byte) 0);
        zeroItems.appendTag(emptyOutput);
        zeroOutput.setTag("Items", zeroItems);
        assertEquals(0, LegacyNbt.ticketMachineMetadata(zeroOutput));
    }

    @Test
    void playerInterfaceHandlesNullOldTagAndMissingSides() {
        LegacyNbt.Result nullState = LegacyNbt.convertPlayerInterfaceState(null, RESOLVER);
        assertTrue(nullState.succeeded());
        assertTrue(nullState.tag.hasNoTags());

        NBTTagCompound noItems = tile("playerInterfacePPP", 4, 5, 6);
        noItems.setInteger("inputSide", 1);
        noItems.setInteger("outputSide", 2);
        LegacyNbt.Result state = LegacyNbt.convertPlayerInterfaceState(noItems, RESOLVER);
        assertTrue(state.succeeded());
        assertFalse(state.tag.hasKey("inputSide"));
        assertFalse(state.tag.hasKey("outputSide"));
        assertFalse(state.tag.hasKey("items"));

        LegacyNbt.Result nullOld = LegacyNbt
            .convertPlayerInterface(null, RESOLVER, "fuzziperipherals:player_interface");
        assertTrue(nullOld.succeeded());
        assertEquals("fuzziperipherals:player_interface", nullOld.tag.getString("id"));
        assertFalse(nullOld.tag.hasKey("x"));
    }

    @Test
    void teleporterRejectsNineLinksAndHandlesBlankNameAndFullEightLinks() {
        NBTTagCompound tooMany = tile("teleporter", 0, 0, 0);
        NBTTagList nine = new NBTTagList();
        for (int i = 0; i < 9; i++) {
            nine.appendTag(oldLink(i, i + 1, i + 2, 0));
        }
        tooMany.setTag("links", nine);
        LegacyNbt.Result failed = LegacyNbt.convertTeleporter(tooMany, true, "fuzziperipherals:teleporter");
        assertFalse(failed.succeeded());
        assertTrue(failed.error.contains("at most 8"));

        NBTTagCompound blankName = tile("teleporter", 0, 0, 0);
        blankName.setString("tTag", "   ");
        NBTTagList one = new NBTTagList();
        one.appendTag(oldLink(1, 2, 3, -1));
        blankName.setTag("links", one);
        LegacyNbt.Result unnamed = LegacyNbt.convertTeleporter(blankName, false, "fuzziperipherals:teleporter");
        assertTrue(unnamed.succeeded());
        assertFalse(
            unnamed.tag.getTagList("links", Constants.NBT.TAG_COMPOUND)
                .getCompoundTagAt(0)
                .hasKey("name"));

        NBTTagCompound eight = tile("teleporterT2", 0, 0, 0);
        NBTTagList eightLinks = new NBTTagList();
        for (int i = 0; i < 8; i++) {
            eightLinks.appendTag(oldLink(i, i, i, 0));
        }
        eight.setTag("links", eightLinks);
        LegacyNbt.Result full = LegacyNbt.convertTeleporter(eight, true, "fuzziperipherals:teleporter");
        assertTrue(full.succeeded());
        assertEquals(8, full.tag.getInteger("maxLinks"));
        assertEquals(
            8,
            full.tag.getTagList("links", Constants.NBT.TAG_COMPOUND)
                .tagCount());
    }

    @Test
    void meBridgeWithoutNodeStillConvertsCleanly() {
        LegacyNbt.Result result = LegacyNbt.convertMEBridge(tile("meBridge", 2, 3, 4), "fuzziperipherals:me_bridge");
        assertTrue(result.succeeded());
        assertEquals("fuzziperipherals:me_bridge", result.tag.getString("id"));
        assertFalse(result.tag.hasKey("node"));
    }

    @Test
    void rackEdgeCasesHandleMissingDisplayAndChildPayloadBranches() {
        NBTTagCompound emptyRack = tile("peripheralContainer", 0, 0, 0);
        LegacyNbt.Result empty = LegacyNbt.convertPeripheralRack(
            emptyRack,
            Collections.<Integer, RackModuleEntry>emptyMap(),
            RESOLVER,
            6,
            "fuzziperipherals:peripheral_rack");
        assertTrue(empty.succeeded());
        assertEquals(
            0,
            empty.tag.getTagList("modules", Constants.NBT.TAG_COMPOUND)
                .tagCount());
        assertEquals(RackModuleKind.SENSOR, new RackModuleEntry(RackModuleKind.SENSOR, null, null).kind);

        NBTTagCompound nullDisplay = tile("peripheralContainer", 0, 0, 0);
        nullDisplay.setIntArray("ids", new int[] { 1 });
        LegacyNbt.Result nullDisplayResult = LegacyNbt.convertPeripheralRack(
            nullDisplay,
            Collections.singletonMap(1, new RackModuleEntry(RackModuleKind.SENSOR, null, "playerSensor")),
            RESOLVER,
            6,
            "fuzziperipherals:peripheral_rack");
        assertFalse(nullDisplayResult.succeeded());
        assertTrue(nullDisplayResult.error.contains("missing target display item"));

        ItemStack display = new ItemStack((Item) null, 1, 0);
        RackModuleEntry noItemEntry = new RackModuleEntry(RackModuleKind.SENSOR, display, null);
        LegacyNbt.Result noItemResult = LegacyNbt.convertPeripheralRack(
            nullDisplay,
            Collections.singletonMap(1, noItemEntry),
            RESOLVER,
            6,
            "fuzziperipherals:peripheral_rack");
        assertFalse(noItemResult.succeeded());
        assertTrue(noItemResult.error.contains("missing target display item"));

        NBTTagCompound interfaceRack = tile("peripheralContainer", 0, 0, 0);
        interfaceRack.setIntArray("ids", new int[] { 2 });
        Map<Integer, RackModuleEntry> interfaceModules = new LinkedHashMap<>();
        interfaceModules.put(
            2,
            new RackModuleEntry(RackModuleKind.PLAYER_INTERFACE, new ItemStack(ITEM, 1, 0), "playerInterfacePPP"));
        LegacyNbt.Result emptyChild = LegacyNbt
            .convertPeripheralRack(interfaceRack, interfaceModules, RESOLVER, 6, "fuzziperipherals:peripheral_rack");
        assertTrue(emptyChild.succeeded());
        assertFalse(
            emptyChild.tag.getTagList("modules", Constants.NBT.TAG_COMPOUND)
                .getCompoundTagAt(0)
                .hasKey("tile"));

        NBTTagCompound childTag = new NBTTagCompound();
        NBTTagList badItems = new NBTTagList();
        badItems.appendTag(namedStack("missing:item", 1, 0));
        childTag.setTag("items", badItems);
        interfaceRack.setTag("playerInterfacePPP", childTag);
        LegacyNbt.Result badChild = LegacyNbt
            .convertPeripheralRack(interfaceRack, interfaceModules, RESOLVER, 6, "fuzziperipherals:peripheral_rack");
        assertFalse(badChild.succeeded());
        assertTrue(badChild.error.contains("contained player interface"));
    }

    @Test
    void itemPayloadHelpersHandleNullAndMissingTagInputs() {
        assertFalse(LegacyNbt.convertRepeaterLinkerPayload(null));
        assertFalse(LegacyNbt.convertRepeaterLinkerPayload(new NBTTagCompound()));
        NBTTagCompound missingField = new NBTTagCompound();
        NBTTagCompound missingTag = new NBTTagCompound();
        missingTag.setInteger("p++LinkX", 1);
        missingTag.setInteger("p++LinkY", 2);
        missingTag.setInteger("p++LinkZ", 3);
        missingField.setTag("tag", missingTag);
        assertFalse(LegacyNbt.convertRepeaterLinkerPayload(missingField));

        NBTTagCompound onlyLore = new NBTTagCompound();
        NBTTagCompound onlyLoreTag = new NBTTagCompound();
        onlyLoreTag.setInteger("p++LinkX", 1);
        onlyLoreTag.setInteger("p++LinkY", 2);
        onlyLoreTag.setInteger("p++LinkZ", 3);
        onlyLoreTag.setInteger("p++LinkDim", 0);
        NBTTagCompound display = new NBTTagCompound();
        NBTTagList lore = new NBTTagList();
        lore.appendTag(new net.minecraft.nbt.NBTTagString("old lore"));
        display.setTag("Lore", lore);
        onlyLoreTag.setTag("display", display);
        onlyLore.setTag("tag", onlyLoreTag);
        assertTrue(LegacyNbt.convertRepeaterLinkerPayload(onlyLore));
        assertFalse(
            onlyLore.getCompoundTag("tag")
                .hasKey("display"));

        assertFalse(LegacyNbt.convertTierTwoTeleporterItemPayload(null, "target"));
        NBTTagCompound noTag = new NBTTagCompound();
        assertTrue(LegacyNbt.convertTierTwoTeleporterItemPayload(noTag, "fuzziperipherals:teleporter"));
        assertEquals(
            8,
            noTag.getCompoundTag("tag")
                .getCompoundTag("tile")
                .getInteger("maxLinks"));

        assertFalse(
            LegacyNbt
                .convertPeripheralContainerItemPayload(
                    null,
                    Collections.<Integer, RackModuleEntry>emptyMap(),
                    RESOLVER,
                    6,
                    "target")
                .succeeded());
        NBTTagCompound emptyContainerItem = new NBTTagCompound();
        LegacyNbt.Result emptyItem = LegacyNbt.convertPeripheralContainerItemPayload(
            emptyContainerItem,
            Collections.<Integer, RackModuleEntry>emptyMap(),
            RESOLVER,
            6,
            "fuzziperipherals:peripheral_rack");
        assertTrue(emptyItem.succeeded());
        assertEquals(
            0,
            emptyContainerItem.getCompoundTag("tag")
                .getCompoundTag("tile")
                .getTagList("modules", Constants.NBT.TAG_COMPOUND)
                .tagCount());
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

    private static Item register(String name, int id) {
        Item item = new Item().setUnlocalizedName(name.replace(':', '_'));
        try {
            java.lang.reflect.Method addRaw = Item.itemRegistry.getClass()
                .getDeclaredMethod("addObjectRaw", int.class, String.class, Object.class);
            addRaw.setAccessible(true);
            addRaw.invoke(Item.itemRegistry, id, name, item);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not register edge test item " + name, e);
        }
        return item;
    }
}
