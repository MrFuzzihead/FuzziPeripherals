package com.mrfuzzihead.fuzziperipherals.content.binnie;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import binnie.core.machines.Machine;
import binnie.core.machines.TileEntityMachine;
import binnie.core.machines.power.IProcess;
import binnie.core.machines.power.PowerInfo;
import binnie.core.machines.power.ProcessInfo;
import binnie.core.machines.power.TankInfo;

/** Read-only combined state for Binnie machines: package identity, process, power and tanks. */
@Asynchronous
@PeripheralTypeId("binnie_machine")
@FeatureGroup("fuzziperipherals-binnie")
public final class BinnieMachineAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileEntityMachine.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_binnie_machine";
    }

    @ScriptCallable(
        name = "getPackageUID",
        description = "Binnie machine package uid.",
        returnTypes = { ReturnType.STRING })
    public String getPackageUID(TileEntityMachine tile) {
        Machine machine = tile.getMachine();
        return machine == null || machine.getPackage() == null ? ""
            : machine.getPackage()
                .getUID();
    }

    @ScriptCallable(
        name = "getPackageName",
        description = "Binnie machine package display name.",
        returnTypes = { ReturnType.STRING })
    public String getPackageName(TileEntityMachine tile) {
        Machine machine = tile.getMachine();
        return machine == null || machine.getPackage() == null ? ""
            : machine.getPackage()
                .getDisplayName();
    }

    @ScriptCallable(
        name = "getMachineOwnerName",
        description = "Machine owner name.",
        returnTypes = { ReturnType.STRING })
    public String getMachineOwnerName(TileEntityMachine tile) {
        Machine machine = tile.getMachine();
        return machine == null || machine.getOwner() == null ? ""
            : String.valueOf(
                machine.getOwner()
                    .getName());
    }

    @ScriptCallable(
        name = "getStoredEnergy",
        description = "Stored machine energy.",
        returnTypes = { ReturnType.NUMBER })
    public int getStoredEnergy(TileEntityMachine tile) {
        PowerInfo info = tile.getPowerInfo();
        return info == null ? 0 : info.getStoredEnergy();
    }

    @ScriptCallable(
        name = "getMaxStoredEnergy",
        description = "Maximum machine energy.",
        returnTypes = { ReturnType.NUMBER })
    public int getMaxStoredEnergy(TileEntityMachine tile) {
        PowerInfo info = tile.getPowerInfo();
        return info == null ? 0 : info.getMaxEnergy();
    }

    @ScriptCallable(
        name = "isInProgress",
        description = "Whether the machine process is active.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isInProgress(TileEntityMachine tile) {
        IProcess process = process(tile);
        return process != null && process.isInProgress();
    }

    @ScriptCallable(
        name = "getProcessProgress",
        description = "Current process progress.",
        returnTypes = { ReturnType.NUMBER })
    public float getProcessProgress(TileEntityMachine tile) {
        ProcessInfo info = processInfo(tile);
        return info == null ? 0.0F : info.getCurrentProgress();
    }

    @ScriptCallable(
        name = "getProcessTime",
        description = "Current process duration in ticks.",
        returnTypes = { ReturnType.NUMBER })
    public int getProcessTime(TileEntityMachine tile) {
        ProcessInfo info = processInfo(tile);
        return info == null ? 0 : info.getProcessTime();
    }

    @ScriptCallable(
        name = "getProcessEnergy",
        description = "Energy required by the current process.",
        returnTypes = { ReturnType.NUMBER })
    public int getProcessEnergy(TileEntityMachine tile) {
        ProcessInfo info = processInfo(tile);
        return info == null ? 0 : info.getProcessEnergy();
    }

    @ScriptCallable(
        name = "getProcessEnergyPerTick",
        description = "Process energy per tick.",
        returnTypes = { ReturnType.NUMBER })
    public float getProcessEnergyPerTick(TileEntityMachine tile) {
        ProcessInfo info = processInfo(tile);
        return info == null ? 0.0F : info.getEnergyPerTick();
    }

    @ScriptCallable(
        name = "getBinnieTanks",
        description = "Tank summaries with fluid name, amount and capacity.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getBinnieTanks(TileEntityMachine tile) {
        List<Map<Object, Object>> result = new ArrayList<>();
        TankInfo[] tanks = tile.getTankInfos();
        if (tanks == null) {
            return result;
        }
        for (TankInfo tank : tanks) {
            if (tank == null) {
                continue;
            }
            Map<Object, Object> data = new LinkedHashMap<>();
            data.put("name", tank.getName());
            data.put("amount", tank.getAmount());
            data.put("capacity", tank.getCapacity());
            data.put(
                "fluid",
                tank.liquid == null || tank.liquid.getFluid() == null ? ""
                    : tank.liquid.getFluid()
                        .getName());
            result.add(data);
        }
        return result;
    }

    private static IProcess process(TileEntityMachine tile) {
        Machine machine = tile.getMachine();
        return machine == null ? null : machine.getInterface(IProcess.class);
    }

    private static ProcessInfo processInfo(TileEntityMachine tile) {
        IProcess process = process(tile);
        return process == null ? null : process.getInfo();
    }
}
