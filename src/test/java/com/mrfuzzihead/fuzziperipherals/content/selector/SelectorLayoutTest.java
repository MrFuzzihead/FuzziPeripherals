package com.mrfuzzihead.fuzziperipherals.content.selector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class SelectorLayoutTest {

    @Test
    void gridSizeThresholdsMatchOriginalSlotRegions() {
        assertEquals(0, SelectorLayout.gridSize(occupied()));
        assertEquals(1, SelectorLayout.gridSize(occupied(0)));
        assertEquals(1, SelectorLayout.gridSize(occupied(0, 0)));
        assertEquals(2, SelectorLayout.gridSize(occupied(1)));
        assertEquals(2, SelectorLayout.gridSize(occupied(3)));
        assertEquals(2, SelectorLayout.gridSize(occupied(4)));
        assertEquals(2, SelectorLayout.gridSize(occupied(0, 1, 3, 4)));
        for (int slot : new int[] { 2, 5, 6, 7, 8 }) {
            assertEquals(3, SelectorLayout.gridSize(occupied(slot)), "slot " + slot + " requires 3x3");
            assertEquals(3, SelectorLayout.gridSize(occupied(0, slot)), "slot 0 + " + slot + " requires 3x3");
        }
        assertThrows(IllegalArgumentException.class, () -> SelectorLayout.gridSize(new boolean[8]));
    }

    @Test
    void oneByOneLayoutIsCenteredAndLarge() {
        List<SelectorLayout.SlotInfo> slots = SelectorLayout.slots(1);
        assertEquals(1, slots.size());
        SelectorLayout.SlotInfo slot = slots.get(0);
        assertEquals(0, slot.slot);
        assertEquals(0.5D, slot.x, 0.0D);
        assertEquals(0.5D, slot.z, 0.0D);
        assertEquals(0.2D, slot.size, 0.0D);
        assertEquals(1.0D, slot.renderScale(), 0.0D);
        assertEquals(0.3D, slot.box.minX, 0.0D);
        assertEquals(0.7D, slot.box.maxX, 0.0D);
        assertEquals(0.8D, slot.box.minY, 0.0D);
        assertEquals(1.2D, slot.box.maxY, 0.0D);
        assertEquals(0.3D, slot.box.minZ, 0.0D);
        assertEquals(0.7D, slot.box.maxZ, 0.0D);
    }

    @Test
    void twoByTwoLayoutUsesRowMajorSlotsAtThirds() {
        List<SelectorLayout.SlotInfo> slots = SelectorLayout.slots(2);
        assertEquals(4, slots.size());
        assertSlot(slots.get(0), 0, 0.33D, 0.33D, 0.12D);
        assertSlot(slots.get(1), 1, 0.67D, 0.33D, 0.12D);
        assertSlot(slots.get(2), 3, 0.33D, 0.67D, 0.12D);
        assertSlot(slots.get(3), 4, 0.67D, 0.67D, 0.12D);
        assertEquals(
            0.6D,
            slots.get(0)
                .renderScale(),
            0.0D);
        assertTrue(SelectorLayout.isDisplayed(2, 0));
        assertTrue(SelectorLayout.isDisplayed(2, 1));
        assertTrue(SelectorLayout.isDisplayed(2, 3));
        assertTrue(SelectorLayout.isDisplayed(2, 4));
        assertFalse(SelectorLayout.isDisplayed(2, 2));
        assertFalse(SelectorLayout.isDisplayed(2, 5));
        assertFalse(SelectorLayout.isDisplayed(2, 6));
    }

    @Test
    void threeByThreeLayoutUsesRowMajorSlotsAtQuarters() {
        List<SelectorLayout.SlotInfo> slots = SelectorLayout.slots(3);
        assertEquals(9, slots.size());
        double[] centers = { 0.25D, 0.5D, 0.75D };
        for (int i = 0; i < 9; i++) {
            assertSlot(slots.get(i), i, centers[i % 3], centers[i / 3], 0.085D);
            assertEquals(
                0.425D,
                slots.get(i)
                    .renderScale(),
                1e-12D);
            assertTrue(SelectorLayout.isDisplayed(3, i));
        }
    }

    @Test
    void emptyGridHasNoSlotsOrHits() {
        assertTrue(
            SelectorLayout.slots(0)
                .isEmpty());
        assertTrue(
            SelectorLayout.slots(-1)
                .isEmpty());
        assertTrue(
            SelectorLayout.slots(4)
                .isEmpty());
        assertNull(SelectorLayout.findSlotAt(0, 0.5D, 1.0D, 0.5D));
        assertFalse(SelectorLayout.isDisplayed(0, 0));
    }

    @Test
    void findSlotUsesActualBoxesIncludingYDepth() {
        SelectorLayout.SlotInfo center = SelectorLayout.findSlotAt(3, 0.5D, 1.0D, 0.5D);
        assertNotNull(center);
        assertEquals(4, center.slot);

        assertEquals(0, SelectorLayout.findSlotAt(2, 0.33D, 1.0D, 0.33D).slot);
        assertEquals(4, SelectorLayout.findSlotAt(2, 0.67D, 1.0D, 0.67D).slot);
        assertNull(SelectorLayout.findSlotAt(2, 0.5D, 1.0D, 0.5D), "center of 2x2 layout is a gap");
        assertNull(SelectorLayout.findSlotAt(3, 0.125D, 1.0D, 0.25D), "outside the edge slot box");
        assertNull(SelectorLayout.findSlotAt(3, 0.25D, 0.7D, 0.25D), "behind the slot box");
        assertNull(SelectorLayout.findSlotAt(3, 0.25D, 1.3D, 0.25D), "in front of the slot box");
        assertNull(SelectorLayout.findSlotAt(3, 0.335D, 1.0D, 0.25D), "boundary is exclusive like AABB.isVecInside");
        assertNull(SelectorLayout.findSlotAt(3, 0.25D, 1.0D, 0.125D), "inside x/y but outside z");
        assertNull(SelectorLayout.findSlotAt(3, 0.25D, 1.0D, 0.335D), "z boundary is exclusive");
        assertEquals(5, SelectorLayout.findSlotAt(3, 0.75D, 1.0D, 0.5D).slot);
    }

    private static void assertSlot(SelectorLayout.SlotInfo slot, int index, double x, double z, double size) {
        assertEquals(index, slot.slot);
        assertEquals(x, slot.x, 1e-12D);
        assertEquals(z, slot.z, 1e-12D);
        assertEquals(size, slot.size, 0.0D);
        assertEquals(1.0D - size, slot.box.minY, 0.0D);
        assertEquals(1.0D + size, slot.box.maxY, 0.0D);
    }

    private static boolean[] occupied(int... slots) {
        boolean[] occupied = new boolean[9];
        for (int slot : slots) {
            occupied[slot] = true;
        }
        return occupied;
    }
}
