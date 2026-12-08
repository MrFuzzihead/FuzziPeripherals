package com.mrfuzzihead.fuzziperipherals.content.ic2;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import ic2.api.recipe.RecipeOutput;
import ic2.core.block.machine.tileentity.TileEntityElectricMachine;
import ic2.core.block.machine.tileentity.TileEntityInduction;
import ic2.core.block.machine.tileentity.TileEntityMatter;
import ic2.core.block.machine.tileentity.TileEntityStandardMachine;

/** Progress and energy view for IC2 electric machines. */
@Asynchronous
@PeripheralTypeId("machine")
@FeatureGroup("fuzziperipherals-ic2")
public final class IC2MachineAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileEntityElectricMachine.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_ic2_machine";
    }

    @ScriptCallable(
        name = "isRunning",
        description = "Whether the machine is currently processing a recipe.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isRunning(TileEntityElectricMachine machine) {
        if (machine instanceof TileEntityStandardMachine) {
            return ((TileEntityStandardMachine) machine).getProgress() > 0.0F;
        }
        if (machine instanceof TileEntityInduction) {
            return ((TileEntityInduction) machine).progress > 0;
        }
        if (machine instanceof TileEntityMatter) {
            return machine.energy > 0.0D;
        }
        return false;
    }

    @ScriptCallable(
        name = "getProgress",
        description = "Current machine progress as a percentage from 0 to 100.",
        returnTypes = { ReturnType.NUMBER })
    public double getProgress(TileEntityElectricMachine machine) {
        if (machine instanceof TileEntityStandardMachine) {
            return Math.max(0.0D, Math.min(100.0D, ((TileEntityStandardMachine) machine).getProgress() * 100.0D));
        }
        if (machine instanceof TileEntityInduction) {
            return Math.max(0.0D, Math.min(100.0D, ((TileEntityInduction) machine).gaugeProgressScaled(100)));
        }
        if (machine instanceof TileEntityMatter && machine.maxEnergy > 0) {
            return Math.max(0.0D, Math.min(100.0D, machine.energy * 100.0D / machine.maxEnergy));
        }
        return 0.0D;
    }

    @ScriptCallable(name = "getEnergy", description = "Stored EU in the machine.", returnTypes = { ReturnType.NUMBER })
    public double getEnergy(TileEntityElectricMachine machine) {
        return Math.max(0.0D, machine.energy);
    }

    @ScriptCallable(
        name = "getEnergyCapacity",
        description = "Maximum EU the machine can store.",
        returnTypes = { ReturnType.NUMBER })
    public int getEnergyCapacity(TileEntityElectricMachine machine) {
        return Math.max(0, machine.maxEnergy);
    }

    @ScriptCallable(
        name = "getEnergyUse",
        description = "EU consumed per operation where the machine exposes it.",
        returnTypes = { ReturnType.NUMBER })
    public int getEnergyUse(TileEntityElectricMachine machine) {
        return machine instanceof TileEntityStandardMachine ? ((TileEntityStandardMachine) machine).energyConsume : 0;
    }

    @ScriptCallable(
        name = "getOperationLength",
        description = "Ticks required for one operation where the machine exposes it.",
        returnTypes = { ReturnType.NUMBER })
    public int getOperationLength(TileEntityElectricMachine machine) {
        return machine instanceof TileEntityStandardMachine ? ((TileEntityStandardMachine) machine).operationLength : 0;
    }

    @ScriptCallable(
        name = "getOperationsPerTick",
        description = "Operations completed per tick where the machine exposes it.",
        returnTypes = { ReturnType.NUMBER })
    public int getOperationsPerTick(TileEntityElectricMachine machine) {
        return machine instanceof TileEntityStandardMachine ? ((TileEntityStandardMachine) machine).operationsPerTick
            : 0;
    }

    @ScriptCallable(
        name = "getHeat",
        description = "Current heat for induction-style machines, or 0 when not applicable.",
        returnTypes = { ReturnType.NUMBER })
    public int getHeat(TileEntityElectricMachine machine) {
        return machine instanceof TileEntityInduction ? ((TileEntityInduction) machine).heat : 0;
    }

    @ScriptCallable(
        name = "getMaxHeat",
        description = "Maximum heat for induction-style machines, or 0 when not applicable.",
        returnTypes = { ReturnType.NUMBER })
    public int getMaxHeat(TileEntityElectricMachine machine) {
        return machine instanceof TileEntityInduction ? TileEntityInduction.maxHeat : 0;
    }

    @ScriptCallable(name = "getTier", description = "EU sink tier of the machine.", returnTypes = { ReturnType.NUMBER })
    public int getTier(TileEntityElectricMachine machine) {
        return machine.getSinkTier();
    }

    @ScriptCallable(
        name = "hasRecipe",
        description = "Whether the machine currently has a matching input recipe.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean hasRecipe(TileEntityElectricMachine machine) {
        if (!(machine instanceof TileEntityStandardMachine)) {
            return false;
        }
        RecipeOutput output = ((TileEntityStandardMachine) machine).getOutput();
        return output != null && output.items != null && !output.items.isEmpty();
    }
}
