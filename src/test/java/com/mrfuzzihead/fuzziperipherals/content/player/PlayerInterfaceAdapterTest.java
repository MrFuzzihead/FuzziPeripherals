package com.mrfuzzihead.fuzziperipherals.content.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraftforge.common.util.ForgeDirection;

import org.junit.jupiter.api.Test;

import dan200.computercraft.api.lua.LuaException;

class PlayerInterfaceAdapterTest {

    private final PlayerInterfaceAdapter adapter = new PlayerInterfaceAdapter();

    @Test
    void exposesTheExpectedPeripheralIdentity() {
        assertEquals(PlayerInterfaceTile.class, adapter.getTargetClass());
        assertEquals("fuzziperipherals_player_interface", adapter.getSourceId());
        assertTrue(
            adapter.getAdditionalTypes()
                .contains("pim"));
        assertTrue(
            adapter.getAdditionalTypes()
                .contains("player_inventory"));
    }

    @Test
    void sideConfigurationRoundTrips() throws Exception {
        PlayerInterfaceTile tile = new PlayerInterfaceTile();
        assertNull(adapter.getInputSide(tile));
        adapter.setInputSide(tile, ForgeDirection.NORTH);
        adapter.setOutputSide(tile, ForgeDirection.SOUTH);
        assertEquals("north", adapter.getInputSide(tile));
        assertEquals("south", adapter.getOutputSide(tile));
    }

    @Test
    void localAccessRequiresAStandingPlayer() {
        PlayerInterfaceTile tile = new PlayerInterfaceTile();
        assertThrows(LuaException.class, () -> adapter.getPlayerInv(tile, null));
        assertNull(adapter.getStandingPlayer(tile));
        assertTrue(
            adapter.getPlayerNames(tile)
                .isEmpty());
    }

    @Test
    void missingPermissionCardIsRejected() {
        PlayerInterfaceTile tile = new PlayerInterfaceTile();
        assertThrows(LuaException.class, () -> adapter.getPlayerInv(tile, "NoSuchPlayer"));
    }

    @Test
    void standingPlayerTableIsNilWhenEmpty() {
        assertNull(adapter.getStandingPlayer(new PlayerInterfaceTile()));
    }

    @Test
    void additionalTypesAreNotAccidentallyEmpty() {
        assertFalse(
            adapter.getAdditionalTypes()
                .isEmpty());
    }
}
