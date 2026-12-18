package com.mrfuzzihead.fuzziperipherals.bootstrap;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppingEvent;

/**
 * Phased, duplicate-safe module registry. Modules are loaded in registration order; a module that returns false from
 * {@link IModule#canLoad()} is recorded as disabled and skipped.
 */
public final class ModuleRegistry {

    private static final Map<String, IModule> MODULES = new LinkedHashMap<>();
    private static final List<IModule> LOADED = new ArrayList<>();
    private static final List<String> DISABLED = new ArrayList<>();
    private static boolean bootstrapped;

    private ModuleRegistry() {}

    /** Register a module. Duplicate ids are rejected loudly. */
    public static synchronized void register(IModule module) {
        if (module == null) {
            throw new IllegalArgumentException("Cannot register a null module");
        }
        String id = module.getId();
        if (id == null || id.trim()
            .isEmpty()) {
            throw new IllegalArgumentException("Module " + module.getClass() + " has no id");
        }
        if (MODULES.putIfAbsent(id, module) != null) {
            throw new IllegalStateException("Duplicate module id '" + id + "'");
        }
    }

    /** Register the built-in module list once. */
    public static synchronized void bootstrap() {
        if (bootstrapped) {
            return;
        }
        bootstrapped = true;
        Modules.registerBuiltins();
    }

    public static synchronized void load(ModulePhase phase, Object event) {
        if (phase == ModulePhase.PRE_INIT) {
            LOADED.clear();
            DISABLED.clear();
            for (IModule module : MODULES.values()) {
                if (module.canLoad()) {
                    LOADED.add(module);
                } else {
                    DISABLED.add(module.getId());
                    FuzziPeripherals.LOG.info("Module '{}' is disabled in this environment", module.getId());
                }
            }
        }

        for (IModule module : LOADED) {
            try {
                switch (phase) {
                    case PRE_INIT:
                        module.preInit((FMLPreInitializationEvent) event);
                        break;
                    case INIT:
                        module.init((FMLInitializationEvent) event);
                        break;
                    case POST_INIT:
                        module.postInit((FMLPostInitializationEvent) event);
                        break;
                    case SERVER_STARTING:
                        module.serverStarting((FMLServerStartingEvent) event);
                        break;
                    case SERVER_STOPPING:
                        module.serverStopping((FMLServerStoppingEvent) event);
                        break;
                    default:
                        throw new IllegalStateException("Unknown phase " + phase);
                }
            } catch (RuntimeException e) {
                FuzziPeripherals.LOG.error("Module '{}' failed during {}", module.getId(), phase, e);
                throw e;
            }
        }
    }

    public static synchronized List<IModule> getLoadedModules() {
        return Collections.unmodifiableList(new ArrayList<>(LOADED));
    }

    public static synchronized Collection<IModule> getModules() {
        return Collections.unmodifiableCollection(MODULES.values());
    }

    public static synchronized List<String> getDisabledModules() {
        return Collections.unmodifiableList(new ArrayList<>(DISABLED));
    }

    public static synchronized boolean isLoaded(String id) {
        for (IModule module : LOADED) {
            if (module.getId()
                .equals(id)) {
                return true;
            }
        }
        return false;
    }

    /** Test hook. */
    public static synchronized void reset() {
        MODULES.clear();
        LOADED.clear();
        DISABLED.clear();
        bootstrapped = false;
    }
}
