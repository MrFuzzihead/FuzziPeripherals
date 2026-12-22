package com.mrfuzzihead.fuzziperipherals.client.neural;

import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralLinkSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Client-side cache of the latest server-authoritative Neural Links snapshot; cleared on world unload. */
@SideOnly(Side.CLIENT)
public final class ClientNeuralLinkState {

    private static volatile NeuralLinkSnapshot snapshot;

    private ClientNeuralLinkState() {}

    public static synchronized void setSnapshot(NeuralLinkSnapshot newSnapshot) {
        snapshot = newSnapshot;
    }

    public static synchronized NeuralLinkSnapshot getSnapshot() {
        return snapshot;
    }

    public static synchronized void clear() {
        snapshot = null;
    }

    public static synchronized int getRevision() {
        NeuralLinkSnapshot current = snapshot;
        return current == null ? -1 : current.getRevision();
    }
}
