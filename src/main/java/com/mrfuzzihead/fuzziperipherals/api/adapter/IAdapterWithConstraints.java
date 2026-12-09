package com.mrfuzzihead.fuzziperipherals.api.adapter;

/** Adapter whose applicability depends on the concrete target class. */
public interface IAdapterWithConstraints extends IAdapter {

    boolean canApply(Class<?> target);
}
