package com.mrfuzzihead.fuzziperipherals.content.binnie;

import java.util.Map;

import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.content.forestry.ForestryIndividualUtils;
import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadataProvider;

import binnie.Binnie;
import binnie.botany.api.IFlower;
import binnie.botany.core.BotanyCore;
import forestry.api.genetics.IIndividual;

/** Resolves Binnie flowers and other Binnie genetic items that Forestry's registry may not expose. */
public final class BinnieIndividualMetadata implements ItemMetadataProvider {

    @Override
    public void addDetails(ItemStack stack, Map<Object, Object> details) {
        if (stack == null || details.containsKey("individual")) {
            return;
        }
        try {
            IFlower flower = BotanyCore.getFlowerRoot() == null ? null
                : BotanyCore.getFlowerRoot()
                    .getMember(stack);
            if (flower != null) {
                details.put("individual", BinnieFlowerUtils.describe(flower, null));
                return;
            }
            IIndividual individual = Binnie.Genetics == null ? null : Binnie.Genetics.getConversion(stack);
            if (individual != null) {
                details.put("individual", ForestryIndividualUtils.describe(individual));
            }
        } catch (RuntimeException ignored) {
            // Binnie genetics is optional metadata and must not break inventory methods.
        }
    }
}
