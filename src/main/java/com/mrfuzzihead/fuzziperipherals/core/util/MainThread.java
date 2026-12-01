package com.mrfuzzihead.fuzziperipherals.core.util;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.ILuaTask;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.MethodResult;

/**
 * The one place the adapter engine hands work to the server thread.
 *
 * <p>
 * A peripheral method runs on the computer thread. Reading or mutating the world must happen on the main thread, so a
 * world-touching method goes through {@link #execute} and returns the resulting {@link MethodResult} to the Lua
 * bridge. {@link #issue} is the fire-and-forget form for effects that need no return value.
 * </p>
 *
 * <p>
 * Never use {@code Thread.sleep} or a blocking wait here: the computer thread runs the task that would deliver the
 * completion event, so blocking it deadlocks the computer.
 * </p>
 */
public final class MainThread {

    private MainThread() {}

    /**
     * Queue a task on the server thread and suspend the calling Lua coroutine until it finishes.
     */
    public static MethodResult execute(ILuaContext context, ILuaTask task) throws LuaException {
        if (context == null) {
            throw new LuaException("No Lua context: a main-thread task cannot be queued");
        }
        return context.executeMainThreadTask(task);
    }

    /**
     * Queue a task on the server thread without waiting for its result.
     *
     * @return the task id carried by the completion event
     */
    public static long issue(ILuaContext context, ILuaTask task) throws LuaException {
        if (context == null) {
            throw new LuaException("No Lua context: a main-thread task cannot be queued");
        }
        return context.issueMainThreadTask(task);
    }
}
