package com.mrfuzzihead.fuzziperipherals.content.selector;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.util.AxisAlignedBB;

/**
 * Shared slot geometry for world interaction, TESR rendering and the GUI.
 *
 * <p>
 * Slot indices are row-major zero-based indices: zero is the top-left position of the 3x3 grid, eight the
 * bottom-right. Depending on occupancy only the first 1, 2x2 (slots 0, 1, 3, 4) or 3x3 positions are displayed.
 * </p>
 */
public final class SelectorLayout {

    public static final int GRID_EMPTY = 0;
    public static final int GRID_ONE = 1;
    public static final int GRID_TWO = 2;
    public static final int GRID_THREE = 3;

    private static final double SIZE_ONE = 0.2D;
    private static final double SIZE_TWO = 0.12D;
    private static final double DELTA_TWO = 0.17D;
    private static final double SIZE_THREE = 0.085D;
    private static final double DELTA_THREE = 0.25D;

    private static final List<SlotInfo> SLOTS_ONE = Collections
        .unmodifiableList(Arrays.asList(new SlotInfo(0, 0.5D, 0.5D, SIZE_ONE)));

    private static final List<SlotInfo> SLOTS_TWO = Collections.unmodifiableList(
        Arrays.asList(
            new SlotInfo(0, 0.5D - DELTA_TWO, 0.5D - DELTA_TWO, SIZE_TWO),
            new SlotInfo(1, 0.5D + DELTA_TWO, 0.5D - DELTA_TWO, SIZE_TWO),
            new SlotInfo(3, 0.5D - DELTA_TWO, 0.5D + DELTA_TWO, SIZE_TWO),
            new SlotInfo(4, 0.5D + DELTA_TWO, 0.5D + DELTA_TWO, SIZE_TWO)));

    private static final List<SlotInfo> SLOTS_THREE = Collections.unmodifiableList(
        Arrays.asList(
            new SlotInfo(0, 0.5D - DELTA_THREE, 0.5D - DELTA_THREE, SIZE_THREE),
            new SlotInfo(1, 0.5D, 0.5D - DELTA_THREE, SIZE_THREE),
            new SlotInfo(2, 0.5D + DELTA_THREE, 0.5D - DELTA_THREE, SIZE_THREE),
            new SlotInfo(3, 0.5D - DELTA_THREE, 0.5D, SIZE_THREE),
            new SlotInfo(4, 0.5D, 0.5D, SIZE_THREE),
            new SlotInfo(5, 0.5D + DELTA_THREE, 0.5D, SIZE_THREE),
            new SlotInfo(6, 0.5D - DELTA_THREE, 0.5D + DELTA_THREE, SIZE_THREE),
            new SlotInfo(7, 0.5D, 0.5D + DELTA_THREE, SIZE_THREE),
            new SlotInfo(8, 0.5D + DELTA_THREE, 0.5D + DELTA_THREE, SIZE_THREE)));

    private SelectorLayout() {}

    /**
     * Grid size from the occupancy of all nine slots. Any item in the right column or bottom row needs 3x3; any item
     * outside the top-left slot (slots 1, 3 or 4) needs at least 2x2.
     */
    public static int gridSize(boolean[] occupied) {
        if (occupied.length < 9) {
            throw new IllegalArgumentException("Expected occupancy for 9 slots");
        }
        if (occupied[2] || occupied[5] || occupied[6] || occupied[7] || occupied[8]) {
            return GRID_THREE;
        }
        if (occupied[1] || occupied[3] || occupied[4]) {
            return GRID_TWO;
        }
        return occupied[0] ? GRID_ONE : GRID_EMPTY;
    }

    /** Visible layout slots in row-major order for the supplied grid size. */
    public static List<SlotInfo> slots(int gridSize) {
        switch (gridSize) {
            case GRID_ONE:
                return SLOTS_ONE;
            case GRID_TWO:
                return SLOTS_TWO;
            case GRID_THREE:
                return SLOTS_THREE;
            default:
                return Collections.emptyList();
        }
    }

    /**
     * Find the visible slot whose local 3D hit box contains the supplied local point (corner-based 0..1 coordinates,
     * with local +Y at the front face). Returns {@code null} when no visible slot matches.
     */
    public static SlotInfo findSlotAt(int gridSize, double localX, double localY, double localZ) {
        for (SlotInfo slot : slots(gridSize)) {
            if (localX > slot.box.minX && localX < slot.box.maxX
                && localY > slot.box.minY
                && localY < slot.box.maxY
                && localZ > slot.box.minZ
                && localZ < slot.box.maxZ) {
                return slot;
            }
        }
        return null;
    }

    /** Whether a slot is part of the currently displayed grid. */
    public static boolean isDisplayed(int gridSize, int slot) {
        for (SlotInfo info : slots(gridSize)) {
            if (info.slot == slot) {
                return true;
            }
        }
        return false;
    }

    public static final class SlotInfo {

        /** Zero-based selector slot (0..8). */
        public final int slot;

        /** Local X center of the slot on the front face (0..1). */
        public final double x;

        /** Local Z center of the slot on the front face (0..1). */
        public final double z;

        /** Half-size of the square slot box and the base for the render size. */
        public final double size;

        /** 3D hit/selection box in local block coordinates. */
        public final AxisAlignedBB box;

        private SlotInfo(int slot, double x, double z, double size) {
            this.slot = slot;
            this.x = x;
            this.z = z;
            this.size = size;
            this.box = AxisAlignedBB.getBoundingBox(x - size, 1.0D - size, z - size, x + size, 1.0D + size, z + size);
        }

        /** Scale used by the TESR when rendering this grid's display items. */
        public double renderScale() {
            return size * 5.0D;
        }
    }
}
