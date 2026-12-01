package com.mrfuzzihead.fuzziperipherals.bootstrap;

import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.CoreModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.GenericModule;

/**
 * The built-in module list, in load order.
 */
public final class Modules {

    private Modules() {}

    public static void registerBuiltins() {
        ModuleRegistry.register(new CoreModule());
        ModuleRegistry.register(new GenericModule());
    }
}
