package com.mrfuzzihead.fuzziperipherals.content.railcraft;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import com.mojang.authlib.GameProfile;
import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadataProvider;

import mods.railcraft.common.items.ItemTicket;
import mods.railcraft.common.items.ItemTicketGold;

/** Adds routing-ticket owner and destination details. */
public final class RailcraftTicketMetadata implements ItemMetadataProvider {

    @Override
    public void addDetails(ItemStack stack, Map<Object, Object> details) {
        Item item = stack.getItem();
        if (!(item instanceof ItemTicket)) {
            return;
        }
        Map<Object, Object> ticket = new LinkedHashMap<>();
        ticket.put("golden", item instanceof ItemTicketGold);
        String destination = ItemTicket.getDestination(stack);
        ticket.put("destination", destination);
        ticket.put("dest", destination);
        NBTTagCompound tag = stack.getTagCompound();
        if (tag != null && tag.hasKey("owner")) {
            GameProfile owner = ItemTicket.getOwner(stack);
            if (owner != null && owner.getName() != null) {
                ticket.put("owner", owner.getName());
                if (owner.getId() != null) {
                    ticket.put(
                        "ownerUUID",
                        owner.getId()
                            .toString());
                }
            }
        }
        details.put("rail-ticket", ticket);
    }
}
