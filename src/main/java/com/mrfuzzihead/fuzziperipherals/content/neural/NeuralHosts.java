package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Small server-side registry shell mapping persistent CC computer IDs to active neural hosts. N2 supplies the
 * lifecycle manager that registers/unregisters hosts; N1 uses it for the global API/adaptor wiring and tests.
 */
public final class NeuralHosts {

    private static final Map<Integer, NeuralHost> HOSTS = new ConcurrentHashMap<>();

    private NeuralHosts() {}

    public static void register(int computerId, NeuralHost host) {
        if (computerId <= 0) {
            throw new IllegalArgumentException("Neural computer id must be positive");
        }
        if (host == null) {
            throw new IllegalArgumentException("Neural host must not be null");
        }
        HOSTS.put(computerId, host);
    }

    public static NeuralHost get(int computerId) {
        return computerId <= 0 ? null : HOSTS.get(computerId);
    }

    public static void unregister(int computerId) {
        if (computerId > 0) {
            HOSTS.remove(computerId);
        }
    }

    public static void unregister(int computerId, NeuralHost expected) {
        if (computerId > 0 && expected != null) {
            HOSTS.remove(computerId, expected);
        }
    }

    public static int size() {
        return HOSTS.size();
    }

    public static void clear() {
        HOSTS.clear();
    }
}
