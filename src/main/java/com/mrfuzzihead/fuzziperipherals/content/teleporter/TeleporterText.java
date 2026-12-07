package com.mrfuzzihead.fuzziperipherals.content.teleporter;

import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;

/** Human-readable location strings for linker chat and item tooltips. */
final class TeleporterText {

    private TeleporterText() {}

    static String location(World world, int x, int y, int z) {
        return dimension(world) + " (" + x + ", " + y + ", " + z + ")";
    }

    static String location(int dimension, String name, int x, int y, int z) {
        return dimensionName(dimension, name) + " (" + x + ", " + y + ", " + z + ")";
    }

    static String dimension(World world) {
        if (world == null || world.provider == null) {
            return "Unknown dimension";
        }
        return dimensionName(world.provider.dimensionId, world.provider.getDimensionName());
    }

    static String dimensionName(int dimension, String name) {
        String label = name == null || name.trim()
            .isEmpty() ? "Dimension " + dimension : name.trim();
        return label + " [" + dimension + "]";
    }

    static String gray(String text) {
        return EnumChatFormatting.GRAY + text;
    }

    static String aqua(String text) {
        return EnumChatFormatting.AQUA + text;
    }

    static String red(String text) {
        return EnumChatFormatting.RED + text;
    }
}
