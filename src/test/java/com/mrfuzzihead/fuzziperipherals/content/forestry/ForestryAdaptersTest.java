package com.mrfuzzihead.fuzziperipherals.content.forestry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;

import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

import com.mojang.authlib.GameProfile;

import forestry.api.apiculture.EnumBeeType;
import forestry.api.apiculture.IBeeHousing;
import forestry.api.apiculture.IBeeHousingInventory;
import forestry.api.apiculture.IBeekeepingLogic;
import forestry.api.core.EnumTemperature;
import forestry.api.core.IErrorLogic;
import forestry.api.farming.FarmDirection;
import forestry.api.farming.IFarmLogic;
import forestry.core.tiles.TemperatureState;
import forestry.core.tiles.TileAnalyzer;
import forestry.core.tiles.TileEngine;
import forestry.core.tiles.TilePowered;
import forestry.energy.EnergyManager;
import forestry.factory.tiles.TileWorktable;
import forestry.farming.multiblock.IFarmControllerInternal;
import forestry.farming.multiblock.MultiblockLogicFarm;
import forestry.farming.tiles.TileFarmControl;

class ForestryAdaptersTest {

    @Test
    void beeHousingExposesClimateOwnerAndProgress() {
        IBeeHousing housing = mock(IBeeHousing.class);
        IBeekeepingLogic logic = mock(IBeekeepingLogic.class);
        IBeeHousingInventory inventory = mock(IBeeHousingInventory.class);
        IErrorLogic errors = mock(IErrorLogic.class);
        when(housing.getBeekeepingLogic()).thenReturn(logic);
        when(housing.getBeeInventory()).thenReturn(inventory);
        when(housing.getOwner()).thenReturn(new GameProfile(null, "Beekeeper"));
        when(housing.getTemperature()).thenReturn(EnumTemperature.NORMAL);
        when(housing.getHumidity()).thenReturn(forestry.api.core.EnumHumidity.NORMAL);
        when(housing.getBlockLightValue()).thenReturn(12);
        when(housing.canBlockSeeTheSky()).thenReturn(true);
        when(housing.getErrorLogic()).thenReturn(errors);
        when(logic.canWork()).thenReturn(true);
        when(logic.getBeeProgressPercent()).thenReturn(42);
        when(errors.hasErrors()).thenReturn(false);
        when(inventory.getQueen()).thenReturn(null);
        when(inventory.getDrone()).thenReturn(null);

        ForestryBeeHousingAdapter adapter = new ForestryBeeHousingAdapter();
        assertTrue(adapter.canBreed(housing));
        assertEquals(42, adapter.breedingProgress(housing));
        assertEquals("Beekeeper", adapter.getOwnerName(housing));
        assertEquals("NORMAL", adapter.getTemperature(housing));
        assertEquals("NORMAL", adapter.getHumidity(housing));
        assertEquals(12, adapter.getBlockLightValue(housing));
        assertTrue(adapter.canSeeSky(housing));
        assertFalse(adapter.hasErrors(housing));
        assertNull(adapter.getQueen(housing));
        assertNull(adapter.getDrone(housing));
    }

    @Test
    void poweredMachinesExposeProgressEnergyAndCycles() {
        TilePowered machine = mock(TilePowered.class);
        EnergyManager energy = mock(EnergyManager.class);
        when(machine.getProgressScaled(100)).thenReturn(35);
        when(machine.getWorkCounter()).thenReturn(7);
        when(machine.getTicksPerWorkCycle()).thenReturn(20);
        when(machine.getEnergyPerWorkCycle()).thenReturn(100);
        when(machine.getEnergyManager()).thenReturn(energy);
        when(energy.getTotalEnergyStored()).thenReturn(250);
        when(energy.getMaxEnergyStored()).thenReturn(1000);

        ForestryPoweredMachineAdapter adapter = new ForestryPoweredMachineAdapter();
        assertEquals(35, adapter.getProgress(machine));
        assertEquals(7, adapter.getWorkCounter(machine));
        assertEquals(20, adapter.getWorkCycleTicks(machine));
        assertEquals(100, adapter.getEnergyPerWorkCycle(machine));
        assertEquals(250, adapter.getStoredEnergy(machine));
        assertEquals(1000, adapter.getMaxStoredEnergy(machine));
        assertTrue(adapter.isWorking(machine));
    }

    @Test
    void analyzerExposesDisplayedSpecimen() {
        TileAnalyzer analyzer = mock(TileAnalyzer.class);
        ItemStack stack = new ItemStack(new net.minecraft.item.Item());
        when(analyzer.getIndividualOnDisplay()).thenReturn(stack);
        ForestryAnalyzerAdapter adapter = new ForestryAnalyzerAdapter();
        assertEquals(stack, adapter.getDisplayedStack(analyzer));
        assertNull(adapter.getDisplayedIndividual(analyzer));
    }

