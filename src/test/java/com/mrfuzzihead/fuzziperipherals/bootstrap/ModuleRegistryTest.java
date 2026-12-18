package com.mrfuzzihead.fuzziperipherals.bootstrap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ModuleRegistryTest {

    private static final class TestModule implements IModule {

        private final String id;
        private final boolean loadable;
        private int preInits;
        private int serverStoppings;

        private TestModule(String id, boolean loadable) {
            this.id = id;
            this.loadable = loadable;
        }

        @Override
        public String getId() {
            return id;
        }

        @Override
        public boolean canLoad() {
            return loadable;
        }

        @Override
        public void preInit(cpw.mods.fml.common.event.FMLPreInitializationEvent event) {
            preInits++;
        }

        @Override
        public void serverStopping(cpw.mods.fml.common.event.FMLServerStoppingEvent event) {
            serverStoppings++;
        }
    }

    @BeforeEach
    void reset() {
        ModuleRegistry.reset();
    }

    @Test
    void loadsModulesInRegistrationOrder() {
        TestModule first = new TestModule("first", true);
        TestModule second = new TestModule("second", true);
        ModuleRegistry.register(first);
        ModuleRegistry.register(second);

        ModuleRegistry.load(ModulePhase.PRE_INIT, null);
        assertEquals(
            2,
            ModuleRegistry.getLoadedModules()
                .size());
        assertEquals(1, first.preInits);
        assertEquals(1, second.preInits);
        assertTrue(ModuleRegistry.isLoaded("first"));
    }

    @Test
    void disabledModulesAreReportedButNotRun() {
        TestModule disabled = new TestModule("disabled", false);
        ModuleRegistry.register(disabled);
        ModuleRegistry.load(ModulePhase.PRE_INIT, null);
        assertFalse(ModuleRegistry.isLoaded("disabled"));
        assertEquals(
            1,
            ModuleRegistry.getDisabledModules()
                .size());
        assertEquals(0, disabled.preInits);
    }

    @Test
    void serverStoppingRunsOnlyForLoadedModules() {
        TestModule loaded = new TestModule("loaded", true);
        TestModule disabled = new TestModule("disabled", false);
        ModuleRegistry.register(loaded);
        ModuleRegistry.register(disabled);
        ModuleRegistry.load(ModulePhase.PRE_INIT, null);

        ModuleRegistry.load(ModulePhase.SERVER_STOPPING, null);

        assertEquals(1, loaded.serverStoppings);
        assertEquals(0, disabled.serverStoppings);
    }

    @Test
    void duplicateIdsAreRejected() {
        ModuleRegistry.register(new TestModule("same", true));
        assertThrows(IllegalStateException.class, () -> ModuleRegistry.register(new TestModule("same", true)));
    }

}
