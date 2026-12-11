package com.mrfuzzihead.fuzziperipherals.content.mfr;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import powercrystals.minefactoryreloaded.tile.machine.TileEntityAutoJukebox;

@PeripheralTypeId("mfr_auto_jukebox")
@FeatureGroup("fuzziperipherals-mfr")
public final class MfrAutoJukeboxAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileEntityAutoJukebox.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_mfr_auto_jukebox";
    }

    @ScriptCallable(
        name = "getCanCopy",
        description = "Whether a disc can be copied.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean getCanCopy(TileEntityAutoJukebox jukebox) {
        return jukebox.getCanCopy();
    }

    @ScriptCallable(
        name = "getCanPlay",
        description = "Whether a disc can be played.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean getCanPlay(TileEntityAutoJukebox jukebox) {
        return jukebox.getCanPlay();
    }

    @ScriptCallable(name = "copy", description = "Copy the record in the auto-jukebox.")
    public void copy(TileEntityAutoJukebox jukebox) {
        jukebox.copyRecord();
    }

    @ScriptCallable(name = "play", description = "Play the record in the auto-jukebox.")
    public void play(TileEntityAutoJukebox jukebox) {
        jukebox.playRecord();
    }

    @ScriptCallable(name = "stop", description = "Stop the auto-jukebox.")
    public void stop(TileEntityAutoJukebox jukebox) {
        jukebox.stopRecord();
    }
}
