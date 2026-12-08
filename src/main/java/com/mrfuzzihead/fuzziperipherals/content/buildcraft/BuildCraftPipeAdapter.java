package com.mrfuzzihead.fuzziperipherals.content.buildcraft;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraftforge.common.util.ForgeDirection;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import buildcraft.api.gates.IGate;
import buildcraft.api.statements.IStatement;
import buildcraft.api.statements.StatementSlot;
import buildcraft.api.transport.IPipe;
import buildcraft.api.transport.IPipeTile;
import buildcraft.api.transport.PipeWire;
import buildcraft.api.transport.pluggable.IFacadePluggable;
import buildcraft.api.transport.pluggable.PipePluggable;

/** Read-only BuildCraft pipe type, wire, gate and pluggable state. */
@Asynchronous
@PeripheralTypeId("buildcraft_pipe")
@FeatureGroup("fuzziperipherals-buildcraft")
public final class BuildCraftPipeAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return IPipeTile.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_buildcraft_pipe";
    }

    @ScriptCallable(
        name = "getPipeType",
        description = "BuildCraft pipe transport type.",
        returnTypes = { ReturnType.STRING })
    public String getPipeType(IPipeTile pipe) {
        return pipe.getPipeType() == null ? ""
            : pipe.getPipeType()
                .name();
    }

    @ScriptCallable(name = "getPipeColor", description = "Pipe colour id.", returnTypes = { ReturnType.NUMBER })
    public int getPipeColor(IPipeTile pipe) {
        return pipe.getPipeColor();
    }

    @ScriptCallable(
        name = "isPipeConnected",
        description = "Whether the pipe is connected on a side.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isPipeConnected(IPipeTile pipe,
        @Arg(name = "side", description = "Side to query.") ForgeDirection side) {
        return pipe.isPipeConnected(side);
    }

    @ScriptCallable(
        name = "hasGate",
        description = "Whether a gate is installed on a side.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean hasGate(IPipeTile pipe, @Arg(name = "side", description = "Side to query.") ForgeDirection side) {
        IPipe actual = pipe.getPipe();
        return actual != null && actual.hasGate(side);
    }

    @ScriptCallable(
        name = "isWired",
        description = "Whether a wire colour is installed.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isWired(IPipeTile pipe,
        @Arg(name = "wire", description = "Wire colour: red, blue, green or yellow.") PipeWire wire) {
        IPipe actual = pipe.getPipe();
        return actual != null && actual.isWired(wire);
    }

    @ScriptCallable(
        name = "isWireActive",
        description = "Whether a wire colour is active.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isWireActive(IPipeTile pipe,
        @Arg(name = "wire", description = "Wire colour: red, blue, green or yellow.") PipeWire wire) {
        IPipe actual = pipe.getPipe();
        return actual != null && actual.isWireActive(wire);
    }

    @ScriptCallable(
        name = "hasPipePluggable",
        description = "Whether a pluggable is installed on a side.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean hasPipePluggable(IPipeTile pipe,
        @Arg(name = "side", description = "Side to query.") ForgeDirection side) {
        return pipe.hasPipePluggable(side);
    }

    @ScriptCallable(
        name = "hasBlockingPluggable",
        description = "Whether a blocking pluggable is installed on a side.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean hasBlockingPluggable(IPipeTile pipe,
        @Arg(name = "side", description = "Side to query.") ForgeDirection side) {
        return pipe.hasBlockingPluggable(side);
    }

    @ScriptCallable(
        name = "getPluggable",
        description = "Pluggable information on a side, or nil.",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> getPluggable(IPipeTile pipe,
        @Arg(name = "side", description = "Side to query.") ForgeDirection side) {
        PipePluggable pluggable = pipe.getPipePluggable(side);
        if (pluggable == null) {
            return null;
        }
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put(
            "type",
            pluggable.getClass()
                .getSimpleName());
        result.put("blocking", pluggable.isBlocking(pipe, side));
        if (pluggable instanceof IFacadePluggable) {
            IFacadePluggable facade = (IFacadePluggable) pluggable;
            Map<Object, Object> data = new LinkedHashMap<>();
            data.put(
                "block",
                facade.getCurrentBlock() == null ? ""
                    : facade.getCurrentBlock()
                        .getUnlocalizedName());
            data.put("meta", facade.getCurrentMetadata());
            data.put("transparent", facade.isTransparent());
            data.put("hollow", facade.isHollow());
            result.put("facade", data);
        }
        return result;
    }

    @ScriptCallable(
        name = "getGate",
        description = "Gate statement summary on a side, or nil.",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> getGate(IPipeTile pipe,
        @Arg(name = "side", description = "Side to query.") ForgeDirection side) {
        IPipe actual = pipe.getPipe();
        IGate gate = actual == null ? null : actual.getGate(side);
        if (gate == null) {
            return null;
        }
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("triggers", statements(gate.getTriggers()));
        result.put("actions", statements(gate.getActions()));
        List<String> active = new ArrayList<>();
        if (gate.getActiveActions() != null) {
            for (StatementSlot slot : gate.getActiveActions()) {
                if (slot != null && slot.statement != null) {
                    active.add(slot.statement.getUniqueTag());
                }
            }
        }
        result.put("activeActions", active);
        return result;
    }

    private static List<String> statements(Iterable<? extends IStatement> statements) {
        List<String> result = new ArrayList<>();
        if (statements != null) {
            for (IStatement statement : statements) {
                if (statement != null) {
                    result.add(statement.getUniqueTag());
                }
            }
        }
        return result;
    }
}
