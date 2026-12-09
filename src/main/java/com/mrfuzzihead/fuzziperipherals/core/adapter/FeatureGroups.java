package com.mrfuzzihead.fuzziperipherals.core.adapter;

import java.util.Collection;
import java.util.Collections;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Config-controlled feature-group filter. Only the ComputerCraft architecture is relevant here.
 * The filter runs during adapter composition, so changes apply on the next game start.
 */
public final class FeatureGroups {

    private static final Set<String> DISABLED = Collections.newSetFromMap(new ConcurrentHashMap<>());

    private FeatureGroups() {}

    public static void reload(String[] entries) {
        DISABLED.clear();
        if (entries == null) {
            return;
        }
        for (String entry : entries) {
            if (entry == null) {
                continue;
            }
            String value = entry.trim();
            if (value.isEmpty()) {
                continue;
            }
            int separator = value.indexOf(':');
            if (separator > 0) {
                String architecture = value.substring(separator + 1)
                    .trim();
                if (!"ComputerCraft".equalsIgnoreCase(architecture) && !"cc".equalsIgnoreCase(architecture)) {
                    continue;
                }
                value = value.substring(0, separator)
                    .trim();
            }
            if (!value.isEmpty()) {
                DISABLED.add(normalize(value));
            }
        }
    }

    public static boolean isEnabled(String group) {
        return group == null || group.trim()
            .isEmpty() || !DISABLED.contains(normalize(group));
    }

    public static boolean isEnabled(Collection<String> groups) {
        if (groups == null) {
            return true;
        }
        for (String group : groups) {
            if (!isEnabled(group)) {
                return false;
            }
        }
        return true;
    }

    public static Set<String> disabled() {
        return Collections.unmodifiableSet(DISABLED);
    }

    public static void clear() {
        DISABLED.clear();
    }

    private static String normalize(String group) {
        return group.trim()
            .toLowerCase(Locale.ENGLISH);
    }
}
