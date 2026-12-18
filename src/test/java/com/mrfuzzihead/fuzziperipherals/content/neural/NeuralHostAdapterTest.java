package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.core.adapter.ComposedAdapter;
import com.mrfuzzihead.fuzziperipherals.core.adapter.MethodComposer;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;

class NeuralHostAdapterTest {

    @BeforeEach
    void cleanState() {
        AdapterRegistry.clear();
        NeuralHosts.clear();
    }

    @AfterEach
    void clearState() {
        AdapterRegistry.clear();
        NeuralHosts.clear();
    }

    @Test
    void adapterComposesFullNeuralContractWithDocs() {
        ComposedAdapter composed = MethodComposer.compose(new NeuralHostAdapter());
        assertEquals("fuzziperipherals_neural_host", composed.getSourceId());
        assertEquals("neural", composed.getType());
        assertEquals(
            13,
            composed.getDocs()
                .size());
        for (String name : new String[] { "getComputerId", "getHostId", "getOwner", "getOwnerId", "getLabel",
            "setLabel", "isWorn", "isBoundToGlasses", "getBoundGlassesTerminal", "getCapabilities", "listModules",
            "hasModule", "getModule" }) {
            assertTrue(
                composed.getDocs()
                    .stream()
                    .anyMatch(doc -> name.equals(doc.getName())),
                "missing neural method " + name);
        }
        assertTrue(
            composed.getDocs()
                .stream()
                .allMatch(
                    doc -> doc.getDescription() != null && !doc.getDescription()
                        .trim()
                        .isEmpty()));
        assertTrue(
            composed.getDocs()
                .stream()
                .filter(doc -> "setLabel".equals(doc.getName()))
                .findFirst()
                .get()
                .getArgs()
                .get(0)
                .getDescription()
                .contains("label"));
    }

    @Test
    void adapterDelegatesEveryMethodToHost() {
        StubHost host = new StubHost();
        NeuralHostAdapter adapter = new NeuralHostAdapter();

        assertEquals(12, adapter.getComputerId(host));
        assertEquals("host-1", adapter.getHostId(host));
        assertEquals("owner-1", adapter.getOwner(host));
        assertEquals("owner-id-1", adapter.getOwnerId(host));
        assertEquals("before", adapter.getLabel(host));
        assertEquals("after", adapter.setLabel(host, "after"));
        assertTrue(adapter.isWorn(host));
        assertTrue(adapter.isBoundToGlasses(host));
        assertEquals("terminal-1", adapter.getBoundGlassesTerminal(host));
        assertEquals(
            "player",
            adapter.getCapabilities(host)
                .get("host"));
        assertEquals(
            Boolean.TRUE,
            adapter.getCapabilities(host)
                .get("modules"));
        assertEquals(Collections.emptyList(), adapter.listModules(host));
        assertFalse(adapter.hasModule(host, "test:module"));
        assertNull(adapter.getModule(host, "test:module"));
        assertNull(adapter.getModule(host, "test:module", null));
    }

    @Test
    void adapterDelegatesModuleMethodsToHost() {
        StubHost host = new StubHost();
        host.modules = Collections.singletonList("fuzziperipherals:test");
        host.moduleObject = new ILuaObject() {

            @Override
            public String[] getMethodNames() {
                return new String[] { "ping" };
            }

            @Override
            public Object[] callMethod(ILuaContext context, int method, Object[] args) {
                return new Object[] { "pong" };
            }
        };
        NeuralHostAdapter adapter = new NeuralHostAdapter();
        assertEquals(host.modules, adapter.listModules(host));
        assertTrue(adapter.hasModule(host, "fuzziperipherals:test"));
        assertFalse(adapter.hasModule(host, "fuzziperipherals:other"));
        IComputerAccess computer = computer(12);
        assertSame(host.moduleObject, adapter.getModule(host, "fuzziperipherals:test", computer));
        assertSame(host.moduleObject, adapter.getModule(host, "fuzziperipherals:test"));
    }

