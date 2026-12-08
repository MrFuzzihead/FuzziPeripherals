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

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.nodes.INode;
import thaumcraft.api.nodes.NodeModifier;
import thaumcraft.api.nodes.NodeType;

/** Read-only Thaumcraft node type, modifier, identity and base-vis information. */
@Asynchronous
@PeripheralTypeId("thaumcraft_node")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftNodeAdapter implements IPeripheralAdapter {

    private static final String NONE = "NONE";

    @Override
    public Class<?> getTargetClass() {
        return INode.class;
    }

    @Override
    public String getSourceId() {
        return "thaumcraft_node";
    }

    @ScriptCallable(
        name = "getNodeType",
        description = "Node type name, or NONE when absent.",
        returnTypes = { ReturnType.STRING })
    public String getNodeType(INode node) {
        NodeType type = node.getNodeType();
        return type == null ? NONE : type.name();
    }

    @ScriptCallable(
        name = "getNodeModifier",
        description = "Node modifier name, or NONE when absent.",
        returnTypes = { ReturnType.STRING })
    public String getNodeModifier(INode node) {
        NodeModifier modifier = node.getNodeModifier();
        return modifier == null ? NONE : modifier.name();
    }

    @ScriptCallable(name = "getNodeId", description = "Stable node id.", returnTypes = { ReturnType.STRING })
    public String getNodeId(INode node) {
        return node.getId();
    }

    @ScriptCallable(
        name = "getAspectsBase",
        description = "Base aspects as a list of {name, tag, quantity} entries.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getAspectsBase(INode node) {
        return ThaumcraftAspectUtils.entries(node.getAspectsBase());
    }

    @ScriptCallable(
        name = "getNodeVisBase",
        description = "Base vis for one aspect by tag or display name.",
        returnTypes = { ReturnType.NUMBER })
    public int getNodeVisBase(INode node,
        @Arg(name = "aspect", description = "Aspect tag or display name.") String name) {
        Aspect aspect = ThaumcraftAspectUtils.resolve(name);
        return aspect == null ? 0 : node.getNodeVisBase(aspect);
    }
}
