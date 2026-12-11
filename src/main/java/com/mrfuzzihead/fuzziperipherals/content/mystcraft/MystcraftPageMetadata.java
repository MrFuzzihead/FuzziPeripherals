package com.mrfuzzihead.fuzziperipherals.content.mystcraft;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadataProvider;
import com.xcompwiz.mystcraft.api.symbol.IAgeSymbol;

/** Mystcraft symbol page metadata. */
public final class MystcraftPageMetadata implements ItemMetadataProvider {

    @Override
    public void addDetails(ItemStack stack, Map<Object, Object> details) {
        if (MystcraftAccess.pageApi == null) {
            return;
        }
        String id = MystcraftAccess.pageApi.getPageSymbol(stack);
        if (id == null) {
            return;
        }
        Map<Object, Object> symbol = new LinkedHashMap<>();
        symbol.put("id", id);
        if (MystcraftAccess.symbolApi != null) {
            IAgeSymbol ageSymbol = MystcraftAccess.symbolApi.getSymbol(id);
            if (ageSymbol != null) {
                symbol.put("name", ageSymbol.displayName());
                symbol.put("poem", ageSymbol.getPoem());
            }
        }
        details.put("symbol", symbol);
    }
}
