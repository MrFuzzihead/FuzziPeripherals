package com.mrfuzzihead.fuzziperipherals.content.sensor;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.world.World;

/**
 * Maps vanilla map colours to the 16 ComputerCraft colour bitmasks. The sensor returns a bitmask so Lua can use it
 * with {@code colors.combine} / {@code colors.test} without a second lookup table.
 */
final class SensorColors {

    private static final int[] PALETTE = new int[] { 0xF0F0F0, 0xF2B233, 0xE57FD8, 0x99B2F2, 0xDEDE6C, 0x7FCC19,
        0xF2B2CC, 0x4C4C4C, 0x999999, 0x4C99B2, 0xB266E5, 0x3366CC, 0x7F664C, 0x57A64E, 0xCC4C4C, 0x191919 };

    private static final Map<Integer, Integer> CACHE = new HashMap<>();

    private SensorColors() {}

    static int bitmask(Block block, World world, int x, int y, int z) {
        if (block == null) {
            return 1 << 15;
        }
        MapColor mapColor = block.getMapColor(world.getBlockMetadata(x, y, z));
        int rgb = mapColor == null ? 0x191919 : mapColor.colorValue;
        synchronized (CACHE) {
            Integer cached = CACHE.get(rgb);
            if (cached != null) {
                return cached;
            }
            int nearest = nearest(rgb);
            int result = 1 << nearest;
            CACHE.put(rgb, result);
            return result;
        }
    }

    private static int nearest(int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        int best = 0;
        long bestDistance = Long.MAX_VALUE;
        for (int i = 0; i < PALETTE.length; i++) {
            int colour = PALETTE[i];
            int dr = r - ((colour >> 16) & 0xFF);
            int dg = g - ((colour >> 8) & 0xFF);
            int db = b - (colour & 0xFF);
            long distance = (long) dr * dr + (long) dg * dg + (long) db * db;
            if (distance < bestDistance) {
                bestDistance = distance;
                best = i;
            }
        }
        return best;
    }
}
