package com.mrfuzzihead.fuzziperipherals.content.cofh;

import net.minecraftforge.common.util.ForgeDirection;

/** Shared optional-side conversion for CoFH adapters. */
final class CoFHSideUtils {

    private CoFHSideUtils() {}

    static ForgeDirection direction(Integer side) {
        if (side == null || side < 0 || side >= ForgeDirection.VALID_DIRECTIONS.length) {
            return ForgeDirection.UNKNOWN;
        }
        return ForgeDirection.VALID_DIRECTIONS[side];
    }
}
