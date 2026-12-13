package com.mrfuzzihead.fuzziperipherals.content.glasses;

import net.minecraft.entity.player.EntityPlayerMP;

import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Optionals;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptObject;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesCaptureConfigMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesNetwork;

import dan200.computercraft.api.lua.LuaException;

/** OPA-shaped capture control. */
@ScriptObject
public final class GlassesCaptureControl {

    private final EntityPlayerMP player;
    private final long terminalId;

    GlassesCaptureControl(EntityPlayerMP player, long terminalId) {
        this.player = player;
        this.terminalId = terminalId;
    }

    @ScriptCallable(name = "stopCapturing", description = "Stop capture on the client.")
    public void stopCapturing() {
        GlassesNetwork.sendCaptureConfig(player, terminalId, GlassesCaptureConfigMessage.STOP, 0, 0);
    }

    @ScriptCallable(name = "setBackground", description = "Set capture background colour.")
    public void setBackground(@Arg(name = "color") int color, @Optionals @Arg(name = "alpha") Integer alpha) {
        int a = alpha == null ? 0x2A : Math.max(0, Math.min(255, alpha));
        GlassesNetwork.sendCaptureConfig(
            player,
            terminalId,
            GlassesCaptureConfigMessage.BACKGROUND,
            (a << 24) | (color & 0xFFFFFF),
            0);
    }

    @ScriptCallable(name = "setKeyRepeat", description = "Enable or disable key repeat.")
    public void setKeyRepeat(@Arg(name = "enabled") boolean enabled) {
        GlassesNetwork
            .sendCaptureConfig(player, terminalId, GlassesCaptureConfigMessage.KEY_REPEAT, enabled ? 1 : 0, 0);
    }

    @ScriptCallable(name = "setDragParameters", description = "Set drag threshold and period.")
    public void setDragParameters(@Arg(name = "threshold") int threshold, @Arg(name = "period") int period)
        throws LuaException {
        if (threshold < 0 || period < 0) {
            throw new LuaException("Drag parameters must be non-negative");
        }
        GlassesNetwork.sendCaptureConfig(player, terminalId, GlassesCaptureConfigMessage.DRAG, threshold, period);
    }

    @ScriptCallable(name = "toggleGuiElements", description = "Show or hide the vanilla HUD during capture.")
    public void toggleGuiElements(@Arg(name = "visible") boolean visible) {
        GlassesNetwork.sendCaptureConfig(player, terminalId, GlassesCaptureConfigMessage.HUD, visible ? 1 : 0, 0);
    }
}
