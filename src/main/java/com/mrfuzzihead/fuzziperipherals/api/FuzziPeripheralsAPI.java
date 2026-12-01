package com.mrfuzzihead.fuzziperipherals.api;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

/**
 * Public entry points that other mods and the game test use. Everything here is API: keep it small and stable.
 */
public final class FuzziPeripheralsAPI {

    private FuzziPeripheralsAPI() {}

    /**
     * Register an adapter. The source id must be unique; duplicate ids and duplicate method names are rejected
     * loudly at registration rather than silently dropping a method.
     */
    public static void registerAdapter(IPeripheralAdapter adapter) {
        AdapterRegistry.register(adapter);
    }

    /** Number of registered adapters, for diagnostics. */
    public static int getAdapterCount() {
        return AdapterRegistry.getRegisteredAdapters()
            .size();
    }
}
