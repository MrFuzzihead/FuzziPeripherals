package com.mrfuzzihead.fuzziperipherals.api.adapter;

import java.util.Collections;
import java.util.Set;

import dan200.computercraft.api.peripheral.IComputerAccess;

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

    /** Extra type names this adapter contributes, such as legacy aliases. */
    default Set<String> getAdditionalTypes() {
        return Collections.emptySet();
    }

    /** Called when the composite peripheral is attached to a computer. */
    default void attach(Object target, IComputerAccess computer) {}

    /** Called when the composite peripheral is detached from a computer. */
    default void detach(Object target, IComputerAccess computer) {}
}
