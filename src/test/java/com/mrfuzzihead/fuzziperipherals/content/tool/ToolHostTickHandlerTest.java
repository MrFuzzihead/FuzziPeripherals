package com.mrfuzzihead.fuzziperipherals.content.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import cpw.mods.fml.common.gameevent.TickEvent;
import dan200.computercraft.api.lua.ILuaTask;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.core.lua.lib.DelayedTasks;
import dan200.computercraft.core.lua.lib.LuaEnvironment;

class ToolHostTickHandlerTest {

    private final ToolHostTickHandler handler = new ToolHostTickHandler();

    @BeforeEach
    @AfterEach
    void resetDelayedTasks() {
        DelayedTasks.reset();
    }

    @Test
    void serverTickEndDrivesDelayedTasks() throws Exception {
        IComputerAccess access = mock(IComputerAccess.class);
        AtomicInteger runs = new AtomicInteger();
        ILuaTask task = () -> {
            runs.incrementAndGet();
            return null;
        };
        LuaEnvironment.instance.issueTask(access, task, 1);

        handler.onServerTick(new TickEvent.ServerTickEvent(TickEvent.Phase.START));
        assertEquals(0, runs.get());
        verify(access, never()).queueEvent(any(String.class), any(Object[].class));

        handler.onServerTick(new TickEvent.ServerTickEvent(TickEvent.Phase.END));
        assertEquals(0, runs.get());

        handler.onServerTick(new TickEvent.ServerTickEvent(TickEvent.Phase.END));
        assertEquals(1, runs.get());
        verify(access).queueEvent(eq("cctweaks_task"), any(Object[].class));
    }
}
