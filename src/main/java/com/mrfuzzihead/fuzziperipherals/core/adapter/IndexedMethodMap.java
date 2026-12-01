package com.mrfuzzihead.fuzziperipherals.core.adapter;

import java.util.HashMap;
import java.util.Map;

/**
 * Immutable-by-convention name to method index map. The array order is the stable Lua-visible order.
 */
public final class IndexedMethodMap {

    private final String[] names;
    private final LuaMethod[] methods;
    private final Map<String, Integer> indices;

    public IndexedMethodMap(Map<String, LuaMethod> source) {
        this.names = new String[source.size()];
        this.methods = new LuaMethod[source.size()];
        this.indices = new HashMap<>(source.size());

        java.util.List<String> sorted = new java.util.ArrayList<>(source.keySet());
        java.util.Collections.sort(sorted);

        for (int i = 0; i < sorted.size(); i++) {
            String name = sorted.get(i);
            names[i] = name;
            methods[i] = source.get(name);
            indices.put(name, i);
        }
    }

    public String[] getNames() {
        return names;
    }

    public LuaMethod get(int index) {
        return index >= 0 && index < methods.length ? methods[index] : null;
    }

    public int indexOf(String name) {
        Integer index = indices.get(name);
        return index == null ? -1 : index;
    }

    public int size() {
        return names.length;
    }
}
