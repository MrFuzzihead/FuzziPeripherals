package com.mrfuzzihead.fuzziperipherals.content.binnie;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadataProvider;

import binnie.core.genetics.Gene;
import binnie.genetics.api.IGene;
import binnie.genetics.api.IItemChargable;
import binnie.genetics.api.IItemSerum;

/** Read-only gene/serum metadata for Binnie genetics items. */
public final class BinnieGeneMetadata implements ItemMetadataProvider {

    @Override
    public void addDetails(ItemStack stack, Map<Object, Object> details) {
        Item item = stack.getItem();
        if (!(item instanceof IItemSerum)) {
            return;
        }
        try {
            IItemSerum serum = (IItemSerum) item;
            IGene[] genes = serum.getGenes(stack);
            List<Map<Object, Object>> entries = new ArrayList<>();
            if (genes != null) {
                for (IGene gene : genes) {
                    if (gene != null) {
                        entries.add(describe(gene));
                    }
                }
            }
            Map<Object, Object> data = new LinkedHashMap<>();
            data.put("genes", entries);
            if (item instanceof IItemChargable) {
                data.put("charges", ((IItemChargable) item).getCharges(stack));
            }
            details.put("serum", data);
        } catch (RuntimeException ignored) {
            // A malformed gene or serum must not break inventory metadata.
        }
    }

    private static Map<Object, Object> describe(IGene gene) {
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put(
            "chromosome",
            gene.getChromosome() == null ? ""
                : gene.getChromosome()
                    .getName());
        result.put("name", gene.getName());
        result.put(
            "allele",
            gene.getAllele() == null ? ""
                : gene.getAllele()
                    .getName());
        result.put(
            "alleleUID",
            gene.getAllele() == null ? ""
                : gene.getAllele()
                    .getUID());
        result.put(
            "root",
            gene.getSpeciesRoot() == null ? ""
                : gene.getSpeciesRoot()
                    .getUID());
        result.put("corrupted", gene instanceof Gene && ((Gene) gene).isCorrupted());
        return result;
    }
}
