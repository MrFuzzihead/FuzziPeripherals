package com.mrfuzzihead.fuzziperipherals.content.tmechworks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import tmechworks.lib.blocks.IDrawbridgeLogicBase;

class TinkersDrawbridgeAdapterTest {

    @Test
    void readsDrawbridgeState() {
        IDrawbridgeLogicBase drawbridge = mock(IDrawbridgeLogicBase.class);
        when(drawbridge.hasExtended()).thenReturn(true);
        when(drawbridge.getPlacementDirection()).thenReturn((byte) 4);
        TinkersDrawbridgeAdapter adapter = new TinkersDrawbridgeAdapter();
        assertTrue(adapter.hasExtended(drawbridge));
        assertEquals(4, adapter.getPlacementDirection(drawbridge));
    }
}
