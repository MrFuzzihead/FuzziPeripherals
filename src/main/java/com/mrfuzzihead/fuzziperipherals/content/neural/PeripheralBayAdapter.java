package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.List;
import java.util.Map;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Env;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;

/** Fixed-method Lua surface for the physical Neural Peripheral Bay module. */
@PeripheralTypeId("neural_peripheral_bay")
@FeatureGroup("fuzziperipherals-neural")
public final class PeripheralBayAdapter implements IPeripheralAdapter {

    public static final String SOURCE_ID = "fuzziperipherals_neural_peripheral_bay";

    @Override
    public Class<?> getTargetClass() {
        return PeripheralBayTarget.class;
    }

    @Override
    public String getSourceId() {
        return SOURCE_ID;
    }

    @ScriptCallable(
        name = "list",
        description = "List the bay's contained peripheral hardware entries with 1-based index, type and display name.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> list(PeripheralBayTarget target) throws LuaException {
        return target.list();
    }

    @ScriptCallable(
        name = "wrap",
        description = "Get a typed Lua wrapper object for contained hardware by 1-based index or peripheral type.",
        returnTypes = { ReturnType.OBJECT })
    public Object wrap(PeripheralBayTarget target, @Env("computer") IComputerAccess computer,
        @Arg(name = "selector", description = "1-based hardware index or peripheral type name.") Object selector)
        throws LuaException {
        return target.wrap(selector, computer);
    }
}
