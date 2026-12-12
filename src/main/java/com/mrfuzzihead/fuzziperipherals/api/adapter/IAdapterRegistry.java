package com.mrfuzzihead.fuzziperipherals.api.adapter;

/** Source-compatible adapter registry contract. */
public interface IAdapterRegistry<T extends IAdapter> {

    boolean register(T adapter);

    @Deprecated
    void registerInline(Class<?> cls);
}
