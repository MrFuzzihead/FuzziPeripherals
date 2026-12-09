package com.mrfuzzihead.fuzziperipherals.api.helpers;

import com.mrfuzzihead.fuzziperipherals.api.adapter.method.IMultiReturn;

/** Convenience factory for multi-value adapter results. */
public final class MultiReturn {

    private MultiReturn() {}

    public static IMultiReturn wrap(Object... values) {
        return () -> values == null ? new Object[0] : values;
    }
}
