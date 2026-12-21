package com.mrfuzzihead.fuzziperipherals.core.docs;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.io.IOException;

import org.junit.jupiter.api.Test;

import dan200.computercraft.api.filesystem.IMount;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;

/** Coverage for the per-computer {@code /fuzzip} mount factory and lifecycle API. */
class FuzzipMountApiTest {

    @Test
    void factoryCreatesMountApiWithNoGlobalNameAndMountsOnStartup() {
        FuzzipMountFactory factory = new FuzzipMountFactory();
        assertArrayEquals(new String[0], factory.getNames());

        IComputerAccess computer = mock(IComputerAccess.class);
        FuzzipMountApi api = (FuzzipMountApi) factory.create(computer);
        assertNotNull(api);
        assertArrayEquals(new String[0], api.getMethodNames());
        api.advance(0.05D);

        api.startup();
        verify(computer).mount(eq(FuzzipMountApi.MOUNT_NAME), any(IMount.class), eq(FuzzipMountApi.MOUNT_NAME));
        api.shutdown();
        verify(computer).unmount(FuzzipMountApi.MOUNT_NAME);
    }

    @Test
    void startupAndShutdownIgnoreMissingMountAndComputerErrors() {
        IComputerAccess computer = mock(IComputerAccess.class);
        doThrow(new RuntimeException("already mounted")).when(computer)
            .mount(eq(FuzzipMountApi.MOUNT_NAME), any(IMount.class), eq(FuzzipMountApi.MOUNT_NAME));
        doThrow(new RuntimeException("not mounted")).when(computer)
            .unmount(FuzzipMountApi.MOUNT_NAME);
        FuzzipMountApi api = new FuzzipMountApi(computer, mock(IMount.class));

        assertDoesNotThrow(api::startup);
        assertDoesNotThrow(api::shutdown);

        FuzzipMountApi noMount = new FuzzipMountApi(computer, null);
        assertDoesNotThrow(noMount::startup);
        assertDoesNotThrow(noMount::shutdown);
    }

    @Test
    void mountApiRejectsCallMethodAndReportsUnreadableEntries() throws Exception {
        FuzzipMountApi api = new FuzzipMountApi(mock(IComputerAccess.class), new FuzzipResourceMount());
        assertThrows(LuaException.class, () -> api.callMethod(null, 0, new Object[0]));

        FuzzipResourceMount mount = new FuzzipResourceMount();
        assertTrue(mount.getSize("missing") == 0L);
        assertThrows(IOException.class, () -> mount.openForRead("missing"));
        assertTrue(mount.exists("examples/neural.lua"));
        assertTrue(mount.exists("examples/neural_modules.lua"));
        assertTrue(mount.exists("examples/neural_control.lua"));
        assertTrue(mount.exists("examples/neural_bay.lua"));
        assertTrue(mount.exists("examples/neural_mob.lua"));
        assertTrue(mount.exists("examples/neural_glasses.lua"));
    }
}
