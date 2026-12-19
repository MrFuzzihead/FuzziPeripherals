package com.mrfuzzihead.fuzziperipherals.content.binding;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import com.mrfuzzihead.fuzziperipherals.network.binding.BindingNetwork;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Server-side right-click dispatcher for bindable held items. Client-side prediction is handled by the item callbacks
 * so the client still sends the block-placement packet to the server; this listener only commits on the server.
 */
public final class HeldBindingEvents {

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event == null || event.entityPlayer == null || event.world == null) {
            return;
        }
        if (event.world.isRemote) {
            if (event.action == PlayerInteractEvent.Action.RIGHT_CLICK_AIR
                && HeldBindings.shouldRequestWornPair(event.entityPlayer)) {
                BindingNetwork.sendWornBindingRequest();
            }
            return;
        }
        EntityPlayer player = event.entityPlayer;
        if (event.action == PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK) {
            if (HeldBindings.tryBindBlockFromHands(player, event.world, event.x, event.y, event.z)) {
                consume(event);
                return;
            }
            if (HeldBindings.tryPair(player, event.world)) {
                consume(event);
            }
            return;
        }
        if (event.action == PlayerInteractEvent.Action.RIGHT_CLICK_AIR && HeldBindings.tryPair(player, event.world)) {
            consume(event);
        }
    }

    private static void consume(PlayerInteractEvent event) {
        if (event.isCancelable()) {
            event.setCanceled(true);
        } else {
            // Raw/untransformed unit-test events may not have Forge's cancelable patch applied.
            event.useBlock = Event.Result.DENY;
            event.useItem = Event.Result.DENY;
        }
    }
}
