package com.mrfuzzihead.fuzziperipherals.content.ic2;

import net.minecraftforge.common.util.ForgeDirection;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import ic2.api.energy.tile.IHeatSource;

/** Heat-source capacity exposed by IC2 heat generators. */
@Asynchronous
@PeripheralTypeId("heat_source")
@FeatureGroup("fuzziperipherals-ic2")
public final class IC2HeatSourceAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return IHeatSource.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_ic2_heat_source";
    }

    @ScriptCallable(
        name = "getMaxHeat",
        description = "Maximum heat this source can emit toward a side each tick.",
        returnTypes = { ReturnType.NUMBER })
    public int getMaxHeat(IHeatSource source,
        @Arg(name = "side", description = "Side to query, as a direction name or 0-5.") ForgeDirection side) {
        return source.maxrequestHeatTick(side);
    }

    @ScriptCallable(
        name = "getMaxKineticEnergy",
        description = "OpenPeripheral-compatible alias for getMaxHeat(side).",
        returnTypes = { ReturnType.NUMBER })
    public int getMaxKineticEnergy(IHeatSource source,
        @Arg(name = "side", description = "Side to query, as a direction name or 0-5.") ForgeDirection side) {
        return getMaxHeat(source, side);
    }
}
