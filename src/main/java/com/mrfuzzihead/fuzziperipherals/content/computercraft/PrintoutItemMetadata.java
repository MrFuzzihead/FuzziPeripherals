package com.mrfuzzihead.fuzziperipherals.content.computercraft;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadataProvider;

import dan200.computercraft.shared.media.items.ItemPrintout;

/** Printed-page title, page count and text metadata. */
public final class PrintoutItemMetadata implements ItemMetadataProvider {

    @Override
    public void addDetails(ItemStack stack, Map<Object, Object> details) {
        if (!(stack.getItem() instanceof ItemPrintout)) {
            return;
        }
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("title", ItemPrintout.getTitle(stack));
        result.put("pages", ItemPrintout.getPageCount(stack));
        result.put("text", ItemPrintout.getText(stack));
        details.put("printout", result);
    }
}
