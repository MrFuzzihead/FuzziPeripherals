package com.mrfuzzihead.fuzziperipherals.content.rack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;

class PeripheralRackTest {

    @Test
    void adapterListsAndWrapsModules() throws Exception {
        TilePeripheralRack rack = mock(TilePeripheralRack.class);
        IPeripheral sample = mock(IPeripheral.class);
        when(sample.getType()).thenReturn("sample");
        RackModule module = RackModule.forTest(sample);
        when(rack.getSizeInventory()).thenReturn(2);
        when(rack.getModule(0)).thenReturn(module);
        PeripheralRackAdapter adapter = new PeripheralRackAdapter();
        List<Map<Object, Object>> listed = adapter.list(rack);
        assertEquals(1, listed.size());
        assertEquals(
            "sample",
            listed.get(0)
                .get("type"));
        assertEquals(
            1,
            listed.get(0)
                .get("index"));

        IComputerAccess computer = mock(IComputerAccess.class);
        Object wrapped = adapter.wrap(rack, computer, 1);
        assertTrue(wrapped instanceof RackPeripheralObject);
        assertThrows(LuaException.class, () -> adapter.wrap(rack, computer, 3));
        assertThrows(LuaException.class, () -> adapter.wrap(rack, computer, "missing"));
    }

    @Test
    void wrapperDelegatesPeripheralCalls() throws Exception {
        IPeripheral peripheral = mock(IPeripheral.class);
        when(peripheral.getMethodNames()).thenReturn(new String[] { "ping" });
        when(peripheral.callMethod(null, null, 0, new Object[0])).thenReturn(new Object[] { "pong" });
        RackModule module = RackModule.forTest(peripheral);
        RackPeripheralObject object = new RackPeripheralObject(module, null);
        assertEquals("pong", object.callMethod(null, 0, new Object[0])[0]);
    }

    @Test
    void removingModuleDetachesWrappersAndRejectsStaleCalls() throws Exception {
        IPeripheral peripheral = mock(IPeripheral.class);
        when(peripheral.getMethodNames()).thenReturn(new String[] { "ping" });
        RackModule module = RackModule.forTest(peripheral);
        IComputerAccess computer = mock(IComputerAccess.class);
        RackPeripheralObject object = new RackPeripheralObject(module, computer);

        verify(peripheral).attach(computer);

        module.invalidate();

        verify(peripheral).detach(computer);
        assertThrows(LuaException.class, () -> object.callMethod(null, 0, new Object[0]));
    }

    @Test
    void invalidModuleCreationIsRejected() {
        assertNull(RackModule.create(null, null, 0, 0, 0));
        assertNull(RackModule.forTest(null));
    }
}
