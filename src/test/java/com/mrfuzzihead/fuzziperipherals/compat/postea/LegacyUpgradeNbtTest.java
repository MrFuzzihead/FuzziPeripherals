package com.mrfuzzihead.fuzziperipherals.compat.postea;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;

import org.junit.jupiter.api.Test;

class LegacyUpgradeNbtTest {

    private static final Map<Integer, Integer> TURTLE = new HashMap<>();
    private static final Map<Integer, Integer> POCKET = new HashMap<>();
    private static final Set<Integer> TURTLE_IDS = new HashSet<>();
    private static final Set<Integer> POCKET_IDS = new HashSet<>();

    static {
        TURTLE.put(102, 402);
        TURTLE.put(180, 402);
        TURTLE.put(108, 410);
        TURTLE.put(105, 105); // identity entries are never rewritten
        POCKET.put(7, 21);
        POCKET.put(8, 20);
        TURTLE_IDS.add(500);
        POCKET_IDS.add(501);
    }

    @Test
    void placedTurtleTileEntityRewritesBothSidesAndType() {
        NBTTagCompound tile = new NBTTagCompound();
        tile.setString("id", "turtle");
        tile.setInteger("leftUpgrade", 102);
        tile.setInteger("rightUpgrade", 108);
        tile.setInteger("other", 7);
        assertTrue(LegacyUpgradeNbt.rewriteTileEntity(tile, TURTLE));
        assertEquals(402, tile.getInteger("leftUpgrade"));
        assertEquals(410, tile.getInteger("rightUpgrade"));
        assertEquals(7, tile.getInteger("other"));

        NBTTagCompound expanded = new NBTTagCompound();
        expanded.setString("id", "turtleex");
        expanded.setInteger("leftUpgrade", 0);
        expanded.setInteger("rightUpgrade", 180);
        assertTrue(LegacyUpgradeNbt.rewriteTileEntity(expanded, TURTLE));
        assertEquals(0, expanded.getInteger("leftUpgrade"));
        assertEquals(402, expanded.getInteger("rightUpgrade"));
    }

    @Test
    void nonTurtleTileAndUnknownOrLegacyIdsAreUntouched() {
        NBTTagCompound chest = new NBTTagCompound();
        chest.setString("id", "Chest");
        chest.setInteger("leftUpgrade", 102);
        assertFalse(LegacyUpgradeNbt.rewriteTileEntity(chest, TURTLE));
        assertEquals(102, chest.getInteger("leftUpgrade"));

        NBTTagCompound turtle = new NBTTagCompound();
        turtle.setString("id", "turtleadv");
        turtle.setInteger("leftUpgrade", 148);
        turtle.setInteger("rightUpgrade", 105);
        assertFalse(LegacyUpgradeNbt.rewriteTileEntity(turtle, TURTLE));
        assertEquals(148, turtle.getInteger("leftUpgrade"));
        assertEquals(105, turtle.getInteger("rightUpgrade"));
    }

    @Test
    void turtleItemStackUsesShortKeysAndNumericWorldId() {
        NBTTagCompound stack = stack(500, null);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setShort("leftUpgrade", (short) 102);
        tag.setShort("rightUpgrade", (short) 180);
        tag.setInteger("fuelLevel", 50);
        stack.setTag("tag", tag);
        assertTrue(LegacyUpgradeNbt.rewriteStack(stack, TURTLE, POCKET, TURTLE_IDS, POCKET_IDS));
        assertEquals(
            402,
            stack.getCompoundTag("tag")
                .getShort("leftUpgrade"));
        assertEquals(
            402,
            stack.getCompoundTag("tag")
                .getShort("rightUpgrade"));
        assertTrue(
            stack.getCompoundTag("tag")
                .hasKey("leftUpgrade", Constants.NBT.TAG_SHORT));
        assertEquals(
            50,
            stack.getCompoundTag("tag")
                .getInteger("fuelLevel"));
    }

    @Test
    void turtleItemNameStringIsRecognizedInCustomData() {
        NBTTagCompound stack = stack(0, "ComputerCraft:CC-TurtleExpanded");
        NBTTagCompound tag = new NBTTagCompound();
        tag.setShort("leftUpgrade", (short) 108);
        stack.setTag("tag", tag);
        assertTrue(LegacyUpgradeNbt.rewriteStack(stack, TURTLE, POCKET, TURTLE_IDS, POCKET_IDS));
        assertEquals(
            410,
            stack.getCompoundTag("tag")
                .getShort("leftUpgrade"));
    }

