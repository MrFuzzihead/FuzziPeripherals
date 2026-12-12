package com.mrfuzzihead.fuzziperipherals.api.glasses;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Terminal-id to host registry. Host implementations register on validate and unregister on invalidate. */
public final class GlassesHostRegistry {

    private static final Map<Long, DisplayHost> HOSTS = new ConcurrentHashMap<>();

    private GlassesHostRegistry() {}

    public static void register(DisplayHost host) {
        if (host == null || host.getTerminalId() <= 0L) {
            return;
        }
        HOSTS.put(host.getTerminalId(), host);
    }

    public static void unregister(DisplayHost host) {
        if (host == null) {
            return;
        }
        HOSTS.remove(host.getTerminalId(), host);
    }

    public static DisplayHost get(long terminalId) {
        return terminalId <= 0L ? null : HOSTS.get(terminalId);
    }

    public static Collection<DisplayHost> all() {
        return Collections.unmodifiableCollection(HOSTS.values());
    }

    public static void clear() {
        HOSTS.clear();
    }
}
