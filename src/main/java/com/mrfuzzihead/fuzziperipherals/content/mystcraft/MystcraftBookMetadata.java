package com.mrfuzzihead.fuzziperipherals.content.mystcraft;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChunkCoordinates;

import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadataProvider;
import com.xcompwiz.mystcraft.api.item.IItemPortalActivator;
import com.xcompwiz.mystcraft.api.linking.ILinkInfo;

/** Linkbook and agebook destination metadata. */
public final class MystcraftBookMetadata implements ItemMetadataProvider {

    @Override
    public void addDetails(ItemStack stack, Map<Object, Object> details) {
        if (!(stack.getItem() instanceof IItemPortalActivator) || MystcraftAccess.linkingApi == null) {
            return;
        }
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            return;
        }
        ILinkInfo link = MystcraftAccess.linkingApi.createLinkInfo(tag);
        if (link == null) {
            return;
        }
        String name = stack.getUnlocalizedName();
        Map<Object, Object> book = new LinkedHashMap<>();
        book.put(
            "type",
            "item.myst.linkbook".equals(name) ? "link" : "item.myst.agebook".equals(name) ? "age" : "unknown");
        book.put("destination", link.getDisplayName());
        book.put("dimension", link.getDimensionUID());
        if (MystcraftAccess.linkPropertiesApi != null) {
            Collection<String> all = MystcraftAccess.linkPropertiesApi.getLinkProperties();
            Collection<String> flags = new LinkedHashSet<>();
            for (String flag : all) {
                if (link.getFlag(flag)) {
                    flags.add(flag);
                }
            }
            book.put("flags", flags);
        }
        ChunkCoordinates spawn = link.getSpawn();
        if (spawn != null) {
            ArrayList<Integer> coords = new ArrayList<>(3);
            coords.add(spawn.posX);
            coords.add(spawn.posY);
            coords.add(spawn.posZ);
            book.put("spawn", coords);
        }
        book.put("spawnYaw", link.getSpawnYaw());
        details.put("myst_book", book);
    }
}
