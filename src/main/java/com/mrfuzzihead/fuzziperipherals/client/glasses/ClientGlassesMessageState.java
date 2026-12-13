package com.mrfuzzihead.fuzziperipherals.client.glasses;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesMessageSnapshotMessage;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Client cache for passive HUD messages, keyed by terminal and ordered by snapshot revision. */
@SideOnly(Side.CLIENT)
public final class ClientGlassesMessageState {

    private static final Map<Long, Tracked> BY_TERMINAL = new HashMap<>();

    private ClientGlassesMessageState() {}

    public static synchronized void accept(GlassesMessageSnapshotMessage message) {
        if (message == null || message.getTerminalId() <= 0L) {
            return;
        }
        long terminalId = message.getTerminalId();
        Tracked existing = BY_TERMINAL.get(terminalId);
        if (existing != null && message.getRevision() <= existing.revision) {
            return;
        }
        List<GlassesMessage> messages = new ArrayList<>(
            message.getMessages()
                .size());
        for (GlassesMessageSnapshotMessage.Entry entry : message.getMessages()) {
            messages.add(
                new GlassesMessage(
                    entry.getId(),
                    entry.getText(),
                    entry.getColor(),
                    entry.getAlpha(),
                    entry.getCreatedTick()));
        }
        BY_TERMINAL.put(terminalId, new Tracked(message.getRevision(), Collections.unmodifiableList(messages)));
    }

    public static synchronized List<GlassesMessage> get(long terminalId) {
        Tracked tracked = BY_TERMINAL.get(terminalId);
        return tracked == null ? Collections.<GlassesMessage>emptyList() : tracked.messages;
    }

    public static synchronized int getRevision(long terminalId) {
        Tracked tracked = BY_TERMINAL.get(terminalId);
        return tracked == null ? 0 : tracked.revision;
    }

    public static synchronized void clear(long terminalId) {
        BY_TERMINAL.remove(terminalId);
    }

    public static synchronized void clearAll() {
        BY_TERMINAL.clear();
    }

    private static final class Tracked {

        private final int revision;
        private final List<GlassesMessage> messages;

        private Tracked(int revision, List<GlassesMessage> messages) {
            this.revision = revision;
            this.messages = messages;
        }
    }
}
