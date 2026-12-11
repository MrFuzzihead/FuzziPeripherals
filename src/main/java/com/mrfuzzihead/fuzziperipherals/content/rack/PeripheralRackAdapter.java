package com.mrfuzzihead.fuzziperipherals.content.rack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Alias;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Env;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;

/** Lua surface for the peripheral rack. */
@PeripheralTypeId("peripheral_rack")
@FeatureGroup("fuzziperipherals-peripheral-rack")
public final class PeripheralRackAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TilePeripheralRack.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_peripheral_rack";
    }

    @Alias("getContainedPeripherals")
    @ScriptCallable(
        name = "list",
        description = "List the rack's contained peripheral modules.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> list(TilePeripheralRack rack) {
        List<Map<Object, Object>> result = new ArrayList<>();
        for (int i = 0; i < rack.getSizeInventory(); i++) {
            RackModule module = rack.getModule(i);
            if (module == null) {
                continue;
            }
            Map<Object, Object> entry = new LinkedHashMap<>();
            entry.put("index", i + 1);
            entry.put("type", module.getType());
            entry.put(
                "name",
                module.getDisplay()
                    .getDisplayName());
            result.add(entry);
        }
        return result;
    }

    @ScriptCallable(
        name = "getTypes",
        description = "List the types of the rack's contained modules.",
        returnTypes = { ReturnType.TABLE })
    public List<String> getTypes(TilePeripheralRack rack) {
        List<String> result = new ArrayList<>();
        for (int i = 0; i < rack.getSizeInventory(); i++) {
            RackModule module = rack.getModule(i);
            if (module != null) {
                result.add(module.getType());
            }
        }
        return result;
    }

    @ScriptCallable(
        name = "getCapacity",
        description = "Number of module slots in the rack.",
        returnTypes = { ReturnType.NUMBER })
    public int getCapacity(TilePeripheralRack rack) {
        return rack.getSizeInventory();
    }

    @Alias("wrapPeripheral")
    @ScriptCallable(
        name = "wrap",
        description = "Get a Lua object for a contained module by 1-based index or type.",
        returnTypes = { ReturnType.OBJECT })
    public Object wrap(TilePeripheralRack rack, @Env("computer") IComputerAccess computer,
        @Arg(name = "module", description = "1-based module index or peripheral type.") Object selector)
        throws LuaException {
        RackModule module = select(rack, selector);
        if (module == null) {
            throw new LuaException("No such peripheral module: " + selector);
        }
        return new RackPeripheralObject(module, computer);
    }

    private static RackModule select(TilePeripheralRack rack, Object selector) throws LuaException {
        if (selector instanceof Number) {
            int index = ((Number) selector).intValue();
            if (index < 1 || index > rack.getSizeInventory()) {
                throw new LuaException("Module index out of range: " + index);
            }
            return rack.getModule(index - 1);
        }
        if (selector instanceof String) {
            return rack.getModule((String) selector);
        }
        throw new LuaException("Module selector must be a 1-based index or a type name");
    }
}