    @Test
    void pocketUpgradeIdAndLegacyContainerListAreMigrated() {
        NBTTagCompound stack = stack(501, null);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("upgrade", 8);
        NBTTagList upgrades = new NBTTagList();
        upgrades.appendTag(new net.minecraft.nbt.NBTTagFloat(7f));
        upgrades.appendTag(new net.minecraft.nbt.NBTTagFloat(999f));
        upgrades.appendTag(new net.minecraft.nbt.NBTTagFloat(7f));
        tag.setTag("upgrades", upgrades);
        tag.setInteger("computerID", 42);
        stack.setTag("tag", tag);

        assertTrue(LegacyUpgradeNbt.rewriteStack(stack, TURTLE, POCKET, TURTLE_IDS, POCKET_IDS));
        NBTTagCompound out = stack.getCompoundTag("tag");
        assertEquals(20, out.getInteger("upgrade"));
        assertFalse(out.hasKey("upgrades"));
        NBTTagList converted = out.getTagList(LegacyUpgradeNbt.POCKET_UPGRADES_KEY, Constants.NBT.TAG_FLOAT);
        assertEquals(2, converted.tagCount());
        assertEquals(21, (int) converted.func_150308_e(0));
        assertEquals(999, (int) converted.func_150308_e(1));
        assertEquals(42, out.getInteger("computerID"));
    }

    @Test
    void pocketStringNameAndUnknownUpgradeArePreserved() {
        NBTTagCompound stack = stack(0, "pocketComputer");
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("upgrade", 7);
        stack.setTag("tag", tag);
        assertTrue(LegacyUpgradeNbt.rewriteStack(stack, TURTLE, POCKET, TURTLE_IDS, POCKET_IDS));
        assertEquals(
            21,
            stack.getCompoundTag("tag")
                .getInteger("upgrade"));

        NBTTagCompound unknown = stack(0, "ComputerCraft:pocketComputer");
        NBTTagCompound unknownTag = new NBTTagCompound();
        unknownTag.setInteger("upgrade", 77);
        unknown.setTag("tag", unknownTag);
        assertFalse(LegacyUpgradeNbt.rewriteStack(unknown, TURTLE, POCKET, TURTLE_IDS, POCKET_IDS));
        assertEquals(
            77,
            unknown.getCompoundTag("tag")
                .getInteger("upgrade"));
    }

    @Test
    void containerListIsNotRenamedWhenContainerMappingIsInactive() {
        NBTTagCompound stack = stack(501, null);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("upgrade", 8);
        NBTTagList upgrades = new NBTTagList();
        upgrades.appendTag(new net.minecraft.nbt.NBTTagFloat(7f));
        tag.setTag("upgrades", upgrades);
        stack.setTag("tag", tag);
        assertFalse(
            LegacyUpgradeNbt.rewriteStack(stack, TURTLE, Collections.singletonMap(7, 21), TURTLE_IDS, POCKET_IDS));
        assertTrue(
            stack.getCompoundTag("tag")
                .hasKey("upgrades"));
        assertFalse(
            stack.getCompoundTag("tag")
                .hasKey(LegacyUpgradeNbt.POCKET_UPGRADES_KEY));
    }

    @Test
    void unknownItemAndMissingTagAreUntouched() {
        NBTTagCompound stack = stack(999, null);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("leftUpgrade", 102);
        stack.setTag("tag", tag);
        assertFalse(LegacyUpgradeNbt.rewriteStack(stack, TURTLE, POCKET, TURTLE_IDS, POCKET_IDS));
        assertEquals(
            102,
            stack.getCompoundTag("tag")
                .getInteger("leftUpgrade"));

        NBTTagCompound noTag = stack(500, null);
        assertFalse(LegacyUpgradeNbt.rewriteStack(noTag, TURTLE, POCKET, TURTLE_IDS, POCKET_IDS));
    }

