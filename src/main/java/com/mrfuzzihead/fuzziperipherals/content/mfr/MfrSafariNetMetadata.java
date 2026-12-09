package com.mrfuzzihead.fuzziperipherals.content.mfr;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.Constants;

import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadataProvider;

import powercrystals.minefactoryreloaded.item.ItemSafariNet;

/** MFR Safari Net type and captured entity metadata. */
public final class MfrSafariNetMetadata implements ItemMetadataProvider {

    @Override
    public void addDetails(ItemStack stack, Map<Object, Object> details) {
        Item item = stack.getItem();
        if (!(item instanceof ItemSafariNet)) {
            return;
        }
        String name = item.getUnlocalizedName();
        String type = name.endsWith("reusable") ? "reusable"
            : name.endsWith("singleuse") ? "single_use" : name.endsWith("jailer") ? "jailer" : "unknown";
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("type", type);
        NBTTagCompound tag = stack.getTagCompound();
        if (tag != null) {
            if (tag.getBoolean("hide")) {
                result.put("captured", "?");
            } else if (tag.hasKey("id", Constants.NBT.TAG_STRING)) {
                result.put("captured", tag.getString("id"));
            }
        }
        details.put("safari_net", result);
    }
}
