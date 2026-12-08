package com.mrfuzzihead.fuzziperipherals.content.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import ic2.api.crops.CropCard;
import ic2.api.crops.ICropTile;

class IC2CropAdapterTest {

    private final IC2CropAdapter adapter = new IC2CropAdapter();

    @Test
    void cropStatsAndCardMetadataAreExposed() {
        ICropTile crop = mock(ICropTile.class);
        CropCard card = mock(CropCard.class);
        when(crop.getID()).thenReturn((short) 7);
        when(crop.getCrop()).thenReturn(card);
        when(crop.getSize()).thenReturn((byte) 3);
        when(crop.getGrowth()).thenReturn((byte) 4);
        when(crop.getGain()).thenReturn((byte) 5);
        when(crop.getResistance()).thenReturn((byte) 6);
        when(crop.getScanLevel()).thenReturn((byte) 2);
        when(crop.getNutrientStorage()).thenReturn(10);
        when(crop.getHydrationStorage()).thenReturn(11);
        when(crop.getWeedExStorage()).thenReturn(12);
        when(crop.getHumidity()).thenReturn((byte) 7);
        when(crop.getNutrients()).thenReturn((byte) 8);
        when(crop.getAirQuality()).thenReturn((byte) 9);
        when(crop.getLightLevel()).thenReturn(10);
        when(card.name()).thenReturn("wheat");
        when(card.tier()).thenReturn(1);
        when(card.maxSize()).thenReturn(4);
        when(card.isWeed(crop)).thenReturn(false);
        when(card.canGrow(crop)).thenReturn(true);
        when(card.canBeHarvested(crop)).thenReturn(true);

        assertEquals("wheat", adapter.getID(crop));
        assertEquals(7, adapter.getNumericID(crop));
        assertEquals(3, adapter.getSize(crop));
        assertEquals(4, adapter.getGrowth(crop));
        assertEquals(5, adapter.getGain(crop));
        assertEquals(6, adapter.getResistance(crop));
        assertEquals(2, adapter.getScanLevel(crop));
        assertEquals(10, adapter.getNutrientStorage(crop));
        assertEquals(11, adapter.getHydrationStorage(crop));
        assertEquals(12, adapter.getWeedExStorage(crop));
        assertEquals("wheat", adapter.getName(crop));
        assertEquals(1, adapter.getTier(crop));
        assertEquals(4, adapter.getMaxSize(crop));
        assertFalse(adapter.isWeed(crop));
        assertTrue(adapter.canGrow(crop));
        assertTrue(adapter.canBeHarvested(crop));
    }

    @Test
    void cropActionsAreExposed() {
        ICropTile crop = mock(ICropTile.class);
        when(crop.harvest(true)).thenReturn(true);
        when(crop.pick(true)).thenReturn(true);

        assertTrue(adapter.harvest(crop));
        assertTrue(adapter.pick(crop));
        assertTrue(adapter.reset(crop));
        verify(crop).reset();
    }

    @Test
    void emptyCropIsSafe() {
        ICropTile crop = mock(ICropTile.class);

        assertEquals("", adapter.getName(crop));
        assertEquals(0, adapter.getTier(crop));
        assertEquals(0, adapter.getMaxSize(crop));
        assertFalse(adapter.isWeed(crop));
        assertFalse(adapter.canGrow(crop));
        assertFalse(adapter.canBeHarvested(crop));
    }
}
