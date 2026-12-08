package com.mrfuzzihead.fuzziperipherals.content.forestry;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import net.minecraft.item.ItemStack;

import forestry.api.apiculture.IBee;
import forestry.api.arboriculture.IAlleleGrowth;
import forestry.api.arboriculture.ITree;
import forestry.api.genetics.AlleleManager;
import forestry.api.genetics.IAllele;
import forestry.api.genetics.IAlleleArea;
import forestry.api.genetics.IAlleleBoolean;
import forestry.api.genetics.IAlleleFloat;
import forestry.api.genetics.IAlleleInteger;
import forestry.api.genetics.IAllelePlantType;
import forestry.api.genetics.IAlleleSpecies;
import forestry.api.genetics.IChromosomeType;
import forestry.api.genetics.IGenome;
import forestry.api.genetics.IIndividual;
import forestry.api.genetics.IIndividualLiving;
import forestry.api.lepidopterology.IButterfly;

/** Converts Forestry individuals and genomes into stable Lua-friendly tables without mutating them. */
public final class ForestryIndividualUtils {

    private ForestryIndividualUtils() {}

    static IIndividual getIndividual(ItemStack stack) {
        if (stack == null || AlleleManager.alleleRegistry == null) {
            return null;
        }
        try {
            return AlleleManager.alleleRegistry.getIndividual(stack);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    public static Map<Object, Object> describe(IIndividual individual) {
        Map<Object, Object> result = new LinkedHashMap<>();
        if (individual == null) {
            return result;
        }
        result.put("displayName", individual.getDisplayName());
        result.put("ident", individual.getIdent());
        boolean analyzed = individual.isAnalyzed();
        result.put("isAnalyzed", analyzed);
        result.put("isSecret", individual.isSecret());
        result.put("hasEffect", individual.hasEffect());

        if (individual instanceof IIndividualLiving) {
            IIndividualLiving living = (IIndividualLiving) individual;
            result.put("health", living.getHealth());
            result.put("maxHealth", living.getMaxHealth());
            result.put("isAlive", living.isAlive());
        }

        if (individual instanceof IBee) {
            IBee bee = (IBee) individual;
            result.put("type", "bee");
            result.put("canSpawn", bee.canSpawn());
            result.put("generation", bee.getGeneration());
            result.put("isNatural", bee.isNatural());
        } else if (individual instanceof IButterfly) {
            IButterfly butterfly = (IButterfly) individual;
            result.put("type", "butterfly");
            result.put("size", butterfly.getSize());
        } else if (individual instanceof ITree) {
            ITree tree = (ITree) individual;
            result.put("type", "tree");
            result.put(
                "plantType",
                tree.getPlantTypes() == null ? ""
                    : tree.getPlantTypes()
                        .toString());
        }

        if (analyzed && individual.getGenome() != null) {
            result.put("active", genome(individual.getGenome(), true));
            result.put("inactive", genome(individual.getGenome(), false));
        }
        return result;
    }

    private static Map<Object, Object> genome(IGenome genome, boolean active) {
        Map<Object, Object> result = new LinkedHashMap<>();
        IChromosomeType[] karyotype = genome.getSpeciesRoot() == null ? null
            : genome.getSpeciesRoot()
                .getKaryotype();
        if (karyotype == null) {
            return result;
        }
        for (IChromosomeType chromosome : karyotype) {
            if (chromosome == null) {
                continue;
            }
            IAllele allele = active ? genome.getActiveAllele(chromosome) : genome.getInactiveAllele(chromosome);
            result.put(camel(chromosome.getName()), convertAllele(allele));
        }
        return result;
    }

    private static Object convertAllele(IAllele allele) {
        if (allele == null) {
            return "missing";
        }
        if (allele instanceof IAlleleSpecies) {
            IAlleleSpecies species = (IAlleleSpecies) allele;
            Map<Object, Object> result = new LinkedHashMap<>();
            result.put("authority", species.getAuthority());
            result.put("binomialName", species.getBinomial());
            result.put("complexity", species.getComplexity());
            result.put("humidity", species.getHumidity());
            result.put("name", species.getName());
            result.put("temperature", species.getTemperature());
            return result;
        }
        if (allele instanceof IAlleleFloat) {
            return ((IAlleleFloat) allele).getValue();
        }
        if (allele instanceof IAlleleInteger) {
            return ((IAlleleInteger) allele).getValue();
        }
        if (allele instanceof IAlleleBoolean) {
            return ((IAlleleBoolean) allele).getValue();
        }
        if (allele instanceof IAlleleArea) {
            return ((IAlleleArea) allele).getValue();
        }
        if (allele instanceof IAllelePlantType) {
            return ((IAllelePlantType) allele).getPlantTypes();
        }
        if (allele instanceof IAlleleGrowth) {
            return ((IAlleleGrowth) allele).getProvider() == null ? allele.getName()
                : ((IAlleleGrowth) allele).getProvider()
                    .getInfo();
        }
        return allele.getName();
    }

    private static String camel(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder result = new StringBuilder();
        boolean upper = false;
        for (char c : value.toLowerCase(Locale.ENGLISH)
            .toCharArray()) {
            if (c == '_') {
                upper = true;
            } else if (upper) {
                result.append(Character.toUpperCase(c));
                upper = false;
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }
}
