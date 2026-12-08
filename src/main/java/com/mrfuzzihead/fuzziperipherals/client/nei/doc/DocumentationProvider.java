package com.mrfuzzihead.fuzziperipherals.client.nei.doc;

import java.util.List;

import net.minecraft.item.ItemStack;

/** One source of NEI documentation pages for an item or block item. */
public interface DocumentationProvider {

    /** Returns pages in display order, or null when this provider does not know the stack. */
    List<String> getPages(ItemStack stack);
}
