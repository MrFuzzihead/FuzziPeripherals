package com.mrfuzzihead.fuzziperipherals.content.debug;

import net.minecraftforge.common.util.ForgeDirection;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ArgType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Env;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

/**
 * The smallest useful adapter: it proves discovery, composition, argument binding, return conversion and docs.
 */
@PeripheralTypeId("debug_peripheral")
@FeatureGroup("fuzziperipherals-debug")
public final class DebugAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileDebugPeripheral.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_debug";
    }

    @ScriptCallable(
        name = "getSide",
        description = "Get the side of the block the computer is attached from.",
        returnTypes = { ReturnType.STRING })
    public String getSide(TileDebugPeripheral target, @Env("side") int side) {
        return ForgeDirection.getOrientation(side & 7)
            .name();
    }

    @ScriptCallable(
        name = "getDebugValue",
        description = "Return a fixed value, used by the Phase 1 game test and docs examples.",
        returnTypes = { ReturnType.STRING })
    public String getDebugValue(@com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg(
        name = "suffix",
        description = "Text appended to the fixed value.",
        type = ArgType.STRING,
        isNullable = true) String suffix) {
        return suffix == null ? "fuzzi" : "fuzzi-" + suffix;
    }
}
