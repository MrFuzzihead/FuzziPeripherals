package com.mrfuzzihead.fuzziperipherals.content.computercraft;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadataProvider;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.media.IMedia;

/** Disk and other media metadata. */
public final class MediaItemMetadata implements ItemMetadataProvider {

    @Override
    public void addDetails(ItemStack stack, Map<Object, Object> details) {
        Item item = stack.getItem();
        IMedia media = item instanceof IMedia ? (IMedia) item : ComputerCraft.getMedia(stack);
        if (media == null) {
            return;
        }
        Map<Object, Object> result = new LinkedHashMap<>();
        String label = media.getLabel(stack);
        if (label != null) {
            result.put("label", label);
        }
        String record = media.getAudioRecordName(stack);
        if (record != null) {
            result.put("record", record);
        }
        details.put("disk", result);
    }
}
