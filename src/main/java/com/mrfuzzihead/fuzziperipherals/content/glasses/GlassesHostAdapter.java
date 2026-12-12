package com.mrfuzzihead.fuzziperipherals.content.glasses;

import java.util.ArrayList;
import java.util.List;

import com.mojang.authlib.GameProfile;
import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Optionals;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.TextObject;

/** Debug/computer host adapter. The host interface keeps object and packet code independent of the block. */
@Asynchronous
@PeripheralTypeId("glasses_debug")
@FeatureGroup("fuzziperipherals-glasses")
public final class GlassesHostAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return DisplayHost.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_glasses_host";
    }

    @ScriptCallable(name = "sync", description = "Send the current surface to linked wearers.")
    public void sync(DisplayHost host) {
        host.sync();
    }

    @ScriptCallable(name = "getGuid", description = "Get the terminal GUID.", returnTypes = { ReturnType.STRING })
    public String getGuid(DisplayHost host) {
        return TerminalId.format(host.getTerminalId());
    }

    @ScriptCallable(
        name = "getUsers",
        description = "Get the GameProfiles of players currently wearing this terminal.",
        returnTypes = { ReturnType.TABLE })
    public List<GameProfile> getUsers(DisplayHost host) {
        List<GameProfile> result = new ArrayList<>();
        for (net.minecraft.entity.player.EntityPlayerMP player : host.getUsers()) {
            result.add(player.getGameProfile());
        }
        return result;
    }

    @ScriptCallable(
        name = "getSurface",
        description = "Get the drawable surface for this host.",
        returnTypes = { ReturnType.OBJECT })
    public GlassesSurface getSurface(DisplayHost host) {
        return host.getSurface();
    }

    @ScriptCallable(
        name = "addText",
        description = "Add a text object to the host surface.",
        returnTypes = { ReturnType.OBJECT })
    public TextObject addText(DisplayHost host, @Arg(name = "x", description = "Screen X position") double x,
        @Arg(name = "y", description = "Screen Y position") double y,
        @Arg(name = "text", description = "Text to draw") String text,
        @Optionals @Arg(name = "color", description = "Colour as 0xRRGGBB") Integer color)
        throws dan200.computercraft.api.lua.LuaException {
        return host.getSurface()
            .addText(x, y, text, color);
    }

    @ScriptCallable(name = "clear", description = "Clear the host surface.")
    public void clear(DisplayHost host) {
        host.getSurface()
            .clear();
    }
}
