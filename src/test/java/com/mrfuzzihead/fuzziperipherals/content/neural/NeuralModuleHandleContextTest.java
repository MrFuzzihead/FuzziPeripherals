package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;

class NeuralModuleHandleContextTest {

    @Test
    void nullPeripheralHandleHasEmptyMethodsAndStaleReasonWithoutSuffix() {
        NeuralModuleHandle handle = new NeuralModuleHandle("test:null", null);

        assertArrayEquals(new String[0], handle.getMethodNames());
        assertTrue(handle.isActive());
        handle.attachComputer(mock(IComputerAccess.class));
        handle.invalidate(null);
        assertFalse(handle.isActive());
        LuaException error = assertThrows(LuaException.class, () -> handle.callMethod(null, 0, new Object[0]));
        assertTrue(
            error.getMessage()
                .contains("test:null"));
        assertFalse(
            error.getMessage()
                .contains("("));
    }

    @Test
    void callMethodHandlesRawArraysMethodResultsAndScalars() throws Exception {
        NeuralModuleHandle arrayHandle = new NeuralModuleHandle(
            "test:array",
            new StubPeripheral(new Object[] { "a", 2 }));
        assertArrayEquals(new String[] { "one" }, arrayHandle.getMethodNames());
        Object[] arrayResult = arrayHandle.callMethod(mock(ILuaContext.class), 0, null);
        assertEquals(2, arrayResult.length);
        assertEquals("a", arrayResult[0]);
        assertEquals(2, arrayResult[1]);

        MethodResult pending = MethodResult.of("pending");
        NeuralModuleHandle methodResultHandle = new NeuralModuleHandle("test:method", new StubPeripheral(pending));
        Object[] methodResult = methodResultHandle.callMethod(mock(ILuaContext.class), 0, new Object[0]);
        assertEquals(1, methodResult.length);
        assertEquals(pending, methodResult[0]);

        NeuralModuleHandle scalarHandle = new NeuralModuleHandle("test:scalar", new StubPeripheral("value"));
        Object[] scalarResult = scalarHandle.callMethod(mock(ILuaContext.class), 0, new Object[0]);
        assertEquals(1, scalarResult.length);
        assertEquals("value", scalarResult[0]);

        assertThrows(LuaException.class, () -> scalarHandle.callMethod(mock(ILuaContext.class), -1, new Object[0]));
        assertThrows(LuaException.class, () -> scalarHandle.callMethod(mock(ILuaContext.class), 1, new Object[0]));
    }

    @Test
    void handleInvalidationIsIdempotentAndKeepsFixedMethodSnapshot() {
        StubPeripheral peripheral = new StubPeripheral(new Object[] { "ok" });
        NeuralModuleHandle handle = new NeuralModuleHandle("test:fixed", peripheral);
        String[] first = handle.getMethodNames();
        first[0] = "mutated";
        assertArrayEquals(new String[] { "one" }, handle.getMethodNames());

        handle.invalidate(NeuralModuleInvalidationReason.REMOVED);
        handle.invalidate(NeuralModuleInvalidationReason.UNWORN);
        handle.attachComputer(mock(IComputerAccess.class));
        LuaException error = assertThrows(LuaException.class, () -> handle.callMethod(null, 0, new Object[0]));
        assertTrue(
            error.getMessage()
                .contains("removed"));
        assertEquals(0, peripheral.calls);
    }

    @Test
    void inactiveContextRefusesAllOperations() {
        ActiveNeuralModuleContext context = new ActiveNeuralModuleContext(
            null,
            mock(World.class),
            null,
            null,
            "test:inactive",
            null);

        assertFalse(context.isActive());
        assertNull(context.getHost());
        assertNull(context.getOwnerId());
        assertNull(context.getOwner());
        assertNull(context.getWorld());
        assertNull(context.getComputer());
        assertNull(context.getData());
        assertFalse(context.setData(new NBTTagCompound()));
        assertEquals("test:inactive", context.getModuleId());
        assertTrue(context.getMaxDataBytes() > 0);
    }

