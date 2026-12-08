package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import java.util.List;
import java.util.Map;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.api.nodes.NodeModifier;
import thaumcraft.api.nodes.NodeType;
import thaumcraft.common.tiles.TileNodeEnergized;

/** Read-only energized-node type, modifier and aura state. */
@Asynchronous
@PeripheralTypeId("thaumcraft_energized_node")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftEnergizedNodeAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileNodeEnergized.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thaumcraft_energized_node";
    }

    @ScriptCallable(name = "getNodeType", description = "Node type name.", returnTypes = { ReturnType.STRING })
    public String getNodeType(TileNodeEnergized node) {
        NodeType type = node.getNodeType();
        return type == null ? "NONE" : type.name();
    }

    @ScriptCallable(name = "getNodeModifier", description = "Node modifier name.", returnTypes = { ReturnType.STRING })
    public String getNodeModifier(TileNodeEnergized node) {
        NodeModifier modifier = node.getNodeModifier();
        return modifier == null ? "NONE" : modifier.name();
    }

    @ScriptCallable(name = "getAuraBase", description = "Base aura aspects.", returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getAuraBase(TileNodeEnergized node) {
        return ThaumcraftAspectUtils.entries(node.getAuraBase());
    }

    @ScriptCallable(name = "getRange", description = "Node link range.", returnTypes = { ReturnType.NUMBER })
    public int getRange(TileNodeEnergized node) {
        return node.getRange();
    }

    @ScriptCallable(name = "getAttunement", description = "Node attunement.", returnTypes = { ReturnType.NUMBER })
    public int getAttunement(TileNodeEnergized node) {
        return node.getAttunement();
    }
}
