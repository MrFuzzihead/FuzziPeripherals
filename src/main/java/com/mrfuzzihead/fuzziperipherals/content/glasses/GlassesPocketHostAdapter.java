package com.mrfuzzihead.fuzziperipherals.content.glasses;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.glasses.PocketGlassesHost;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import dan200.computercraft.api.lua.LuaException;

/**
 * Pocket Computer binding adapter.
 *
 * <p>
 * The methods are dispatched on the main thread because they read player inventories and rewrite item NBT. They are
 * registered only for {@link PocketGlassesHost}, so the hidden debug host and the fixed-Computer host never expose a
 * binding call that cannot work for them.
 * </p>
 */
@Asynchronous
@PeripheralTypeId("glasses_pocket")
@FeatureGroup("fuzziperipherals-glasses")
public final class GlassesPocketHostAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return PocketGlassesHost.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_glasses_pocket_host";
    }

    @ScriptCallable(
        name = "bind",
        description = "Bind the holder's worn or carried glasses to this Pocket Computer and return the terminal GUID.",
        returnTypes = { ReturnType.STRING })
    public String bind(PocketGlassesHost host) throws LuaException {
        return TerminalId.format(host.bind());
    }

    @ScriptCallable(
        name = "unbind",
        description = "Clear this Pocket Computer binding from the holder's glasses while preserving the terminal.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean unbind(PocketGlassesHost host) throws LuaException {
        return host.unbind();
    }

    @ScriptCallable(
        name = "isBound",
        description = "Whether the Pocket Computer holder has glasses bound to this computer.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isBound(PocketGlassesHost host) {
        return host.isBound();
    }
}
