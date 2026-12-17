package com.mrfuzzihead.fuzziperipherals.api.glasses;

import dan200.computercraft.api.lua.LuaException;

/**
 * A glasses host owned by a Pocket Computer.
 *
 * <p>
 * This is deliberately narrower than {@link DisplayHost}: only a Pocket Computer exposes the player-local binding
 * calls. The hidden debug host and the fixed-Computer host do not implement this interface, so the surface, message,
 * HUD and capture methods stay the shared {@link DisplayHost} contract.
 * </p>
 *
 * <p>
 * All inventory and NBT work happens on the main server thread through the asynchronous adapter dispatch; the
 * implementation resolves the holder by pocket computer id and never keys by item-stack identity.
 * </p>
 */
public interface PocketGlassesHost extends DisplayHost {

    /**
     * Bind the holder's worn glasses, or a deterministic carried glasses stack, to this pocket computer.
     *
     * @return the preserved terminal id
     * @throws LuaException when there is no unambiguous holder or the holder carries no glasses
     */
    long bind() throws LuaException;

    /**
     * Clear this pocket computer's binding from the holder's glasses, preserving the terminal id.
     *
     * @return {@code true} when at least one binding was cleared
     * @throws LuaException when there is no unambiguous holder
     */
    boolean unbind() throws LuaException;

    /** @return whether the holder has glasses bound to this pocket computer */
    boolean isBound();
}
