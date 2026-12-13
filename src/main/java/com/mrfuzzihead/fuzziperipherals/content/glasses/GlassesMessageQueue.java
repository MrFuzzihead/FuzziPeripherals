package com.mrfuzzihead.fuzziperipherals.content.glasses;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesMessage;

/** Host-level capped FIFO for passive HUD messages. Not thread-safe; the server thread owns it. */
public final class GlassesMessageQueue {

    private final Deque<GlassesMessage> messages = new ArrayDeque<>();
    private int nextId = 1;
    private int revision;

    /** Returns the new message id, or 0 when the text is empty or over the configured length cap. */
    public int add(String text, int color, float alpha, int createdTick) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        int maxLength = Math.max(1, Config.glassesMaxMessageLength);
        if (text.codePointCount(0, text.length()) > maxLength) {
            return 0;
        }
        int maxMessages = Math.max(1, Config.glassesMaxMessages);
        while (messages.size() >= maxMessages) {
            messages.removeFirst();
        }
        int id = nextId++;
        messages.addLast(new GlassesMessage(id, text, color, alpha, createdTick));
        revision++;
        return id;
    }

    public List<GlassesMessage> snapshot() {
        return Collections.unmodifiableList(new ArrayList<>(messages));
    }

    public int size() {
        return messages.size();
    }

    public int getRevision() {
        return revision;
    }

    public void clear() {
        if (!messages.isEmpty()) {
            revision++;
        }
        messages.clear();
    }
}