    @Test
    void engineStateIsForwarded() {
        TileEngine engine = mock(TileEngine.class);
        EnergyManager energy = mock(EnergyManager.class);
        when(engine.isActive()).thenReturn(true);
        when(engine.getCurrentOutput()).thenReturn(40);
        when(engine.getHeat()).thenReturn(120);
        when(engine.getTemperatureState()).thenReturn(TemperatureState.WARMED_UP);
        engine.progress = 0.5F;
        when(engine.getBurnTimeRemainingScaled(100)).thenReturn(60);
        when(engine.getEnergyManager()).thenReturn(energy);
        when(energy.getTotalEnergyStored()).thenReturn(400);
        when(energy.getMaxEnergyStored()).thenReturn(2000);

        ForestryEngineAdapter adapter = new ForestryEngineAdapter();
        assertTrue(adapter.isActive(engine));
        assertEquals(40, adapter.getCurrentOutput(engine));
        assertEquals(120, adapter.getHeat(engine));
        assertEquals("WARMED_UP", adapter.getTemperatureState(engine));
        assertEquals(0.5F, adapter.getProgress(engine));
        assertEquals(60, adapter.getBurnTimeRemaining(engine));
        assertEquals(400, adapter.getStoredEnergy(engine));
        assertEquals(2000, adapter.getMaxStoredEnergy(engine));
    }

    @Test
    void raintankWorktableAndFarmExposeReadState() {
        TileWorktable table = mock(TileWorktable.class);
        ItemStack result = new ItemStack(new net.minecraft.item.Item());
        when(table.hasRecipeConflict()).thenReturn(true);
        when(table.getResult()).thenReturn(result);
        when(table.getIngredientsStorage()).thenReturn(forestry.core.tiles.IngredientsStorage.INTERNAL_INVENTORY);
        ForestryWorktableAdapter tableAdapter = new ForestryWorktableAdapter();
        assertTrue(tableAdapter.hasRecipeConflict(table));
        assertEquals(result, tableAdapter.getResult(table));
        assertEquals("INTERNAL_INVENTORY", tableAdapter.getIngredientsStorage(table));

        TileFarmControl farm = mock(TileFarmControl.class);
        MultiblockLogicFarm logic = mock(MultiblockLogicFarm.class);
        IFarmControllerInternal controller = mock(IFarmControllerInternal.class);
        IFarmLogic farmLogic = mock(IFarmLogic.class);
        when(farm.getMultiblockLogic()).thenReturn(logic);
        when(logic.getController()).thenReturn(controller);
        when(controller.getCoords()).thenReturn(new int[] { 1, 2, 3 });
        when(controller.getArea()).thenReturn(new int[] { 9, 5 });
        when(controller.getOffset()).thenReturn(new int[] { 0, 1 });
        when(controller.getStoredFertilizerScaled(100)).thenReturn(80);
        when(controller.getFarmLogic(FarmDirection.NORTH)).thenReturn(farmLogic);
        when(farmLogic.getName()).thenReturn("Managed");
        ForestryFarmAdapter farmAdapter = new ForestryFarmAdapter();
        assertEquals(3, farmAdapter.getCoords(farm).length);
        assertEquals(2, farmAdapter.getArea(farm).length);
        assertEquals(2, farmAdapter.getOffset(farm).length);
        assertEquals(80, farmAdapter.getStoredFertilizer(farm));
        assertEquals("Managed", farmAdapter.getFarmLogicName(farm, FarmDirection.NORTH));
        assertEquals(
            1,
            farmAdapter.getFarmLogicNames(farm)
                .size());
    }

    @Test
    void entityMetadataAddsBeeAndButterflyTables() {
        forestry.apiculture.entities.EntityBee bee = mock(forestry.apiculture.entities.EntityBee.class);
        when(bee.getType()).thenReturn(EnumBeeType.DRONE);
        when(bee.getBee()).thenReturn(null);
        Map<Object, Object> details = new java.util.LinkedHashMap<>();
        new ForestryEntityMetadata().addDetails(bee, details);
        assertTrue(details.get("bee") instanceof Map);

        forestry.lepidopterology.entities.EntityButterfly butterfly = mock(
            forestry.lepidopterology.entities.EntityButterfly.class);
        when(butterfly.getButterfly()).thenReturn(null);
        when(butterfly.getExhaustion()).thenReturn(3);
        details.clear();
        new ForestryEntityMetadata().addDetails(butterfly, details);
        assertTrue(details.get("butterfly") instanceof Map);
    }
}