    @Test
    void tileEntityAndStackGuardsHandleNullEmptyAndAdvariants() {
        assertFalse(LegacyUpgradeNbt.rewriteTileEntity(null, TURTLE));
        NBTTagCompound tile = new NBTTagCompound();
        tile.setString("id", "turtle");
        assertFalse(LegacyUpgradeNbt.rewriteTileEntity(tile, null));
        assertFalse(LegacyUpgradeNbt.rewriteTileEntity(tile, Collections.<Integer, Integer>emptyMap()));
        assertFalse(LegacyUpgradeNbt.rewriteTileEntity(new NBTTagCompound(), TURTLE));
        NBTTagCompound nonStringId = new NBTTagCompound();
        nonStringId.setInteger("id", 1);
        assertFalse(LegacyUpgradeNbt.rewriteTileEntity(nonStringId, TURTLE));

        NBTTagCompound advanced = new NBTTagCompound();
        advanced.setString("id", "turtleadv");
        advanced.setInteger("leftUpgrade", 108);
        assertTrue(LegacyUpgradeNbt.rewriteTileEntity(advanced, TURTLE));
        assertEquals(410, advanced.getInteger("leftUpgrade"));

        assertFalse(LegacyUpgradeNbt.rewriteStack(null, TURTLE, POCKET, TURTLE_IDS, POCKET_IDS));
        assertFalse(LegacyUpgradeNbt.rewriteStack(new NBTTagCompound(), TURTLE, POCKET, TURTLE_IDS, POCKET_IDS));
        NBTTagCompound noTag = stack(500, null);
        assertFalse(LegacyUpgradeNbt.rewriteStack(noTag, TURTLE, POCKET, TURTLE_IDS, POCKET_IDS));
        NBTTagCompound unknownString = stack(0, "SomeMod:other");
        NBTTagCompound unknownTag = new NBTTagCompound();
        unknownTag.setInteger("leftUpgrade", 102);
        unknownString.setTag("tag", unknownTag);
        assertFalse(LegacyUpgradeNbt.rewriteStack(unknownString, TURTLE, POCKET, TURTLE_IDS, POCKET_IDS));

        NBTTagCompound turtle = stack(500, null);
        NBTTagCompound turtleTag = new NBTTagCompound();
        turtleTag.setInteger("leftUpgrade", 102);
        turtle.setTag("tag", turtleTag);
        assertFalse(LegacyUpgradeNbt.rewriteStack(turtle, TURTLE, POCKET, null, null));
        assertFalse(
            LegacyUpgradeNbt
                .rewriteStack(turtle, Collections.<Integer, Integer>emptyMap(), POCKET, TURTLE_IDS, POCKET_IDS));
        assertTrue(LegacyUpgradeNbt.rewriteStack(turtle, TURTLE, POCKET, TURTLE_IDS, POCKET_IDS));
        assertEquals(
            402,
            turtle.getCompoundTag("tag")
                .getInteger("leftUpgrade"));

        NBTTagCompound pocket = stack(501, null);
        NBTTagCompound pocketTag = new NBTTagCompound();
        pocketTag.setInteger("upgrade", 7);
        pocket.setTag("tag", pocketTag);
        assertFalse(LegacyUpgradeNbt.rewriteStack(pocket, TURTLE, null, TURTLE_IDS, POCKET_IDS));
        assertFalse(
            LegacyUpgradeNbt
                .rewriteStack(pocket, TURTLE, Collections.<Integer, Integer>emptyMap(), TURTLE_IDS, POCKET_IDS));
    }

    @Test
    void pocketContainerMergesExistingTargetListAndPreservesUnknownIds() {
        NBTTagCompound stack = stack(501, null);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("upgrade", 8);
        NBTTagList oldList = new NBTTagList();
        oldList.appendTag(new net.minecraft.nbt.NBTTagFloat(7f));
        oldList.appendTag(new net.minecraft.nbt.NBTTagFloat(777f));
        oldList.appendTag(new net.minecraft.nbt.NBTTagFloat(7f));
        oldList.appendTag(new net.minecraft.nbt.NBTTagFloat(555f));
        tag.setTag("upgrades", oldList);
        NBTTagList existing = new NBTTagList();
        existing.appendTag(new net.minecraft.nbt.NBTTagFloat(21f));
        existing.appendTag(new net.minecraft.nbt.NBTTagFloat(555f));
        tag.setTag(LegacyUpgradeNbt.POCKET_UPGRADES_KEY, existing);
        stack.setTag("tag", tag);
        assertTrue(LegacyUpgradeNbt.rewriteStack(stack, TURTLE, POCKET, TURTLE_IDS, POCKET_IDS));
        NBTTagCompound out = stack.getCompoundTag("tag");
        assertFalse(out.hasKey("upgrades"));
        NBTTagList merged = out.getTagList(LegacyUpgradeNbt.POCKET_UPGRADES_KEY, Constants.NBT.TAG_FLOAT);
        assertEquals(3, merged.tagCount());
        assertEquals(21, (int) merged.func_150308_e(0));
        assertEquals(555, (int) merged.func_150308_e(1));
        assertEquals(777, (int) merged.func_150308_e(2));
    }

    @Test
    void numericIdSetsAreNullSafeAndPocketIdentityIsNotRewritten() {
        assertFalse(LegacyUpgradeNbt.isTurtleItemStack(stack(500, null), null));
        assertFalse(LegacyUpgradeNbt.isPocketItemStack(stack(501, null), null));
        assertTrue(LegacyUpgradeNbt.isTurtleItemStack(stack(0, "CC-TurtleExpanded"), null));
        assertTrue(LegacyUpgradeNbt.isPocketItemStack(stack(0, "pocketComputer"), null));

        NBTTagCompound identity = stack(501, null);
        NBTTagCompound identityTag = new NBTTagCompound();
        identityTag.setInteger("upgrade", 7);
        identity.setTag("tag", identityTag);
        assertFalse(
            LegacyUpgradeNbt.rewriteStack(identity, TURTLE, Collections.singletonMap(7, 7), TURTLE_IDS, POCKET_IDS));
        assertEquals(
            7,
            identity.getCompoundTag("tag")
                .getInteger("upgrade"));
    }

    private static NBTTagCompound stack(int numericId, String stringId) {
        NBTTagCompound stack = new NBTTagCompound();
        if (stringId != null) {
            stack.setString("id", stringId);
        } else {
            stack.setShort("id", (short) numericId);
        }
        stack.setByte("Count", (byte) 1);
        stack.setShort("Damage", (short) 0);
        return stack;
    }
}
