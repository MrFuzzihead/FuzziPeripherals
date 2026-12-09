package com.mrfuzzihead.fuzziperipherals.core.adapter;

import java.util.Arrays;
import java.util.Collections;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.mrfuzzihead.fuzziperipherals.api.peripheral.Ignore;

/** Config/IMC-controlled target blacklist. */
public final class AdapterBlacklist {

    private static final Set<String> CONFIGURED = Collections.newSetFromMap(new ConcurrentHashMap<>());

    private AdapterBlacklist() {}

    public static void reload(String[] classNames) {
        CONFIGURED.clear();
        if (classNames == null) {
            return;
        }
        Arrays.stream(classNames)
            .filter(
                name -> name != null && !name.trim()
                    .isEmpty())
            .map(AdapterBlacklist::normalize)
            .forEach(CONFIGURED::add);
    }

    public static void add(String className) {
        if (className != null && !className.trim()
            .isEmpty()) {
            CONFIGURED.add(normalize(className));
        }
    }

    public static boolean isBlacklisted(Class<?> type) {
        if (type == null) {
            return false;
        }
        if (CONFIGURED.contains(normalize(type.getName()))) {
            return true;
        }
        if (type.isAnnotationPresent(Ignore.class)) {
            return true;
        }
        try {
            type.getField("OPENPERIPHERAL_IGNORE");
            return true;
        } catch (NoSuchFieldException ignored) {
            // Not a marker field.
        } catch (RuntimeException ignored) {
            // A broken class must not prevent the provider from serving other tiles.
        }
        try {
            type.getField("FUZZIPERIPHERALS_IGNORE");
            return true;
        } catch (NoSuchFieldException ignored) {
            return false;
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    public static Set<String> configured() {
        return Collections.unmodifiableSet(CONFIGURED);
    }

    public static void clear() {
        CONFIGURED.clear();
    }

    private static String normalize(String className) {
        return className.trim()
            .toLowerCase(Locale.ENGLISH);
    }
}
