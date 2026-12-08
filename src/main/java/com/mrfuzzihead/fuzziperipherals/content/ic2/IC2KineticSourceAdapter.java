package com.mrfuzzihead.fuzziperipherals.content.ic2;

import net.minecraftforge.common.util.ForgeDirection;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import ic2.api.energy.tile.IKineticSource;

/** Kinetic-source capacity exposed by IC2 kinetic generators. */
@Asynchronous
@PeripheralTypeId("kinetic_source")
@FeatureGroup("fuzziperipherals-ic2")
public final class IC2KineticSourceAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return IKineticSource.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_ic2_kinetic_source";
    }

    @ScriptCallable(
        name = "getMaxKineticEnergy",
        description = "Maximum kinetic energy this source can provide toward a side each tick.",
        returnTypes = { ReturnType.NUMBER })
    public int getMaxKineticEnergy(IKineticSource source,
        @Arg(name = "side", description = "Side to query, as a direction name or 0-5.") ForgeDirection side) {
        return source.maxrequestkineticenergyTick(side);
    }
}
