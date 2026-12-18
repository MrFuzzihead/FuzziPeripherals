package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mrfuzzihead.fuzziperipherals.Config;

/**
 * Lightweight stable-ID registry for neural module definitions plus config allowlist/denylist gating. Module IDs are
 * exact stable namespaced strings; an empty allowlist allows all registered modules, a nonempty allowlist permits only
 * listed IDs, and the denylist always wins.
 *
 * <p>
 * Internal K0 seam for game tests and later neural modules; not a stable addon API.
 * </p>
 */
public final class NeuralModuleRegistry {

    private static final Map<String, NeuralModuleDefinition> DEFINITIONS = new LinkedHashMap<>();

    private NeuralModuleRegistry() {}

    public static synchronized void register(NeuralModuleDefinition definition) {
        if (definition == null) {
            throw new IllegalArgumentException("Neural module definition must not be null");
        }
        String id = definition.getId();
        if (!NeuralModuleId.isValid(id)) {
            throw new IllegalArgumentException("Invalid neural module id: " + id);
        }
        if (DEFINITIONS.containsKey(id)) {
            throw new IllegalArgumentException("Duplicate neural module id: " + id);
        }
        DEFINITIONS.put(id, definition);
    }

    public static synchronized NeuralModuleDefinition get(String moduleId) {
        if (!NeuralModuleId.isValid(moduleId)) {
            return null;
        }
        return DEFINITIONS.get(moduleId);
    }

    public static synchronized boolean contains(String moduleId) {
        return NeuralModuleId.isValid(moduleId) && DEFINITIONS.containsKey(moduleId);
    }

    public static synchronized List<String> registeredIds() {
        return new ArrayList<>(DEFINITIONS.keySet());
    }

    public static synchronized int size() {
        return DEFINITIONS.size();
    }

    public static synchronized boolean unregister(String moduleId) {
        if (!NeuralModuleId.isValid(moduleId)) {
            return false;
        }
        return DEFINITIONS.remove(moduleId) != null;
    }

    /** Clears registered definitions (test/reset seam). */
    public static synchronized void reset() {
        DEFINITIONS.clear();
    }

    /** Exact-ID allowlist/denylist gate. Blank/null entries are ignored and the denylist always wins. */
    public static boolean isAllowed(String moduleId) {
        if (!NeuralModuleId.isValid(moduleId)) {
            return false;
        }
        if (containsExactId(Config.neuralModuleDenylist, moduleId)) {
            return false;
        }
        String[] allowlist = Config.neuralModuleAllowlist;
        if (!hasAnyId(allowlist)) {
            return true;
        }
        return containsExactId(allowlist, moduleId);
    }

    private static boolean hasAnyId(String[] values) {
        if (values == null) {
            return false;
        }
        for (String value : values) {
            if (value != null && !value.trim()
                .isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsExactId(String[] values, String moduleId) {
        if (values == null) {
            return false;
        }
        for (String value : values) {
            if (value == null) {
                continue;
            }
            String trimmed = value.trim();
            if (!trimmed.isEmpty() && trimmed.equals(moduleId)) {
                return true;
            }
        }
        return false;
    }

    /** Test helper: unmodifiable snapshot of definitions. */
    static synchronized Map<String, NeuralModuleDefinition> snapshot() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(DEFINITIONS));
    }
}
