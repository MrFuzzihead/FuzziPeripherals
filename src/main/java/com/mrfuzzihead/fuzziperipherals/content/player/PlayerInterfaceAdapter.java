package com.mrfuzzihead.fuzziperipherals.content.player;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.util.ForgeDirection;

import com.mojang.authlib.GameProfile;
import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Optionals;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;

@Asynchronous
@PeripheralTypeId("player_interface")
@FeatureGroup("fuzziperipherals-player-interface")
public final class PlayerInterfaceAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return PlayerInterfaceTile.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_player_interface";
    }

    @Override
    public Set<String> getAdditionalTypes() {
        Set<String> types = new LinkedHashSet<>();
        types.add("player_inventory");
        types.add("pim");
        return types;
    }

    @Override
    public void attach(Object target, IComputerAccess computer) {
        if (target instanceof PlayerInterfaceTile) {
            ((PlayerInterfaceTile) target).attach(computer);
        }
    }

    @Override
    public void detach(Object target, IComputerAccess computer) {
        if (target instanceof PlayerInterfaceTile) {
            ((PlayerInterfaceTile) target).detach(computer);
        }
    }

    @ScriptCallable(
        name = "getPlayerInv",
        description = "Open the main inventory of an online player with a valid card, or the standing player when omitted.",
        returnTypes = { ReturnType.OBJECT })
    public ILuaObject getPlayerInv(PlayerInterfaceTile tile,
        @Optionals @Arg(
            name = "player",
            description = "Online player name; omit for the standing player.",
            isNullable = true) String name)
        throws LuaException {
        EntityPlayer player = resolve(tile, name);
        PlayerAccess access = accessFor(tile, player, name == null);
        return new PlayerInventoryLuaObject(
            tile,
            new PlayerMainInventory(player),
            access,
            PlayerInventoryLuaObject.Scope.MAIN);
    }

    @ScriptCallable(
        name = "getPlayerEquipment",
        description = "Open the armour and held-item scope of a player. Scoped operations enforce the card flags.",
        returnTypes = { ReturnType.OBJECT })
    public ILuaObject getPlayerEquipment(PlayerInterfaceTile tile,
        @Optionals @Arg(
            name = "player",
            description = "Online player name; omit for the standing player.",
            isNullable = true) String name)
        throws LuaException {
        EntityPlayer player = resolve(tile, name);
        PlayerAccess access = accessFor(tile, player, name == null);
        return new PlayerInventoryLuaObject(
            tile,
            new PlayerEquipmentInventory(player),
            access,
            PlayerInventoryLuaObject.Scope.EQUIPMENT);
    }

    @ScriptCallable(
        name = "getPlayerBaubles",
        description = "Open a player's Baubles-Expanded slots. Requires Baubles; scoped operations enforce the card flags.",
        returnTypes = { ReturnType.OBJECT })
    public ILuaObject getPlayerBaubles(PlayerInterfaceTile tile,
        @Optionals @Arg(
            name = "player",
            description = "Online player name; omit for the standing player.",
            isNullable = true) String name)
        throws LuaException {
        if (!BaublesCompat.isLoaded()) {
            throw new LuaException("Baubles is not installed");
        }
        EntityPlayer player = resolve(tile, name);
        PlayerAccess access = accessFor(tile, player, name == null);
        IInventory inventory = BaublesCompat.getInventory(player);
        if (inventory == null) {
            throw new LuaException("Baubles inventory is unavailable for this player");
        }
        return new PlayerInventoryLuaObject(tile, inventory, access, PlayerInventoryLuaObject.Scope.BAUBLES);
    }

    @ScriptCallable(
        name = "getPlayerEnder",
        description = "Open a player's ender chest inventory. Scoped operations enforce the card flags.",
        returnTypes = { ReturnType.OBJECT })
    public ILuaObject getPlayerEnder(PlayerInterfaceTile tile,
        @Optionals @Arg(
            name = "player",
            description = "Online player name; omit for the standing player.",
            isNullable = true) String name)
        throws LuaException {
        EntityPlayer player = resolve(tile, name);
        PlayerAccess access = accessFor(tile, player, name == null);
        return new PlayerInventoryLuaObject(
            tile,
            player.getInventoryEnderChest(),
            access,
            PlayerInventoryLuaObject.Scope.ENDER);
    }

    @ScriptCallable(
        name = "getPlayerNames",
        description = "List all online player names. Use a player sensor for range-aware detection.",
        returnTypes = { ReturnType.TABLE })
    public List<String> getPlayerNames(PlayerInterfaceTile tile) {
        List<String> names = new ArrayList<>();
        MinecraftServer server = MinecraftServer.getServer();
        if (server != null) {
            for (Object object : server.getConfigurationManager().playerEntityList) {
                if (object instanceof EntityPlayer) {
                    names.add(((EntityPlayer) object).getCommandSenderName());
                }
            }
        }
        return names;
    }

    @ScriptCallable(
        name = "hasPermission",
        description = "Whether this interface contains a permission card for an online player.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean hasPermission(PlayerInterfaceTile tile,
        @Arg(name = "player", description = "Online player name.") String name) throws LuaException {
        EntityPlayer player = findOnline(name);
        return tile.getCardFor(player) != null;
    }

    @ScriptCallable(
        name = "getStandingPlayer",
        description = "The player standing on this interface, as a table with name and uuid, or nil.",
        returnTypes = { ReturnType.TABLE })
    public Map<String, Object> getStandingPlayer(PlayerInterfaceTile tile) {
        EntityPlayer player = tile.getStandingPlayer();
        if (player == null) {
            return null;
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("name", player.getCommandSenderName());
        GameProfile profile = player.getGameProfile();
        result.put(
            "uuid",
            profile == null || profile.getId() == null ? null
                : profile.getId()
                    .toString());
        return result;
    }

    @ScriptCallable(
        name = "setInputSide",
        description = "Set the side used as the deposit source. Directions are north/south/east/west/up/down.",
        returnTypes = {})
    public void setInputSide(PlayerInterfaceTile tile,
        @Arg(name = "side", description = "Direction.") ForgeDirection side) {
        if (side == null) {
            throw new IllegalArgumentException("side cannot be nil");
        }
        tile.setInputSide(side);
    }

    @ScriptCallable(
        name = "setOutputSide",
        description = "Set the side used as the withdrawal destination.",
        returnTypes = {})
    public void setOutputSide(PlayerInterfaceTile tile,
        @Arg(name = "side", description = "Direction.") ForgeDirection side) {
        if (side == null) {
            throw new IllegalArgumentException("side cannot be nil");
        }
        tile.setOutputSide(side);
    }

    @ScriptCallable(
        name = "getInputSide",
        description = "The configured input side, or nil.",
        returnTypes = { ReturnType.STRING })
    public String getInputSide(PlayerInterfaceTile tile) {
        return sideName(tile.getInputSide());
    }

    @ScriptCallable(
        name = "getOutputSide",
        description = "The configured output side, or nil.",
        returnTypes = { ReturnType.STRING })
    public String getOutputSide(PlayerInterfaceTile tile) {
        return sideName(tile.getOutputSide());
    }

    private static EntityPlayer resolve(PlayerInterfaceTile tile, String name) throws LuaException {
        if (name == null) {
            if (!Config.playerInterfaceLocalAccess) {
                throw new LuaException("Local player-interface access is disabled");
            }
            EntityPlayer standing = tile.getStandingPlayer();
            if (standing == null) {
                throw new LuaException("No player is standing on the interface");
            }
            return standing;
        }
        return findOnline(name);
    }

    private static EntityPlayer findOnline(String name) throws LuaException {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) {
            throw new LuaException("No server is running");
        }
        for (Object object : server.getConfigurationManager().playerEntityList) {
            if (object instanceof EntityPlayer
                && name.equalsIgnoreCase(((EntityPlayer) object).getCommandSenderName())) {
                return (EntityPlayer) object;
            }
        }
        throw new LuaException("Player '" + name + "' is not online");
    }

    private static PlayerAccess accessFor(PlayerInterfaceTile tile, EntityPlayer player, boolean local)
        throws LuaException {
        PlayerAccess access = local ? PlayerAccess.local(tile, player) : PlayerAccess.remote(tile, player);
        if (!local && Config.playerInterfaceRequireCard && !access.hasCard()) {
            throw new LuaException("No permission card for player '" + player.getCommandSenderName() + "'");
        }
        return access;
    }

    private static String sideName(ForgeDirection side) {
        return side == null ? null
            : side.name()
                .toLowerCase(Locale.ENGLISH);
    }
}
