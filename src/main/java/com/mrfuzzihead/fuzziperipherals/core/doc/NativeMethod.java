package com.mrfuzzihead.fuzziperipherals.core.doc;

/**
 * One method owned by ComputerCraft rather than by an adapter. These are documented as a fixed native surface so the
 * generated reference can show the full peripheral API without pretending the add-on implements CC's methods.
 */
public final class NativeMethod {

    private final String signature;
    private final String returns;
    private final String description;

    public NativeMethod(String signature, String returns, String description) {
        this.signature = signature;
        this.returns = returns;
        this.description = description;
    }

    public String getSignature() {
        return signature;
    }

    public String getReturns() {
        return returns;
    }

    public String getDescription() {
        return description;
    }
}
