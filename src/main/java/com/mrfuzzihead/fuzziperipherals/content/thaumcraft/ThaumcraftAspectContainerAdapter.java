package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import java.util.List;
import java.util.Map;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import dan200.computercraft.api.lua.LuaException;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectContainer;
import thaumcraft.common.tiles.TileJarFillable;

/** Read-only aspect-container view for jars, alembics, reservoirs and other Thaumcraft containers. */
@Asynchronous
@PeripheralTypeId("thaumcraft_aspects")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftAspectContainerAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return IAspectContainer.class;
    }

    @Override
    public String getSourceId() {
        return "thaumcraft_aspect_container";
    }

    @ScriptCallable(
        name = "getAspects",
        description = "Get aspects as a list of {name, tag, quantity} entries. Jars with a filter report that filter at quantity 0 when empty.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getAspects(IAspectContainer container) {
        AspectList aspects = container.getAspects();
        List<Map<Object, Object>> result = ThaumcraftAspectUtils.entries(aspects);
        if (result.isEmpty() && container instanceof TileJarFillable) {
            Aspect filter = ((TileJarFillable) container).aspectFilter;
            if (filter != null) {
                result.add(ThaumcraftAspectUtils.entry(filter, 0));
            }
        }
        return result;
    }

    @ScriptCallable(
        name = "getAspectsSum",
        description = "Get aspects as a map keyed by aspect display name.",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> getAspectsSum(IAspectContainer container) {
        return ThaumcraftAspectUtils.nameTable(container.getAspects());
    }

    @ScriptCallable(
        name = "getAspectTable",
        description = "Get aspects as a map keyed by aspect tag.",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> getAspectTable(IAspectContainer container) {
        return ThaumcraftAspectUtils.tagTable(container.getAspects());
    }

    @ScriptCallable(
        name = "getAspectCount",
        description = "Get the amount of one aspect by tag or display name.",
        returnTypes = { ReturnType.NUMBER })
    public int getAspectCount(IAspectContainer container,
        @Arg(name = "aspect", description = "Aspect tag or display name.") String name) throws LuaException {
        Aspect aspect = ThaumcraftAspectUtils.resolve(name);
        if (aspect == null) {
            throw new LuaException("Unknown aspect '" + name + "'");
        }
        AspectList aspects = container.getAspects();
        return aspects == null ? 0 : aspects.getAmount(aspect);
    }
}
