package com.mrfuzzihead.fuzziperipherals.content.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

import ic2.api.recipe.RecipeOutput;
import ic2.core.block.machine.tileentity.TileEntityStandardMachine;

class IC2MachineAdapterTest {

    private final IC2MachineAdapter adapter = new IC2MachineAdapter();

    @Test
    void progressEnergyAndTierAreExposed() {
        TileEntityStandardMachine machine = mock(TileEntityStandardMachine.class);
        machine.energy = 400.0D;
        machine.maxEnergy = 1000;
        machine.energyConsume = 10;
        machine.operationLength = 80;
        machine.operationsPerTick = 2;
        when(machine.getProgress()).thenReturn(0.25F);
        when(machine.getSinkTier()).thenReturn(2);

        assertTrue(adapter.isRunning(machine));
        assertEquals(25.0D, adapter.getProgress(machine));
        assertEquals(400.0D, adapter.getEnergy(machine));
        assertEquals(1000, adapter.getEnergyCapacity(machine));
        assertEquals(10, adapter.getEnergyUse(machine));
        assertEquals(80, adapter.getOperationLength(machine));
        assertEquals(2, adapter.getOperationsPerTick(machine));
        assertEquals(2, adapter.getTier(machine));
    }

    @Test
    void recipePresenceUsesTheStandardMachineRecipeOutput() {
        TileEntityStandardMachine machine = mock(TileEntityStandardMachine.class);
        when(machine.getOutput()).thenReturn(new RecipeOutput(null, new ItemStack(Blocks.stone)));

        assertTrue(adapter.hasRecipe(machine));
    }

    @Test
    void emptyRecipeIsReportedAsAbsent() {
        TileEntityStandardMachine machine = mock(TileEntityStandardMachine.class);

        assertFalse(adapter.hasRecipe(machine));
        assertFalse(adapter.isRunning(machine));
    }
}
