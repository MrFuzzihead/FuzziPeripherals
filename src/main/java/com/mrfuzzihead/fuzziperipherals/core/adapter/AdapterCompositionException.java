package com.mrfuzzihead.fuzziperipherals.core.adapter;

/**
 * Thrown when an adapter cannot be registered or composed. This is a programming error, not a Lua error, so it is
 * raised at startup rather than swallowed.
 */
public class AdapterCompositionException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public AdapterCompositionException(String message) {
        super(message);
    }

    public AdapterCompositionException(String message, Throwable cause) {
        super(message, cause);
    }
}
