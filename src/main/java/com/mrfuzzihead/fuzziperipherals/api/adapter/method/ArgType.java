package com.mrfuzzihead.fuzziperipherals.api.adapter.method;

import java.util.Locale;

/**
 * Documentation-level argument type. {@link #AUTO} means "derive from the Java parameter type".
 */
public enum ArgType {

    TABLE,
    NUMBER,
    STRING,
    VOID,
    BOOLEAN,
    OBJECT,
    AUTO {

        @Override
        public String getName() {
            return "<invalid>";
        }
    };

    public String getName() {
        return name().toLowerCase(Locale.ENGLISH);
    }
}