    @Test
    void liveContextPersistsDataAndClearsOnInvalidate() {
        NeuralHost host = mock(NeuralHost.class);
        when(host.getOwnerId()).thenReturn("owner-id");
        when(host.getOwner()).thenReturn("Owner");
        World world = mock(World.class);
        ItemStack stack = new ItemStack(new ItemNeuralInterface());
        assertTrue(NeuralModuleStorage.install(stack, "test:context", null, null));
        int[] changes = new int[1];
        ActiveNeuralModuleContext context = new ActiveNeuralModuleContext(
            host,
            world,
            null,
            stack,
            "test:context",
            () -> changes[0]++);

        assertTrue(context.isActive());
        assertEquals(host, context.getHost());
        assertEquals("owner-id", context.getOwnerId());
        assertEquals("Owner", context.getOwner());
        assertEquals(world, context.getWorld());
        assertNull(context.getComputer());
        assertEquals(Config.neuralMaxModuleDataBytes, context.getMaxDataBytes());
        assertNull(context.getData());

        NBTTagCompound data = new NBTTagCompound();
        data.setString("value", "stored");
        assertTrue(context.setData(data));
        assertEquals(1, changes[0]);
        assertEquals(
            "stored",
            context.getData()
                .getString("value"));
        assertTrue(context.setData(null));
        assertNull(context.getData());
        assertEquals(2, changes[0]);

        ItemStack replacement = new ItemStack(new ItemNeuralInterface());
        assertTrue(NeuralModuleStorage.install(replacement, "test:context", null, null));
        context.updateItemStack(replacement);
        context.updateItemStack(null);
        data.setString("value", "replacement");
        assertTrue(context.setData(data));
        assertEquals(
            "replacement",
            NeuralModuleStorage.getData(replacement, "test:context")
                .getString("value"));

        context.invalidate();
        assertFalse(context.isActive());
        assertNull(context.getHost());
        assertNull(context.getWorld());
        assertNull(context.getComputer());
        assertNull(context.getOwner());
        assertNull(context.getOwnerId());
        assertNull(context.getData());
        assertFalse(context.setData(data));
        context.updateItemStack(stack);
        assertFalse(context.isActive());
    }

    @Test
    void contextListenerAndNullListenerAreHandledSafely() {
        NeuralHost host = mock(NeuralHost.class);
        ItemStack stack = new ItemStack(new ItemNeuralInterface());
        assertTrue(NeuralModuleStorage.install(stack, "test:listener", null, null));
        ActiveNeuralModuleContext failingListener = new ActiveNeuralModuleContext(
            host,
            mock(World.class),
            null,
            stack,
            "test:listener",
            () -> { throw new IllegalStateException("listener failed"); });
        NBTTagCompound data = new NBTTagCompound();
        data.setString("value", "safe");
        assertTrue(failingListener.setData(data));
        assertEquals(
            "safe",
            NeuralModuleStorage.getData(stack, "test:listener")
                .getString("value"));

        ActiveNeuralModuleContext nullListener = new ActiveNeuralModuleContext(
            host,
            null,
            null,
            stack,
            "test:listener",
            null);
        assertNotNull(nullListener.getHost());
        assertTrue(nullListener.setData(null));
        assertNull(NeuralModuleStorage.getData(stack, "test:listener"));
    }

    private static final class StubPeripheral implements IPeripheral {

        private final Object result;
        private int calls;

        private StubPeripheral(Object result) {
            this.result = result;
        }

        @Override
        public String getType() {
            return "test_module";
        }

        @Override
        public String[] getMethodNames() {
            return new String[] { "one" };
        }

        @Override
        public Object[] callMethod(IComputerAccess computer, ILuaContext context, int method, Object[] arguments)
            throws LuaException {
            calls++;
            return result instanceof Object[] ? (Object[]) result : new Object[] { result };
        }

        @Override
        public Object callMethodResult(IComputerAccess computer, ILuaContext context, int method, Object[] arguments)
            throws LuaException, InterruptedException {
            calls++;
            return result;
        }

        @Override
        public void attach(IComputerAccess computer) {}

        @Override
        public void detach(IComputerAccess computer) {}

        @Override
        public boolean equals(IPeripheral other) {
            return other == this;
        }
    }

    @Test
    void contextHostStubIsUnusedByDefaultMethods() {
        NeuralHost host = new NeuralHost() {

            @Override
            public int getComputerId() {
                return 1;
            }

            @Override
            public String getHostId() {
                return "host";
            }

            @Override
            public String getOwner() {
                return "owner";
            }

            @Override
            public String getOwnerId() {
                return "owner-id";
            }

            @Override
            public String getLabel() {
                return null;
            }

            @Override
            public String setLabel(String label) {
                return label;
            }

            @Override
            public boolean isWorn() {
                return false;
            }

            @Override
            public boolean isBoundToGlasses() {
                return false;
            }

            @Override
            public String getBoundGlassesTerminal() {
                return null;
            }

            @Override
            public Map<String, Object> getCapabilities() {
                return java.util.Collections.emptyMap();
            }
        };
        assertFalse(host.hasModule("test:missing"));
        assertTrue(
            host.listModules()
                .isEmpty());
        assertNull(host.getModule("test:missing"));
    }
}
