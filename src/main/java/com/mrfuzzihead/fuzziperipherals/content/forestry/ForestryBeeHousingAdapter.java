package com.mrfuzzihead.fuzziperipherals.content.forestry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import forestry.api.apiculture.EnumBeeChromosome;
import forestry.api.apiculture.IBeeHousing;
import forestry.api.genetics.AlleleManager;
import forestry.api.genetics.IAllele;
import forestry.api.genetics.IAlleleSpecies;
import forestry.api.genetics.IGenome;
import forestry.api.genetics.IIndividual;
import forestry.api.genetics.IMutation;
import forestry.api.genetics.ISpeciesRoot;

/** Read-only bee-housing state plus the OpenPeripheral-compatible breeding catalogue. */
@Asynchronous
@PeripheralTypeId("forestry_apiary")
@FeatureGroup("fuzziperipherals-forestry")
public final class ForestryBeeHousingAdapter implements IPeripheralAdapter {

    private ISpeciesRoot cachedRoot;
    private boolean cacheValid;
    private List<IMutation> cachedMutations = Collections.emptyList();
    private List<IIndividual> cachedTemplates = Collections.emptyList();
    private final Map<IMutation, IAlleleSpecies> offspringCache = new IdentityHashMap<>();

    @Override
    public Class<?> getTargetClass() {
        return IBeeHousing.class;
    }

    @Override
    public String getSourceId() {
        return "forestry_bees";
    }

