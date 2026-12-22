package com.mrfuzzihead.fuzziperipherals.core.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFurnace;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IAdapterWithConstraints;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;
import com.mrfuzzihead.fuzziperipherals.core.generic.FurnaceAdapter;
import com.mrfuzzihead.fuzziperipherals.core.generic.InventoryAdapter;

import dan200.computercraft.api.peripheral.IPeripheral;

class AdapterRegistryTest {

    public static class BaseTile extends TileEntity {
    }

    public static final class ChildTile extends BaseTile {
    }

    @PeripheralTypeId("base")
    public static final class BaseAdapter implements IPeripheralAdapter {

        @Override
        public Class<?> getTargetClass() {
            return BaseTile.class;
        }

        @Override
        public String getSourceId() {
            return "base";
        }

        @ScriptCallable
        public String ping(BaseTile tile) {
            return "pong";
        }
    }

    @PeripheralTypeId("constrained")
    public static final class ConstrainedAdapter implements IPeripheralAdapter, IAdapterWithConstraints {

        @Override
        public Class<?> getTargetClass() {
            return BaseTile.class;
        }

        @Override
        public String getSourceId() {
            return "constrained";
        }

        @Override
        public boolean canApply(Class<?> target) {
            return target == ChildTile.class;
        }

        @ScriptCallable
        public String ping(BaseTile tile) {
            return "pong";
        }
    }

    @BeforeEach
    void reset() {
        AdapterRegistry.clear();
    }

    @Test
    void resolvesAdaptersForSubclasses() {
        AdapterRegistry.register(new BaseAdapter());
        List<ComposedAdapter> adapters = AdapterRegistry.adaptersFor(ChildTile.class);
        assertEquals(1, adapters.size());
        assertEquals(
            "base",
            adapters.get(0)
                .getSourceId());
    }

    @Test
    void modulesForReturnsOneAdapterModule() {
        AdapterRegistry.register(new BaseAdapter());
        List<IPeripheral> modules = AdapterRegistry.modulesFor(new ChildTile(), 2);
        assertEquals(1, modules.size());
        assertEquals(
            "base",
            modules.get(0)
                .getType());
        assertTrue(
            java.util.Arrays.asList(
                modules.get(0)
                    .getMethodNames())
                .contains("ping"));
    }

    @Test
    void blacklistedTargetsHaveNoAdapters() {
        AdapterRegistry.register(new BaseAdapter());
        AdapterBlacklist.reload(new String[] { BaseTile.class.getName() });
        try {
            assertTrue(
                AdapterRegistry.adaptersFor(BaseTile.class)
                    .isEmpty());
            assertTrue(
                AdapterRegistry.modulesFor(new BaseTile(), 0)
                    .isEmpty());
        } finally {
            AdapterBlacklist.clear();
        }
    }

    @Test
    void constraintsFilterAdaptersForTheConcreteClass() {
        AdapterRegistry.register(new ConstrainedAdapter());
        assertEquals(
            1,
            AdapterRegistry.adaptersFor(ChildTile.class)
                .size());
        assertTrue(
            AdapterRegistry.adaptersFor(BaseTile.class)
                .isEmpty());
    }

    @Test
    void unregisterRemovesAdapterAndClearsResolutionCache() {
        AdapterRegistry.register(new BaseAdapter());
        assertTrue(AdapterRegistry.isRegistered("base"));
        assertEquals(
            1,
            AdapterRegistry.adaptersFor(ChildTile.class)
                .size());

        assertTrue(AdapterRegistry.unregister("base"));
        assertTrue(!AdapterRegistry.isRegistered("base"));
        assertTrue(
            AdapterRegistry.adaptersFor(ChildTile.class)
                .isEmpty());
        assertTrue(!AdapterRegistry.unregister("base"));
        assertTrue(!AdapterRegistry.unregister(null));
    }

    @Test
    void unknownTargetHasNoModules() {
        AdapterRegistry.register(new BaseAdapter());
        assertTrue(
            AdapterRegistry.modulesFor(new TileEntity() {}, 0)
                .isEmpty());
    }

    @Test
    void duplicateSourceIdIsRejected() {
        AdapterRegistry.register(new BaseAdapter());
        assertThrows(AdapterCompositionException.class, () -> AdapterRegistry.register(new BaseAdapter()));
    }

    @Test
    void registeredAdaptersAreVisible() {
        AdapterRegistry.register(new BaseAdapter());
        assertEquals(
            1,
            AdapterRegistry.getRegisteredAdapters()
                .size());
        assertEquals(Collections.singleton(BaseTile.class), AdapterRegistry.getTargetClasses());
    }

    @Test
    void exactAndInterfaceAdaptersAreBothResolvedInSpecificityOrder() {
        AdapterRegistry.register(new FurnaceAdapter());
        AdapterRegistry.register(new InventoryAdapter());

        List<ComposedAdapter> adapters = AdapterRegistry.adaptersFor(TileEntityFurnace.class);
        assertEquals(2, adapters.size());
        assertEquals(
            "fuzziperipherals_generic_machine_vanilla",
            adapters.get(0)
                .getSourceId());
        assertEquals(
            "fuzziperipherals_generic_inventory",
            adapters.get(1)
                .getSourceId());

        List<IPeripheral> modules = AdapterRegistry.modulesFor(new TileEntityFurnace(), 0);
        assertEquals(2, modules.size());
        assertEquals(
            "machine",
            modules.get(0)
                .getType());
        assertEquals(
            "inventory",
            modules.get(1)
                .getType());
        assertTrue(
            modules.get(1)
                .getMethodNames().length == 0);
    }

}
