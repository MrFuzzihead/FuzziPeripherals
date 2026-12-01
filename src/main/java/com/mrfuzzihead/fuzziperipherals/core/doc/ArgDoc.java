package com.mrfuzzihead.fuzziperipherals.core.doc;

import java.util.Collections;
import java.util.List;

/**
 * Documentation for one Lua-visible argument.
 */
public final class ArgDoc {

    private final String name;
    private final String type;
    private final boolean optional;
    private final String description;

    public ArgDoc(String name, String type, boolean optional, String description) {
        this.name = name;
        this.type = type;
        this.optional = optional;
        this.description = description == null ? "" : description;
    }

    public String getName() {
        return name;
    }

    public String getType() {
        return type;
    }

    public boolean isOptional() {
        return optional;
    }

    public String getDescription() {
        return description;
    }

    public List<Object> toLua() {
        return java.util.Arrays.asList(name, type, optional ? Boolean.TRUE : Boolean.FALSE, description);
    }

    public static List<ArgDoc> emptyList() {
        return Collections.emptyList();
    }
}
