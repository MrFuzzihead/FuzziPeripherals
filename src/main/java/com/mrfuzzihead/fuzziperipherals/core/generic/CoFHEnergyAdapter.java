package com.mrfuzzihead.fuzziperipherals.core.generic;

import net.minecraftforge.common.util.ForgeDirection;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Optionals;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import cofh.api.energy.IEnergyConnection;
import cofh.api.energy.IEnergyProvider;
import cofh.api.energy.IEnergyReceiver;
import cofh.api.tileentity.IEnergyInfo;

/**
 * Extra CoFH RF methods layered beside ComputerCraft's native {@code energy_storage} module.
 *
 * <p>
 * CC owns {@code energy_storage} and supplies {@code getEnergy()}/{@code getEnergyCapacity()}.
 * This adapter adds the side-aware CoFH names and, for machines exposing {@link IEnergyInfo}, the
 * per-tick information that the generic storage interface does not have. It targets
 * {@link IEnergyConnection} so it also covers receiver-only machines such as Thermal Expansion's
 * Redstone Furnace, not just combined receiver/provider energy cells.
 * </p>
 */
@Asynchronous
@PeripheralTypeId("energy_storage")
@FeatureGroup("fuzziperipherals-generic-energy")
public final class CoFHEnergyAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return IEnergyConnection.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_generic_energy_cofh";
    }

    @ScriptCallable(
        name = "getEnergyStored",
        description = "CoFH RF energy stored, optionally queried from one side.",
        returnTypes = { ReturnType.NUMBER })
    public int getEnergyStored(IEnergyConnection tile,
        @Optionals @Arg(
            name = "side",
            description = "Optional side 0-5; omitted means side-agnostic.",
            isNullable = true) Integer side) {
        ForgeDirection direction = direction(side);
        if (tile instanceof IEnergyReceiver) {
            return ((IEnergyReceiver) tile).getEnergyStored(direction);
        }
        if (tile instanceof IEnergyProvider) {
            return ((IEnergyProvider) tile).getEnergyStored(direction);
        }
        return 0;
    }

    @ScriptCallable(
        name = "getMaxEnergyStored",
        description = "CoFH RF energy capacity, optionally queried from one side.",
        returnTypes = { ReturnType.NUMBER })
    public int getMaxEnergyStored(IEnergyConnection tile,
        @Optionals @Arg(
            name = "side",
            description = "Optional side 0-5; omitted means side-agnostic.",
            isNullable = true) Integer side) {
        ForgeDirection direction = direction(side);
        if (tile instanceof IEnergyReceiver) {
            return ((IEnergyReceiver) tile).getMaxEnergyStored(direction);
        }
        if (tile instanceof IEnergyProvider) {
            return ((IEnergyProvider) tile).getMaxEnergyStored(direction);
        }
        return 0;
    }

    @ScriptCallable(
        name = "getEnergyPerTick",
        description = "Current per-tick energy use/input when the machine exposes CoFH energy info.",
        returnTypes = { ReturnType.NUMBER })
    public int getEnergyPerTick(IEnergyConnection tile) {
        return tile instanceof IEnergyInfo ? ((IEnergyInfo) tile).getInfoEnergyPerTick() : 0;
    }

    @ScriptCallable(
        name = "getMaxEnergyPerTick",
        description = "Maximum per-tick energy use/input when the machine exposes CoFH energy info.",
        returnTypes = { ReturnType.NUMBER })
    public int getMaxEnergyPerTick(IEnergyConnection tile) {
        return tile instanceof IEnergyInfo ? ((IEnergyInfo) tile).getInfoMaxEnergyPerTick() : 0;
    }

    private static ForgeDirection direction(Integer side) {
        if (side == null || side < 0 || side >= ForgeDirection.VALID_DIRECTIONS.length) {
            return ForgeDirection.UNKNOWN;
        }
        return ForgeDirection.VALID_DIRECTIONS[side];
    }
}
