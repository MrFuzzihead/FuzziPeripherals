package com.mrfuzzihead.fuzziperipherals.core.generic;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import ic2.api.energy.tile.IEnergyConductor;

/**
 * Loss and breakdown information for IC2 cables and other energy conductors.
 */
@Asynchronous
@PeripheralTypeId("energy_storage")
@FeatureGroup("fuzziperipherals-generic-energy")
public final class IC2EnergyConductorAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return IEnergyConductor.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_generic_energy_ic2_conductor";
    }

    @ScriptCallable(
        name = "getEUConductionLoss",
        description = "EU lost per block travelled through this conductor.",
        returnTypes = { ReturnType.NUMBER })
    public double getEUConductionLoss(IEnergyConductor conductor) {
        return conductor.getConductionLoss();
    }

    @ScriptCallable(
        name = "getEUConductorBreakdownEnergy",
        description = "Energy that breaks this conductor when exceeded.",
        returnTypes = { ReturnType.NUMBER })
    public double getEUConductorBreakdownEnergy(IEnergyConductor conductor) {
        return conductor.getConductorBreakdownEnergy();
    }

    @ScriptCallable(
        name = "getEUInsulationBreakdownEnergy",
        description = "Energy that breaks this conductor's insulation when exceeded.",
        returnTypes = { ReturnType.NUMBER })
    public double getEUInsulationBreakdownEnergy(IEnergyConductor conductor) {
        return conductor.getInsulationBreakdownEnergy();
    }

    @ScriptCallable(
        name = "getEUInsulationEnergyAbsorption",
        description = "Energy absorbed by this conductor's insulation.",
        returnTypes = { ReturnType.NUMBER })
    public double getEUInsulationEnergyAbsorption(IEnergyConductor conductor) {
        return conductor.getInsulationEnergyAbsorption();
    }
}
