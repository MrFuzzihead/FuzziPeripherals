package com.mrfuzzihead.fuzziperipherals.content.cofh;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import cofh.thermalexpansion.block.ender.TileTesseract;

/** Thermal Expansion tesseract transfer modes and ownership. */
@Asynchronous
@PeripheralTypeId("thermal_tesseract")
@FeatureGroup("fuzziperipherals-cofh")
public final class ThermalTesseractAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileTesseract.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thermal_tesseract";
    }

    @ScriptCallable(
        name = "getItemMode",
        description = "Tesseract item transfer mode.",
        returnTypes = { ReturnType.STRING })
    public String getItemMode(TileTesseract tesseract) {
        return mode(tesseract.modeSendItems(), tesseract.modeReceiveItems());
    }

    @ScriptCallable(
        name = "getFluidMode",
        description = "Tesseract fluid transfer mode.",
        returnTypes = { ReturnType.STRING })
    public String getFluidMode(TileTesseract tesseract) {
        return mode(tesseract.modeSendFluid(), tesseract.modeReceiveFluid());
    }

    @ScriptCallable(
        name = "getEnergyMode",
        description = "Tesseract energy transfer mode.",
        returnTypes = { ReturnType.STRING })
    public String getEnergyMode(TileTesseract tesseract) {
        return mode(tesseract.modeSendEnergy(), tesseract.modeReceiveEnergy());
    }

    @ScriptCallable(
        name = "isOwner",
        description = "Whether a player name owns this tesseract.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isOwner(TileTesseract tesseract, @Arg(name = "player", description = "Player name.") String player) {
        return tesseract.isOwner(player);
    }

    private static String mode(boolean send, boolean receive) {
        if (send) {
            return "send";
        }
        if (receive) {
            return "receive";
        }
        return "disabled";
    }
}