    @Test
    void moduleMethodsKeepFixedAdapterMethodList() {
        ComposedAdapter composed = MethodComposer.compose(new NeuralHostAdapter());
        List<String> first = java.util.Arrays.asList(
            composed.getMethods()
                .getNames());
        assertEquals(13, first.size());
        assertTrue(first.contains("listModules"));
        assertTrue(first.contains("hasModule"));
        assertTrue(first.contains("getModule"));
    }

    @Test
    void factoryPublishesNeuralGlobalAndInertApiWhenNoHostIsRegistered() throws Exception {
        NeuralComputerApiFactory factory = new NeuralComputerApiFactory();
        assertArrayEquals(new String[] { NeuralComputerApiFactory.API_NAME }, factory.getNames());
        assertEquals("neural", NeuralComputerApiFactory.API_NAME);

        IComputerAccess computer = computer(12);
        NeuralComputerApi api = new NeuralComputerApi(computer);
        assertArrayEquals(new String[0], api.getMethodNames());
        assertThrows(LuaException.class, () -> api.callMethod(mock(ILuaContext.class), 0, new Object[0]));
        api.startup();
        assertTrue(api.isStarted());
        api.shutdown();
        assertFalse(api.isStarted());
    }

    @Test
    void apiExposesAdapterBackedMethodsForRegisteredHost() {
        AdapterRegistry.register(new NeuralHostAdapter());
        NeuralHosts.register(12, new StubHost());
        NeuralComputerApi api = new NeuralComputerApi(computer(12));

        for (String method : new String[] { "getComputerId", "getHostId", "getOwner", "getOwnerId", "getLabel",
            "setLabel", "isWorn", "isBoundToGlasses", "getBoundGlassesTerminal", "getCapabilities", "listModules",
            "hasModule", "getModule" }) {
            assertTrue(
                Arrays.asList(api.getMethodNames())
                    .contains(method),
                "missing neural API method " + method);
        }
    }

    @Test
    void hostRegistryValidatesAndCleansUp() {
        StubHost host = new StubHost();
        NeuralHosts.register(5, host);
        assertEquals(1, NeuralHosts.size());
        assertEquals(host, NeuralHosts.get(5));
        assertEquals(null, NeuralHosts.get(0));
        NeuralHosts.unregister(5);
        assertEquals(0, NeuralHosts.size());
        assertThrows(IllegalArgumentException.class, () -> NeuralHosts.register(0, host));
        assertThrows(IllegalArgumentException.class, () -> NeuralHosts.register(6, null));
    }

    private static IComputerAccess computer(int id) {
        IComputerAccess computer = mock(IComputerAccess.class);
        when(computer.getID()).thenReturn(id);
        return computer;
    }

    private static final class StubHost implements NeuralHost {

        private String label = "before";
        private List<String> modules = Collections.emptyList();
        private ILuaObject moduleObject;

        @Override
        public int getComputerId() {
            return 12;
        }

        @Override
        public String getHostId() {
            return "host-1";
        }

        @Override
        public String getOwner() {
            return "owner-1";
        }

        @Override
        public String getOwnerId() {
            return "owner-id-1";
        }

        @Override
        public String getLabel() {
            return label;
        }

        @Override
        public String setLabel(String value) {
            label = value;
            return label;
        }

        @Override
        public boolean isWorn() {
            return true;
        }

        @Override
        public boolean isBoundToGlasses() {
            return true;
        }

        @Override
        public String getBoundGlassesTerminal() {
            return "terminal-1";
        }

        @Override
        public List<String> listModules() {
            return modules;
        }

        @Override
        public boolean hasModule(String moduleId) {
            return moduleId != null && modules.contains(moduleId) && moduleObject != null;
        }

        @Override
        public ILuaObject getModule(String moduleId, IComputerAccess computer) {
            return hasModule(moduleId) ? moduleObject : null;
        }

        @Override
        public Map<String, Object> getCapabilities() {
            Map<String, Object> capabilities = new LinkedHashMap<>();
            capabilities.put("host", "player");
            capabilities.put("computer", true);
            capabilities.put("glasses", true);
            capabilities.put("modules", true);
            return capabilities;
        }
    }
}
