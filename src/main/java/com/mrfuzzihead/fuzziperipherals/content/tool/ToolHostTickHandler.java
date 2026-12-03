package com.mrfuzzihead.fuzziperipherals.content.tool;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import dan200.computercraft.core.lua.lib.DelayedTasks;

/**
 * Drives ComputerCraft's delayed-task queue for the manipulator's {@code use(duration)} wait.
 *
 * <p>
 * The 3.4.0 fork exposes {@code DelayedTasks.update()} but does not call it from a server tick.
 * Without this tick, a {@code MethodResult} that waits for {@code cctweaks_task} never receives its
 * completion event, so a Lua call that passed a duration appeared to hang forever.
 * </p>
 */
public final class ToolHostTickHandler {

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            DelayedTasks.update();
        }
    }
}
