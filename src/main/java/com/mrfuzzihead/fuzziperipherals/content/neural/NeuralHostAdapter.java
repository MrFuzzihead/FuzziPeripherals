package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.List;
import java.util.Map;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Env;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.peripheral.IComputerAccess;

/**
 * Adapter-backed Lua surface for the active neural interface host. N2 wires live identity, label, status and
 * capabilities.
 */
@Asynchronous
@PeripheralTypeId("neural")
@FeatureGroup("fuzziperipherals-neural")
public final class NeuralHostAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return NeuralHost.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_neural_host";
    }

    @ScriptCallable(
        name = "getComputerId",
        description = "Get the persistent ComputerCraft computer id.",
        returnTypes = { ReturnType.NUMBER })
    public int getComputerId(NeuralHost host) {
        return host.getComputerId();
    }

    @ScriptCallable(
        name = "getHostId",
        description = "Get this neural host's stable per-item identity.",
        returnTypes = { ReturnType.STRING })
    public String getHostId(NeuralHost host) {
        return host.getHostId();
    }

    @ScriptCallable(
        name = "getOwner",
        description = "Get the owning player's display name, falling back to the UUID when unavailable.",
        returnTypes = { ReturnType.STRING })
    public String getOwner(NeuralHost host) {
        return host.getOwner();
    }

    @ScriptCallable(
        name = "getOwnerId",
        description = "Get the owning player's stable UUID string.",
        returnTypes = { ReturnType.STRING })
    public String getOwnerId(NeuralHost host) {
        return host.getOwnerId();
    }

    @ScriptCallable(
        name = "getLabel",
        description = "Get the neural computer label.",
        returnTypes = { ReturnType.STRING })
    public String getLabel(NeuralHost host) {
        return host.getLabel();
    }

    @ScriptCallable(
        name = "setLabel",
        description = "Set the neural computer label (bounded to 32 characters).",
        returnTypes = { ReturnType.STRING })
    public String setLabel(NeuralHost host,
        @Arg(name = "label", description = "New label, trimmed and capped to 32 characters.") String label) {
        return host.setLabel(label);
    }

    @ScriptCallable(
        name = "isWorn",
        description = "Whether this neural interface is currently worn by its owner.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isWorn(NeuralHost host) {
        return host.isWorn();
    }

    @ScriptCallable(
        name = "isBoundToGlasses",
        description = "Whether glasses are currently bound to this neural computer.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isBoundToGlasses(NeuralHost host) {
        return host.isBoundToGlasses();
    }

    @ScriptCallable(
        name = "getBoundGlassesTerminal",
        description = "Get the bound glasses terminal GUID, or nil when unbound.",
        returnTypes = { ReturnType.STRING })
    public String getBoundGlassesTerminal(NeuralHost host) {
        return host.getBoundGlassesTerminal();
    }

    @ScriptCallable(
        name = "getCapabilities",
        description = "Get a table describing the host and available capability groups.",
        returnTypes = { ReturnType.TABLE })
    public Map<String, Object> getCapabilities(NeuralHost host) {
        return host.getCapabilities();
    }

    @ScriptCallable(
        name = "listModules",
        description = "List installed, enabled and supported neural module IDs in deterministic slot order.",
        returnTypes = { ReturnType.TABLE })
    public List<String> listModules(NeuralHost host) {
        return host.listModules();
    }

    @ScriptCallable(
        name = "hasModule",
        description = "Whether the exact stable neural module ID is installed, enabled and supported.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean hasModule(NeuralHost host,
        @Arg(
            name = "id",
            description = "Exact stable namespaced module ID, for example fuzziperipherals:kinetic.") String moduleId) {
        return host.hasModule(moduleId);
    }

    @ScriptCallable(
        name = "getModule",
        description = "Get the typed Lua object for an installed, enabled and supported module, or nil when unavailable.",
        returnTypes = { ReturnType.OBJECT })
    public ILuaObject getModule(NeuralHost host,
        @Arg(name = "id", description = "Exact stable namespaced module ID.") String moduleId,
        @Env("computer") IComputerAccess computer) {
        return host.getModule(moduleId, computer);
    }

    /** Direct-call convenience for tests; Lua invokes the annotated overload with the computer environment. */
    public ILuaObject getModule(NeuralHost host, String moduleId) {
        return getModule(host, moduleId, null);
    }
}
