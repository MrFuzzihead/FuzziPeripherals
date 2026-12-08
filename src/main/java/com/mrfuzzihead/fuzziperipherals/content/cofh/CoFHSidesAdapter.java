package com.mrfuzzihead.fuzziperipherals.content.cofh;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import cofh.api.tileentity.IReconfigurableSides;

/** Read-only CoFH side configuration counts. */
@Asynchronous
@PeripheralTypeId("cofh_sides")
@FeatureGroup("fuzziperipherals-cofh")
public final class CoFHSidesAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return IReconfigurableSides.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_cofh_sides";
    }

    @ScriptCallable(
        name = "getNumConfig",
        description = "Number of side configurations available on a side.",
        returnTypes = { ReturnType.NUMBER })
    public int getNumConfig(IReconfigurableSides sides, @Arg(name = "side", description = "Side 0-5.") int side) {
        if (side < 0 || side >= 6) {
            return 0;
        }
        return sides.getNumConfig(side);
    }
}
