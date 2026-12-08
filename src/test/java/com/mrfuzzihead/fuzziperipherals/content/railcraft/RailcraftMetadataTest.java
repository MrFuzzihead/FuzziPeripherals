package com.mrfuzzihead.fuzziperipherals.content.railcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import com.mojang.authlib.GameProfile;

import mods.railcraft.api.carts.IEnergyTransfer;
import mods.railcraft.api.carts.IExplosiveCart;
import mods.railcraft.api.carts.IRoutableCart;
import mods.railcraft.api.fuel.FuelManager;
import mods.railcraft.common.items.ItemTicketGold;

class RailcraftMetadataTest {

    @Test
    void energyAndExplosiveCartDetailsAreAdded() {
        EntityMinecart minecart = Mockito.mock(
            EntityMinecart.class,
            Mockito.withSettings()
                .extraInterfaces(IEnergyTransfer.class, IExplosiveCart.class));
        IEnergyTransfer energy = (IEnergyTransfer) minecart;
        IExplosiveCart explosive = (IExplosiveCart) minecart;
        when(energy.getCapacity()).thenReturn(1000);
        when(energy.getEnergy()).thenReturn(250.0D);
        when(energy.getTier()).thenReturn(2);
        when(energy.getTransferLimit()).thenReturn(64);
        when(energy.canInjectEnergy()).thenReturn(true);
        when(explosive.isPrimed()).thenReturn(true);
        when(explosive.getFuse()).thenReturn(20);

        Map<Object, Object> details = new LinkedHashMap<>();
        new RailcraftCartMetadata().addDetails(minecart, details);

        @SuppressWarnings("unchecked")
        Map<Object, Object> energyData = (Map<Object, Object>) details.get("energy_cart");
        @SuppressWarnings("unchecked")
        Map<Object, Object> explosiveData = (Map<Object, Object>) details.get("explosive_cart");
        assertEquals(1000, energyData.get("capacity"));
        assertEquals(250.0D, energyData.get("energy"));
        assertEquals(1000, energyData.get("maxPower"));
        assertEquals(250.0D, energyData.get("currentPower"));
        assertEquals(Boolean.TRUE, energyData.get("canInject"));
        assertEquals(Boolean.TRUE, explosiveData.get("primed"));
        assertEquals(20, explosiveData.get("fuse"));
    }

    @Test
    void routableCartIncludesDestinationAndOwner() {
        Entity entity = Mockito.mock(
            Entity.class,
            Mockito.withSettings()
                .extraInterfaces(IRoutableCart.class));
        IRoutableCart cart = (IRoutableCart) entity;
        GameProfile owner = new GameProfile(UUID.randomUUID(), "Engineer");
        when(cart.getDestination()).thenReturn("Home");
        when(cart.getOwner()).thenReturn(owner);

        Map<Object, Object> details = new LinkedHashMap<>();
        new RailcraftCartMetadata().addDetails(entity, details);

        @SuppressWarnings("unchecked")
        Map<Object, Object> data = (Map<Object, Object>) details.get("routable_cart");
        assertEquals("Home", data.get("destination"));
        assertEquals("Engineer", data.get("owner"));
        assertEquals(
            owner.getId()
                .toString(),
            data.get("ownerUUID"));
    }

    @Test
    void ticketMetadataReadsDestinationAndGoldenFlag() {
        ItemStack stack = new ItemStack(new ItemTicketGold());
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("dest", "Spawn");
        stack.setTagCompound(tag);

        Map<Object, Object> details = new LinkedHashMap<>();
        new RailcraftTicketMetadata().addDetails(stack, details);

        @SuppressWarnings("unchecked")
        Map<Object, Object> data = (Map<Object, Object>) details.get("rail-ticket");
        assertEquals(Boolean.TRUE, data.get("golden"));
        assertEquals("Spawn", data.get("destination"));
        assertEquals("Spawn", data.get("dest"));
    }

    @Test
    void fluidBoilerFuelValueIsExposed() {
        Fluid fluid = new Fluid("steam");
        FuelManager.boilerFuel.put(fluid, 1000);

        Map<Object, Object> data = RailcraftFuelMetadata.fluidFuel(fluid, 500);
        assertEquals(1000, data.get("perBucket"));
        assertEquals(1000, data.get("per_bucket"));
        assertEquals(500.0F, data.get("total"));
    }
}
