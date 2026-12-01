package com.mrfuzzihead.fuzziperipherals.core.doc;

import java.util.Collections;
import java.util.List;

/**
 * One ComputerCraft native peripheral type and its fixed method surface.
 */
public final class NativeSurface {

    private final String type;
    private final String owner;
    private final String description;
    private final List<NativeMethod> methods;

    public NativeSurface(String type, String owner, String description, List<NativeMethod> methods) {
        this.type = type;
        this.owner = owner;
        this.description = description;
        this.methods = Collections.unmodifiableList(methods);
    }

    public String getType() {
        return type;
    }

    public String getOwner() {
        return owner;
    }

    public String getDescription() {
        return description;
    }

    public List<NativeMethod> getMethods() {
        return methods;
    }
}
