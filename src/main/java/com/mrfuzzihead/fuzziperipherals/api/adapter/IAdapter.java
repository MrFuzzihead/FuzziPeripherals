package com.mrfuzzihead.fuzziperipherals.api.adapter;

/**
 * Base contract for everything that contributes script-visible methods.
 *
 * <p>
 * The names and semantics follow OpenPeripheral's adapter API so that MIT-licensed adapters can be ported
 * mechanically. This is source-level compatibility, not a binary replacement for OpenPeripheral's jar.
 * </p>
 */
public interface IAdapter {

    /**
     * Identifier shown in documentation and in {@code /fuzziperipherals dump}. It must be unique.
     *
     * @return the adapter source id
     */
    String getSourceId();

    /**
     * The class whose instances this adapter can adapt.
     *
     * @return the target class
     */
    Class<?> getTargetClass();
}
