package com.mrfuzzihead.fuzziperipherals.api.adapter;

/**
 * An adapter for external targets such as tile entities.
 *
 * <p>
 * Methods annotated with {@code @ScriptCallable} are scanned by the adapter engine. The first parameter may be the
 * target instance; the remaining parameters are Lua arguments ({@code @Arg}), optional arguments
 * ({@code @Optionals}) or injected values ({@code @Env}).
 * </p>
 */
public interface IPeripheralAdapter extends IAdapter {
}
