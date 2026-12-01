package com.mrfuzzihead.fuzziperipherals.core.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.ILuaTask;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.MethodResult;

class MainThreadTest {

    @Test
    void executeDelegatesToTheLuaContext() throws Exception {
        ILuaContext context = mock(ILuaContext.class);
        ILuaTask task = mock(ILuaTask.class);
        MethodResult expected = MethodResult.of("ok");
        when(context.executeMainThreadTask(task)).thenReturn(expected);

        assertSame(expected, MainThread.execute(context, task));
        verify(context).executeMainThreadTask(task);
    }

    @Test
    void issueReturnsTheTaskId() throws Exception {
        ILuaContext context = mock(ILuaContext.class);
        ILuaTask task = mock(ILuaTask.class);
        when(context.issueMainThreadTask(task)).thenReturn(7L);

        assertEquals(7L, MainThread.issue(context, task));
        verify(context).issueMainThreadTask(task);
    }

    @Test
    void missingContextFailsWithALuaError() {
        ILuaTask task = mock(ILuaTask.class);
        assertThrows(LuaException.class, () -> MainThread.execute(null, task));
        assertThrows(LuaException.class, () -> MainThread.issue(null, task));
    }
}
