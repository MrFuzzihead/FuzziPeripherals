package com.mrfuzzihead.fuzziperipherals.content.glasses;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayerMP;

import com.mojang.authlib.GameProfile;
import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Optionals;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesMessage;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.TextObject;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.peripheral.IComputerAccess;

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
        return TerminalId.format(host.resolveTerminalId());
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

    @Override
    public void attach(Object target, IComputerAccess computer) {
        if (target instanceof DisplayHost) {
            ((DisplayHost) target).addComputer(computer);
        }
    }

    @Override
    public void detach(Object target, IComputerAccess computer) {
        if (target instanceof DisplayHost) {
            ((DisplayHost) target).removeComputer(computer);
        }
    }

    @ScriptCallable(
        name = "getSurface",
        description = "Get the global drawable surface for this host.",
        returnTypes = { ReturnType.OBJECT })
    public GlassesSurface getSurface(DisplayHost host) {
        return host.getGlobalSurface();
    }

    @ScriptCallable(
        name = "getGlobalSurface",
        description = "Get the global drawable surface for this host.",
        returnTypes = { ReturnType.OBJECT })
    public GlassesSurface getGlobalSurface(DisplayHost host) {
        return host.getGlobalSurface();
    }

    @ScriptCallable(
        name = "getPrivateSurface",
        description = "Get the private surface for a linked player.",
        returnTypes = { ReturnType.OBJECT })
    public GlassesSurface getPrivateSurface(DisplayHost host,
        @Arg(name = "player", description = "Online player name") String playerName) throws LuaException {
        EntityPlayerMP player = findUser(host, playerName);
        return host.getPrivateSurface(player);
    }

    @ScriptCallable(
        name = "getSurfaceByName",
        description = "Get the private surface for a linked player.",
        returnTypes = { ReturnType.OBJECT })
    public GlassesSurface getSurfaceByName(DisplayHost host,
        @Arg(name = "player", description = "Online player name") String playerName) throws LuaException {
        return getPrivateSurface(host, playerName);
    }

    @ScriptCallable(
        name = "getResolution",
        description = "Get the cached client GUI resolution.",
        returnTypes = { ReturnType.TABLE })
    public java.util.Map<Object, Object> getResolution(DisplayHost host,
        @Arg(name = "player", description = "Online player name") String playerName) throws LuaException {
        EntityPlayerMP player = findUser(host, playerName);
        int[] resolution = GlassesResolutionCache.get(player, host.getTerminalId());
        if (resolution == null) {
            GlassesResolutionCache.request(host, player);
            return null;
        }
        return resolutionTable(resolution[0], resolution[1]);
    }

    @Asynchronous(false)
    @ScriptCallable(
        name = "waitForResolution",
        description = "Wait for the client's GUI resolution.",
        returnTypes = { ReturnType.TABLE })
    public MethodResult waitForResolution(DisplayHost host,
        @Arg(name = "player", description = "Online player name") String playerName) throws LuaException {
        // This method runs on the computer worker thread, so use the host's latest server-resolved user list and
        // queue the network request for the server tick instead of scanning players or sending a packet here.
        EntityPlayerMP player = findResolvedUser(host, playerName);
        int[] resolution = GlassesResolutionCache.get(player, host.getTerminalId());
        if (resolution != null) {
            return MethodResult.of(resolutionTable(resolution[0], resolution[1]));
        }
        final long terminalId = host.getTerminalId();
        final String uuid = player.getUniqueID()
            .toString();
        final String terminal = TerminalId.format(terminalId);
        GlassesResolutionCache.requestLater(host, player);
        return MethodResult.pullEvent(event -> {
            if (event == null || event.length < 6 || !"glasses_resolution".equals(event[0])) {
                return null;
            }
            if (!terminal.equals(event[1]) || !uuid.equals(event[3])) {
                return null;
            }
            if (!(event[4] instanceof Number) || !(event[5] instanceof Number)) {
                return null;
            }
            return MethodResult.of(resolutionTable(((Number) event[4]).intValue(), ((Number) event[5]).intValue()));
        });
    }

    private static java.util.Map<Object, Object> resolutionTable(int width, int height) {
        java.util.Map<Object, Object> result = new java.util.LinkedHashMap<>();
        result.put("width", width);
        result.put("height", height);
        return result;
    }

    private static EntityPlayerMP findUser(DisplayHost host, String playerName) throws LuaException {
        if (playerName != null) {
            List<EntityPlayerMP> users = host.getUsers();
            for (EntityPlayerMP player : GlassesWearers.online()) {
                if (playerName.equals(player.getCommandSenderName()) && users.contains(player)) {
                    return player;
                }
            }
        }
        throw new LuaException("Player is not linked to this terminal: " + playerName);
    }

    private static EntityPlayerMP findResolvedUser(DisplayHost host, String playerName) throws LuaException {
        if (playerName != null) {
            for (EntityPlayerMP player : host.getUsers()) {
                if (playerName.equals(player.getCommandSenderName())) {
                    return player;
                }
            }
        }
        throw new LuaException("Player is not linked to this terminal: " + playerName);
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

    @ScriptCallable(
        name = "getCaptureControl",
        description = "Get capture control for a linked player.",
        returnTypes = { ReturnType.OBJECT })
    public GlassesCaptureControl getCaptureControl(DisplayHost host,
        @Arg(name = "player", description = "Online player name") String playerName) throws LuaException {
        EntityPlayerMP player = findUser(host, playerName);
        return new GlassesCaptureControl(player, host.getTerminalId());
    }

    @ScriptCallable(name = "clear", description = "Clear the host surface.")
    public void clear(DisplayHost host) {
        host.getSurface()
            .clear();
    }

    @ScriptCallable(
        name = "addMessage",
        description = "Add a passive HUD message. Returns the message id.",
        returnTypes = { ReturnType.NUMBER })
    public int addMessage(DisplayHost host, @Arg(name = "text", description = "Message text") String text,
        @Optionals @Arg(name = "color", description = "Color as 0xRRGGBB") Integer color,
        @Optionals @Arg(name = "alpha", description = "Opacity from 0 to 1") Double alpha) throws LuaException {
        if (text == null || text.isEmpty()) {
            throw new LuaException("Message text must not be empty");
        }
        int maxLength = Math.max(1, Config.glassesMaxMessageLength);
        if (text.codePointCount(0, text.length()) > maxLength) {
            throw new LuaException("Message text exceeds the maximum length of " + maxLength + " characters");
        }
        float opacity = alpha == null ? 1.0F : (float) Math.max(0.0D, Math.min(1.0D, alpha));
        int id = host.addMessage(text, color == null ? 0xFFFFFF : color, opacity);
        if (id <= 0) {
            throw new LuaException("This host does not accept passive messages");
        }
        return id;
    }

    @ScriptCallable(
        name = "getMessages",
        description = "Get the queued passive HUD messages.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getMessages(DisplayHost host) {
        List<Map<Object, Object>> result = new ArrayList<>();
        for (GlassesMessage message : host.getMessages()) {
            Map<Object, Object> table = new LinkedHashMap<>();
            table.put("id", message.id);
            table.put("text", message.text);
            table.put("color", message.color);
            table.put("alpha", message.alpha);
            table.put("createdTick", message.createdTick);
            result.add(table);
        }
        return result;
    }

    @ScriptCallable(name = "clearMessages", description = "Clear the queued passive HUD messages.")
    public void clearMessages(DisplayHost host) {
        host.clearMessages();
    }

    @ScriptCallable(name = "setHudBackground", description = "Set the passive HUD background color.")
    public void setHudBackground(DisplayHost host, @Arg(name = "color", description = "Color as 0xRRGGBB") int color,
        @Optionals @Arg(name = "alpha", description = "Opacity from 0 to 1") Double alpha) {
        float opacity = alpha == null ? 1.0F : (float) Math.max(0.0D, Math.min(1.0D, alpha));
        host.setHudBackground(color, opacity);
    }

    @ScriptCallable(name = "setHudVisible", description = "Show or hide the passive HUD background.")
    public void setHudVisible(DisplayHost host,
        @Arg(name = "visible", description = "Whether the passive HUD background is visible") boolean visible) {
        host.setHudVisible(visible);
    }
}
