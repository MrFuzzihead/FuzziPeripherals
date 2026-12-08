package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;

/** Shared conversion helpers for Thaumcraft aspect tables. */
final class ThaumcraftAspectUtils {

    private ThaumcraftAspectUtils() {}

    static List<Map<Object, Object>> entries(AspectList aspects) {
        List<Map<Object, Object>> result = new ArrayList<>();
        if (aspects == null) {
            return result;
        }
        for (Aspect aspect : aspects.getAspects()) {
            if (aspect != null) {
                result.add(entry(aspect, aspects.getAmount(aspect)));
            }
        }
        return result;
    }

    static Map<Object, Object> tagTable(AspectList aspects) {
        Map<Object, Object> result = new LinkedHashMap<>();
        if (aspects == null) {
            return result;
        }
        for (Aspect aspect : aspects.getAspects()) {
            if (aspect != null) {
                result.put(aspect.getTag(), aspects.getAmount(aspect));
            }
        }
        return result;
    }

    static Map<Object, Object> nameTable(AspectList aspects) {
        Map<Object, Object> result = new LinkedHashMap<>();
        if (aspects == null) {
            return result;
        }
        for (Aspect aspect : aspects.getAspects()) {
            if (aspect != null) {
                result.put(aspect.getName(), aspects.getAmount(aspect));
            }
        }
        return result;
    }

    static Map<Object, Object> entry(Aspect aspect, int amount) {
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("name", aspect.getName());
        result.put("tag", aspect.getTag());
        result.put("quantity", amount);
        return result;
    }

    static Aspect resolve(String name) {
        if (name == null) {
            return null;
        }
        Aspect aspect = Aspect.getAspect(name.toLowerCase(Locale.ENGLISH));
        if (aspect != null) {
            return aspect;
        }
        for (Aspect candidate : Aspect.aspects.values()) {
            if (candidate.getName()
                .equalsIgnoreCase(name)) {
                return candidate;
            }
        }
        return null;
    }

    static String tag(Aspect aspect) {
        return aspect == null ? "" : aspect.getTag();
    }

    static String name(Aspect aspect) {
        return aspect == null ? "" : aspect.getName();
    }
}
