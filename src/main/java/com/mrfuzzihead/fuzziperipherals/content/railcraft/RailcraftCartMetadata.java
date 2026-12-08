package com.mrfuzzihead.fuzziperipherals.content.railcraft;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityMinecart;

import com.mojang.authlib.GameProfile;
import com.mrfuzzihead.fuzziperipherals.core.meta.EntityMetadataProvider;

import mods.railcraft.api.carts.CartTools;
import mods.railcraft.api.carts.IEnergyTransfer;
import mods.railcraft.api.carts.IExplosiveCart;
import mods.railcraft.api.carts.ILinkableCart;
import mods.railcraft.api.carts.ILiquidTransfer;
import mods.railcraft.api.carts.IPaintedCart;
import mods.railcraft.api.carts.IRefuelableCart;
import mods.railcraft.api.carts.IRoutableCart;

/** Adds Railcraft cart interfaces to sensor entity tables. */
public final class RailcraftCartMetadata implements EntityMetadataProvider {

    @Override
    public void addDetails(Entity entity, Map<Object, Object> details) {
        if (entity instanceof IEnergyTransfer) {
            IEnergyTransfer cart = (IEnergyTransfer) entity;
            Map<Object, Object> data = new LinkedHashMap<>();
            data.put("capacity", cart.getCapacity());
            data.put("energy", cart.getEnergy());
            data.put("tier", cart.getTier());
            data.put("transferLimit", cart.getTransferLimit());
            data.put("maxPower", cart.getCapacity());
            data.put("currentPower", cart.getEnergy());
            data.put("powerTier", cart.getTier());
            data.put("transferRate", cart.getTransferLimit());
            data.put("canInject", cart.canInjectEnergy());
            data.put("canExtract", cart.canExtractEnergy());
            details.put("energy_cart", data);
        }
        if (entity instanceof IExplosiveCart) {
            IExplosiveCart cart = (IExplosiveCart) entity;
            Map<Object, Object> data = new LinkedHashMap<>();
            data.put("primed", cart.isPrimed());
            data.put("fuse", cart.getFuse());
            data.put("blastRadius", cart.getBlastRadius());
            details.put("explosive_cart", data);
        }
        if (entity instanceof ILinkableCart) {
            ILinkableCart cart = (ILinkableCart) entity;
            Map<Object, Object> data = new LinkedHashMap<>();
            boolean linkable = cart.isLinkable();
            data.put("linkable", linkable);
            data.put("twoLinks", cart.hasTwoLinks());
            if (linkable && entity instanceof EntityMinecart && CartTools.linkageManager != null) {
                data.put("cartsInTrain", CartTools.linkageManager.countCartsInTrain((EntityMinecart) entity));
            }
            details.put("linkable_cart", data);
        }
        if (entity instanceof ILiquidTransfer) {
            Map<Object, Object> data = new LinkedHashMap<>();
            data.put("filling", ((ILiquidTransfer) entity).isFilling());
            data.put("isFilling", ((ILiquidTransfer) entity).isFilling());
            details.put("liquid_cart", data);
        }
        if (entity instanceof IPaintedCart) {
            IPaintedCart cart = (IPaintedCart) entity;
            Map<Object, Object> data = new LinkedHashMap<>();
            data.put("primaryColor", cart.getPrimaryColor() & 0xFF);
            data.put("secondaryColor", cart.getSecondaryColor() & 0xFF);
            details.put("painted_cart", data);
        }
        if (entity instanceof IRefuelableCart) {
            Map<Object, Object> data = new LinkedHashMap<>();
            data.put("needsRefuel", ((IRefuelableCart) entity).needsRefuel());
            details.put("refuelable_cart", data);
        }
        if (entity instanceof IRoutableCart) {
            IRoutableCart cart = (IRoutableCart) entity;
            Map<Object, Object> data = new LinkedHashMap<>();
            data.put("destination", cart.getDestination());
            GameProfile owner = cart.getOwner();
            if (owner != null) {
                data.put("owner", owner.getName());
                if (owner.getId() != null) {
                    data.put(
                        "ownerUUID",
                        owner.getId()
                            .toString());
                }
            }
            details.put("routable_cart", data);
        }
    }
}