    @ScriptCallable(
        name = "canBreed",
        description = "Whether the bees can currently breed.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean canBreed(IBeeHousing housing) {
        try {
            return housing.getBeekeepingLogic() != null && housing.getBeekeepingLogic()
                .canWork();
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    @ScriptCallable(
        name = "breedingProgress",
        description = "Breeding progress as a percentage.",
        returnTypes = { ReturnType.NUMBER })
    public int breedingProgress(IBeeHousing housing) {
        try {
            return housing.getBeekeepingLogic() == null ? 0
                : housing.getBeekeepingLogic()
                    .getBeeProgressPercent();
        } catch (RuntimeException ignored) {
            return 0;
        }
    }

    @ScriptCallable(
        name = "getQueen",
        description = "Queen individual table, or nil.",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> getQueen(IBeeHousing housing) {
        try {
            ItemStack queen = housing.getBeeInventory() == null ? null
                : housing.getBeeInventory()
                    .getQueen();
            IIndividual individual = ForestryIndividualUtils.getIndividual(queen);
            return individual == null ? null : ForestryIndividualUtils.describe(individual);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    @ScriptCallable(
        name = "getDrone",
        description = "Drone individual table, or nil.",
        returnTypes = { ReturnType.TABLE })
    public Map<Object, Object> getDrone(IBeeHousing housing) {
        try {
            ItemStack drone = housing.getBeeInventory() == null ? null
                : housing.getBeeInventory()
                    .getDrone();
            IIndividual individual = ForestryIndividualUtils.getIndividual(drone);
            return individual == null ? null : ForestryIndividualUtils.describe(individual);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    @ScriptCallable(
        name = "getOwnerName",
        description = "Owner name of this bee housing.",
        returnTypes = { ReturnType.STRING })
    public String getOwnerName(IBeeHousing housing) {
        return housing.getOwner() == null ? ""
            : String.valueOf(
                housing.getOwner()
                    .getName());
    }

    @ScriptCallable(
        name = "getTemperature",
        description = "Housing climate temperature.",
        returnTypes = { ReturnType.STRING })
    public String getTemperature(IBeeHousing housing) {
        return housing.getTemperature() == null ? ""
            : housing.getTemperature()
                .name();
    }

    @ScriptCallable(
        name = "getHumidity",
        description = "Housing climate humidity.",
        returnTypes = { ReturnType.STRING })
    public String getHumidity(IBeeHousing housing) {
        return housing.getHumidity() == null ? ""
            : housing.getHumidity()
                .name();
    }

    @ScriptCallable(
        name = "getBlockLightValue",
        description = "Light level at the housing.",
        returnTypes = { ReturnType.NUMBER })
    public int getBlockLightValue(IBeeHousing housing) {
        try {
            return housing.getBlockLightValue();
        } catch (RuntimeException ignored) {
            return 0;
        }
    }

    @ScriptCallable(
        name = "canSeeSky",
        description = "Whether the housing can see the sky.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean canSeeSky(IBeeHousing housing) {
        try {
            return housing.canBlockSeeTheSky();
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    @ScriptCallable(
        name = "hasErrors",
        description = "Whether the housing reports an error.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean hasErrors(IBeeHousing housing) {
        return housing.getErrorLogic() != null && housing.getErrorLogic()
            .hasErrors();
    }

    @Asynchronous
    @ScriptCallable(
        name = "getBeeBreedingData",
        description = "Full mutation catalogue with parent names, result, chance and conditions.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getBeeBreedingData(IBeeHousing housing) {
        ISpeciesRoot root = beeRoot();
        if (root == null) {
            return null;
        }
        List<Map<Object, Object>> result = new ArrayList<>();
        for (IMutation mutation : mutations(root)) {
            if (mutation.isSecret() && !Config.forestryShowHiddenMutations) {
                continue;
            }
            try {
                Map<Object, Object> data = new java.util.LinkedHashMap<>();
                IAlleleSpecies first = mutation.getAllele0();
                IAlleleSpecies second = mutation.getAllele1();
                if (first != null) {
                    data.put("allele1", first.getName());
                }
                if (second != null) {
                    data.put("allele2", second.getName());
                }
                data.put("result", offspring(root, mutation).getName());
                data.put("chance", mutation.getBaseChance());
                data.put("specialConditions", mutation.getSpecialConditions());
                result.add(data);
            } catch (RuntimeException ignored) {
                // One malformed mutation must not hide the rest of the catalogue.
            }
        }
        return result;
    }

    @ScriptCallable(
        name = "listAllSpecies",
        description = "Known bee species with name and uid.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> listAllSpecies(IBeeHousing housing) {
        ISpeciesRoot root = beeRoot();
        if (root == null) {
            return null;
        }
        TreeSet<IAlleleSpecies> all = new TreeSet<>(new Comparator<IAlleleSpecies>() {

            @Override
            public int compare(IAlleleSpecies first, IAlleleSpecies second) {
                return first.getUID()
                    .compareTo(second.getUID());
            }
        });
        for (IMutation mutation : mutations(root)) {
            if (mutation.getAllele0() != null) all.add(mutation.getAllele0());
            if (mutation.getAllele1() != null) all.add(mutation.getAllele1());
            IAlleleSpecies child = offspring(root, mutation);
            if (child != null) all.add(child);
        }
        for (IIndividual template : templates(root)) {
            if (template.getGenome() != null && template.getGenome()
                .getPrimary() != null) {
                all.add(
                    template.getGenome()
                        .getPrimary());
            }
        }
        List<Map<Object, Object>> result = new ArrayList<>();
        for (IAlleleSpecies species : all) {
            if (!species.isSecret() || Config.forestryShowHiddenBees) {
                result.add(serializeAllele(species));
            }
        }
        return result;
    }

    @ScriptCallable(
        name = "getBeeParents",
        description = "Possible parent mutations for a child species name or uid.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getBeeParents(IBeeHousing housing,
        @Arg(name = "childType", description = "Child species name or uid.") String childType) {
        ISpeciesRoot root = beeRoot();
        if (root == null) {
            return null;
        }
        String wanted = childType == null ? "" : childType.toLowerCase(Locale.ENGLISH);
        List<Map<Object, Object>> result = new ArrayList<>();
        for (IMutation mutation : mutations(root)) {
            if (mutation.isSecret() && !Config.forestryShowHiddenMutations) {
                continue;
            }
            if (matches(offspring(root, mutation), wanted)) {
                result.add(serializeMutation(mutation, false));
            }
        }
        return result;
    }

    @ScriptCallable(
        name = "getBeeChildren",
        description = "Possible child mutations for a parent species name or uid.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getBeeChildren(IBeeHousing housing,
        @Arg(name = "parentType", description = "Parent species name or uid.") String parentType) {
        ISpeciesRoot root = beeRoot();
        if (root == null) {
            return null;
        }
        String wanted = parentType == null ? "" : parentType.toLowerCase(Locale.ENGLISH);
        List<Map<Object, Object>> result = new ArrayList<>();
        for (IMutation mutation : mutations(root)) {
            if (mutation.isSecret() && !Config.forestryShowHiddenMutations) {
                continue;
            }
            if (matches(mutation.getAllele0(), wanted) || matches(mutation.getAllele1(), wanted)) {
                result.add(serializeMutation(mutation, true));
            }
        }
        return result;
    }

    private static ISpeciesRoot beeRoot() {
        return AlleleManager.alleleRegistry == null ? null : AlleleManager.alleleRegistry.getSpeciesRoot("rootBees");
    }

    private synchronized void refresh(ISpeciesRoot root) {
        if (cacheValid && root == cachedRoot) {
            return;
        }
        cachedRoot = root;
        cachedMutations = new ArrayList<>(root.getMutations(false));
        cachedTemplates = new ArrayList<>(root.getIndividualTemplates());
        offspringCache.clear();
        cacheValid = true;
    }

    private List<IMutation> mutations(ISpeciesRoot root) {
        refresh(root);
        return cachedMutations;
    }

    private List<IIndividual> templates(ISpeciesRoot root) {
        refresh(root);
        return cachedTemplates;
    }

    private IAlleleSpecies offspring(ISpeciesRoot root, IMutation mutation) {
        IAlleleSpecies result = offspringCache.get(mutation);
        if (result == null) {
            IGenome genome = root.templateAsGenome(mutation.getTemplate());
            result = (IAlleleSpecies) genome.getActiveAllele(EnumBeeChromosome.SPECIES);
            offspringCache.put(mutation, result);
        }
        return result;
    }

    private static boolean matches(IAlleleSpecies species, String wanted) {
        return species != null && (species.getUID()
            .toLowerCase(Locale.ENGLISH)
            .equals(wanted)
            || species.getName()
                .toLowerCase(Locale.ENGLISH)
                .equals(wanted));
    }

    private static Map<Object, Object> serializeAllele(IAllele allele) {
        Map<Object, Object> result = new java.util.LinkedHashMap<>();
        result.put("name", allele.getName());
        result.put("uid", allele.getUID());
        return result;
    }

    private static Map<Object, Object> serializeMutation(IMutation mutation, boolean includeOffspring) {
        Map<Object, Object> result = new java.util.LinkedHashMap<>();
        if (mutation.getAllele0() != null) {
            result.put("allele1", serializeAllele(mutation.getAllele0()));
        }
        if (mutation.getAllele1() != null) {
            result.put("allele2", serializeAllele(mutation.getAllele1()));
        }
        if (includeOffspring) {
            IAlleleSpecies child = (IAlleleSpecies) mutation.getRoot()
                .templateAsGenome(mutation.getTemplate())
                .getActiveAllele(EnumBeeChromosome.SPECIES);
            if (child != null) {
                result.put("result", serializeAllele(child));
            }
        }
        result.put("chance", mutation.getBaseChance());
        result.put("specialConditions", mutation.getSpecialConditions());
        return result;
    }
}
