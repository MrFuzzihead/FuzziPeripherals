package com.mrfuzzihead.fuzziperipherals.content.teleporter;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Optionals;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import dan200.computercraft.api.lua.LuaException;

@Asynchronous
@PeripheralTypeId("teleporter")
@FeatureGroup("fuzziperipherals-teleporter")
public final class TeleporterAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileTeleporter.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_teleporter";
    }

    @Override
    public Set<String> getAdditionalTypes() {
        Set<String> types = new LinkedHashSet<>();
        types.add("turtle_teleporter");
        types.add("turtleTeleporter");
        return types;
    }

    @ScriptCallable(
        name = "teleport",
        description = "Teleport the turtle in front of this anchor to a stored link. Defaults to link 1.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean teleport(TileTeleporter tile,
        @Optionals @Arg(name = "link", description = "1-based link number.", isNullable = true) Integer link)
        throws LuaException {
        return teleportTo(tile, link);
    }

    @ScriptCallable(name = "tp", description = "Alias for teleport().", returnTypes = { ReturnType.BOOLEAN })
    public boolean tp(TileTeleporter tile,
        @Optionals @Arg(name = "link", description = "1-based link number.", isNullable = true) Integer link)
        throws LuaException {
        return teleportTo(tile, link);
    }

    @ScriptCallable(
        name = "getLinks",
        description = "Get the stored links as a 1-based table with dim, x, y, z and name.",
        returnTypes = { ReturnType.TABLE })
    public Map<Integer, Map<String, Object>> getLinks(TileTeleporter tile) {
        Map<Integer, Map<String, Object>> result = new LinkedHashMap<>();
        List<TeleporterLink> links = tile.getLinks();
        for (int i = 0; i < links.size(); i++) {
            TeleporterLink link = links.get(i);
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("dim", link.getDimension());
            entry.put("x", link.getX());
            entry.put("y", link.getY());
            entry.put("z", link.getZ());
            entry.put("name", link.getName());
            result.put(i + 1, entry);
        }
        return result;
    }

    @ScriptCallable(
        name = "getLinkCount",
        description = "Get the number of stored links.",
        returnTypes = { ReturnType.NUMBER })
    public int getLinkCount(TileTeleporter tile) {
        return tile.getLinks()
            .size();
    }

    @ScriptCallable(
        name = "getMaxLinks",
        description = "Get the maximum number of links this anchor supports.",
        returnTypes = { ReturnType.NUMBER })
    public int getMaxLinks(TileTeleporter tile) {
        return tile.getMaxLinks();
    }

    @ScriptCallable(
        name = "getTeleportCost",
        description = "Get the fuel cost for a 1-based link, or -1 when the link does not exist.",
        returnTypes = { ReturnType.NUMBER })
    public int getTeleportCost(TileTeleporter tile,
        @Optionals @Arg(name = "link", description = "1-based link number.", isNullable = true) Integer link) {
        return tile.getTeleportCost(linkNumber(link));
    }

    @ScriptCallable(
        name = "canTeleport",
        description = "Whether the turtle in front can currently use a 1-based link.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean canTeleport(TileTeleporter tile,
        @Optionals @Arg(name = "link", description = "1-based link number.", isNullable = true) Integer link) {
        return tile.canTeleport(linkNumber(link));
    }

    @ScriptCallable(name = "renameLink", description = "Rename a 1-based link.", returnTypes = { ReturnType.BOOLEAN })
    public boolean renameLink(TileTeleporter tile, @Arg(name = "link", description = "1-based link number.") int link,
        @Arg(name = "name", description = "New display name.") String name) {
        return tile.renameLink(link - 1, name);
    }

    @ScriptCallable(name = "setName", description = "Alias for renameLink().", returnTypes = { ReturnType.BOOLEAN })
    public boolean setName(TileTeleporter tile, @Arg(name = "link", description = "1-based link number.") int link,
        @Arg(name = "name", description = "New display name.") String name) {
        return tile.renameLink(link - 1, name);
    }

    @ScriptCallable(name = "removeLink", description = "Remove a 1-based link.", returnTypes = { ReturnType.BOOLEAN })
    public boolean removeLink(TileTeleporter tile, @Arg(name = "link", description = "1-based link number.") int link) {
        return tile.removeLink(link - 1);
    }

    private static boolean teleportTo(TileTeleporter tile, Integer link) throws LuaException {
        TileTeleporter.TeleportResult result = tile.teleport(linkNumber(link));
        if (!result.isSuccess()) {
            throw new LuaException(result.getError());
        }
        return true;
    }

    private static int linkNumber(Integer link) {
        return link == null ? 0 : link - 1;
    }
}
