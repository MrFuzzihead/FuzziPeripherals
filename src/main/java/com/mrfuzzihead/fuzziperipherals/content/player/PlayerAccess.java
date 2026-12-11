package com.mrfuzzihead.fuzziperipherals.content.player;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.lua.LuaException;

/**
 * Dynamic permission view for one player and one access path. The card is re-read for every operation, so
 * revoking a card or changing its flags takes effect on existing Lua objects.
 */
final class PlayerAccess {

    private final PlayerInterfaceTile tile;
    private final EntityPlayer player;
    private final boolean local;

    PlayerAccess(PlayerInterfaceTile tile, EntityPlayer player, boolean local) {
        this.tile = tile;
        this.player = player;
        this.local = local;
    }

    static PlayerAccess local(PlayerInterfaceTile tile, EntityPlayer player) {
        return new PlayerAccess(tile, player, true);
    }

    static PlayerAccess remote(PlayerInterfaceTile tile, EntityPlayer player) {
        return new PlayerAccess(tile, player, false);
    }

    boolean hasCard() {
        return tile.getCardFor(player) != null;
    }

    void requireRead() throws LuaException {
        requirePresent();
        if (!flag(ItemPermissionCard.TAG_GET_STACKS)) {
            throw new LuaException("This permission card does not allow reading player inventory");
        }
    }

    void requireWithdraw() throws LuaException {
        requirePresent();
        if (!flag(ItemPermissionCard.TAG_WITHDRAW)) {
            throw new LuaException("This permission card does not allow withdrawing from player inventory");
        }
    }

    void requireDeposit() throws LuaException {
        requirePresent();
        if (!flag(ItemPermissionCard.TAG_DEPOSIT)) {
            throw new LuaException("This permission card does not allow depositing into player inventory");
        }
    }

    private void requirePresent() throws LuaException {
        if (local && tile.getStandingPlayer() != player) {
            throw new LuaException("Player is no longer standing on the interface");
        }
    }

    private boolean flag(String key) {
        if (local || !Config.playerInterfaceRequireCard) {
            return true;
        }
        // Multiple cards for one player are a union of grants. The old first-card-wins
        // behavior made GUI slot order determine the effective permission.
        for (int slot = 0; slot < PlayerInterfaceTile.CARD_SLOTS; slot++) {
            ItemStack card = tile.getCard(slot);
            if (card != null && card.getItem() instanceof ItemPermissionCard
                && ItemPermissionCard.isOwner(card, player)
                && ItemPermissionCard.flag(card, key)) {
                return true;
            }
        }
        return false;
    }
}
