package com.mrfuzzihead.fuzziperipherals.client.neural;

import java.util.HashSet;
import java.util.Set;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Client-side cache of entity ids that currently carry a mob Neural Interface; cleared on world unload. */
@SideOnly(Side.CLIENT)
public final class NeuralAttachmentClientState {

    private static final Set<Integer> ATTACHED = new HashSet<>();

    private NeuralAttachmentClientState() {}

    public static synchronized void set(int entityId, boolean attached) {
        if (attached) {
            ATTACHED.add(Integer.valueOf(entityId));
        } else {
            ATTACHED.remove(Integer.valueOf(entityId));
        }
    }

    public static synchronized boolean isAttached(int entityId) {
        return ATTACHED.contains(Integer.valueOf(entityId));
    }

    public static synchronized void clear() {
        ATTACHED.clear();
    }

    public static synchronized int size() {
        return ATTACHED.size();
    }
}
