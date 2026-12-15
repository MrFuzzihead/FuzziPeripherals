package com.mrfuzzihead.fuzziperipherals.client.glasses;

import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesCaptureConfigMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesClientSink;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesHudConfigMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesMessageSnapshotMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesResolutionRequestMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesSnapshotMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesTypedSnapshotMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesWidgetStateMessage;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Client-only implementation of the common network sink. */
@SideOnly(Side.CLIENT)
public final class ClientGlassesSink implements GlassesClientSink {

    @Override
    public void accept(GlassesSnapshotMessage message) {
        ClientGlassesState.accept(message);
    }

    @Override
    public void accept(GlassesTypedSnapshotMessage message) {
        ClientGlassesState.acceptTyped(message);
    }

    @Override
    public void accept(GlassesMessageSnapshotMessage message) {
        ClientGlassesMessageState.accept(message);
    }

    @Override
    public void hudConfig(GlassesHudConfigMessage message) {
        ClientGlassesHudState.apply(message);
    }

    @Override
    public void captureConfig(GlassesCaptureConfigMessage message) {
        ClientGlassesCaptureState.apply(message);
    }

    @Override
    public void resolutionRequest(GlassesResolutionRequestMessage message) {
        ClientGlassesResolutionState.acceptRequest(message);
    }

    @Override
    public void widgetState(GlassesWidgetStateMessage message) {
        ClientGlassesWidgetState.apply(message);
    }

    @Override
    public void clear(long terminalId) {
        ClientGlassesState.clear(terminalId);
        ClientGlassesMessageState.clear(terminalId);
        ClientGlassesHudState.clear(terminalId);
        ClientGlassesWidgetState.clear(terminalId);
    }
}
