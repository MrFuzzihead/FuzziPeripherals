package com.mrfuzzihead.fuzziperipherals.core.peripheral;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.tileentity.TileEntity;

import org.junit.jupiter.api.Test;

class ClaimedTargetsTest {

    @Test
    void tracksAndRemovesTiles() {
        ClaimedTargets targets = new ClaimedTargets();
        TileEntity tile = new TileEntity() {};
        assertFalse(targets.contains(tile));
        targets.add(tile);
        assertTrue(targets.contains(tile));
        targets.remove(tile);
        assertFalse(targets.contains(tile));
        targets.add(tile);
        targets.clear();
        assertFalse(targets.contains(tile));
    }
}
