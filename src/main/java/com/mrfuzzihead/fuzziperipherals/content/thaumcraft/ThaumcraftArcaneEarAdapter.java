package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import dan200.computercraft.api.lua.LuaException;
import thaumcraft.common.tiles.TileSensor;

/** Arcane ear note and tone controls. */
@Asynchronous
@PeripheralTypeId("thaumcraft_ear")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftArcaneEarAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileSensor.class;
    }

    @Override
    public String getSourceId() {
        return "thaumcraft_ear";
    }

    @ScriptCallable(name = "getNote", description = "Configured note, 0-24.", returnTypes = { ReturnType.NUMBER })
    public int getNote(TileSensor ear) {
        return ear.note;
    }

    @ScriptCallable(name = "setNote", description = "Set the note, 0-24.", returnTypes = {})
    public void setNote(TileSensor ear, @Arg(name = "note", description = "Note pitch, 0-24.") int note)
        throws LuaException {
        if (note < 0 || note > 24) {
            throw new LuaException("note must be between 0 and 24");
        }
        ear.note = (byte) note;
        ear.markDirty();
    }

    @ScriptCallable(name = "getTone", description = "Configured tone, 0-4.", returnTypes = { ReturnType.NUMBER })
    public int getTone(TileSensor ear) {
        return ear.tone;
    }

    @ScriptCallable(name = "setTone", description = "Set the tone, 0-4.", returnTypes = {})
    public void setTone(TileSensor ear, @Arg(name = "tone", description = "Instrument tone, 0-4.") int tone)
        throws LuaException {
        if (tone < 0 || tone > 4) {
            throw new LuaException("tone must be between 0 and 4");
        }
        ear.tone = (byte) tone;
        ear.markDirty();
    }

    @ScriptCallable(
        name = "getRedstoneSignal",
        description = "Current ear redstone pulse.",
        returnTypes = { ReturnType.NUMBER })
    public int getRedstoneSignal(TileSensor ear) {
        return ear.redstoneSignal;
    }
}
