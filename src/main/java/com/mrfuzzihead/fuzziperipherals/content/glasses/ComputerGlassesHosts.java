package com.mrfuzzihead.fuzziperipherals.content.glasses;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ComputerCraft computer id to glasses host registry.
 *
 * <p>
 * One host exists per computer id. Registering a new host for the same id tears the stale one down first, so a
 * computer reboot, chunk reload or API re-creation cannot leave two hosts serving one terminal. The map is bounded
 * by the number of running computers because every host unregisters on shutdown.
 * </p>
 */
public final class ComputerGlassesHosts {

    private static final Map<Integer, ComputerGlassesHost> HOSTS = new ConcurrentHashMap<>();

    private ComputerGlassesHosts() {}

    /** Registers (or replaces) the host for its computer id, tearing down the previous host. */
    public static void register(ComputerGlassesHost host) {
        if (host == null || host.getComputerId() <= 0) {
            return;
        }
        ComputerGlassesHost previous = HOSTS.put(host.getComputerId(), host);
        if (previous != null && previous != host) {
            previous.deactivateNow();
        }
    }

    public static void unregister(ComputerGlassesHost host) {
        if (host == null) {
            return;
        }
        HOSTS.remove(host.getComputerId(), host);
    }

    public static ComputerGlassesHost get(int computerId) {
        if (computerId <= 0) {
            return null;
        }
        purgeStaleRegistrations();
        return HOSTS.get(computerId);
    }

    /** Remove registry entries left by an older computer-host API instance. */
    public static void purgeStaleRegistrations() {
        for (com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost owner : new java.util.ArrayList<>(
            com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry.all())) {
            if (owner instanceof ComputerGlassesHost) {
                ComputerGlassesHost candidate = (ComputerGlassesHost) owner;
                if (HOSTS.get(candidate.getComputerId()) != candidate) {
                    com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry.unregister(candidate);
                }
            }
        }
    }

    public static Collection<ComputerGlassesHost> all() {
        return Collections.unmodifiableCollection(HOSTS.values());
    }

    /** Test hook: forget every host without running host teardown. */
    public static void clear() {
        HOSTS.clear();
    }
}
