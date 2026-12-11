package com.mrfuzzihead.fuzziperipherals.content.mystcraft;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Map;

import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadataProvider;

/** Mystcraft linking-panel page flags. */
public final class MystcraftLinkPanelMetadata implements ItemMetadataProvider {

    @Override
    public void addDetails(ItemStack stack, Map<Object, Object> details) {
        if (MystcraftAccess.pageApi == null || !MystcraftAccess.pageApi.hasLinkPanel(stack)) {
            return;
        }
        Collection<String> properties = MystcraftAccess.pageApi.getPageLinkProperties(stack);
        details.put("link_panel", properties == null ? new LinkedHashSet<String>() : new LinkedHashSet<>(properties));
    }
}
