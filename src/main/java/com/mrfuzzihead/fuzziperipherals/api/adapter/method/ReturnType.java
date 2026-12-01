package com.mrfuzzihead.fuzziperipherals.api.adapter.method;

import java.util.Locale;

/**
 * Script-visible type of a returned value.
 */
public enum ReturnType {

    TABLE,
    NUMBER,
    STRING,
    VOID,
    BOOLEAN,
    OBJECT;

    public String getName() {
        return name().toLowerCase(Locale.ENGLISH);
    }
}
