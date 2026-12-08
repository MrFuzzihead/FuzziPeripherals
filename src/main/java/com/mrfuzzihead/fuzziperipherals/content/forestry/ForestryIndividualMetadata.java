package com.mrfuzzihead.fuzziperipherals.content.forestry;

import java.util.Map;

import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadataProvider;

import forestry.api.genetics.AlleleManager;
import forestry.api.genetics.IIndividual;

/** OpenPeripheral-compatible individual metadata for bee, tree and butterfly items. */
public final class ForestryIndividualMetadata implements ItemMetadataProvider {

    @Override
    public void addDetails(ItemStack stack, Map<Object, Object> details) {
        if (AlleleManager.alleleRegistry == null) {
            return;
        }
        try {
            if (!AlleleManager.alleleRegistry.isIndividual(stack)) {
                return;
            }
            IIndividual individual = AlleleManager.alleleRegistry.getIndividual(stack);
            if (individual != null) {
                details.put("individual", ForestryIndividualUtils.describe(individual));
            }
        } catch (RuntimeException ignored) {
            // A malformed or partially loaded individual must not break inventory metadata.
        }
    }
}
