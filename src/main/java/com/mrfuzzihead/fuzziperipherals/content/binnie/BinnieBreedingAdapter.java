package com.mrfuzzihead.fuzziperipherals.content.binnie;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraft.world.World;

import com.mojang.authlib.GameProfile;
import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Optionals;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import binnie.Binnie;
import binnie.core.genetics.BreedingSystem;
import forestry.api.apiculture.IBeeHousing;
import forestry.api.genetics.IAllele;
import forestry.api.genetics.IAlleleSpecies;
import forestry.api.genetics.IClassification;
import forestry.api.genetics.IGenome;
import forestry.api.genetics.IMutation;

/** Cross-genus Binnie breeding-system catalogue. */
@Asynchronous
@PeripheralTypeId("binnie_genetics")
@FeatureGroup("fuzziperipherals-binnie")
public final class BinnieBreedingAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return IBeeHousing.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_binnie_breeding";
    }

    @ScriptCallable(
        name = "getBinnieSystems",
        description = "Active Binnie breeding systems with counts.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getBinnieSystems(IBeeHousing housing) {
        List<Map<Object, Object>> result = new ArrayList<>();
        Collection<BreedingSystem> systems = Binnie.Genetics == null ? null : Binnie.Genetics.getActiveSystems();
        if (systems == null) {
            return result;
        }
        for (BreedingSystem system : systems) {
            if (system == null) {
                continue;
            }
            Map<Object, Object> data = new LinkedHashMap<>();
            data.put("ident", system.getIdent());
            data.put("name", system.getName());
            data.put(
                "speciesCount",
                system.getAllSpecies() == null ? 0
                    : system.getAllSpecies()
                        .size());
            data.put(
                "branchCount",
                system.getAllBranches() == null ? 0
                    : system.getAllBranches()
                        .size());
            data.put(
                "mutationCount",
                system.getAllMutations() == null ? 0
                    : system.getAllMutations()
                        .size());
            data.put("discoveredSpeciesCount", system.discoveredSpeciesCount);
            data.put("totalSpeciesCount", system.totalSpeciesCount);
            result.add(data);
        }
        return result;
    }

    @ScriptCallable(
        name = "getBinnieSpecies",
        description = "Species in one breeding system.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getBinnieSpecies(IBeeHousing housing,
        @Arg(name = "system", description = "Breeding system ident, such as bees or trees.") String systemName,
        @Optionals @Arg(name = "includeSecret", description = "Include secret species.") Boolean includeSecret) {
        BreedingSystem system = system(systemName);
        List<Map<Object, Object>> result = new ArrayList<>();
        if (system == null || system.getAllSpecies() == null) {
            return result;
        }
        for (IAlleleSpecies species : system.getAllSpecies()) {
            if (species != null && (Boolean.TRUE.equals(includeSecret) || !species.isSecret())) {
                result.add(describeSpecies(species));
            }
        }
        return result;
    }

    @ScriptCallable(
        name = "getBinnieBranches",
        description = "Branches in one breeding system.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getBinnieBranches(IBeeHousing housing,
        @Arg(name = "system", description = "Breeding system ident.") String systemName) {
        BreedingSystem system = system(systemName);
        List<Map<Object, Object>> result = new ArrayList<>();
        if (system == null || system.getAllBranches() == null) {
            return result;
        }
        for (IClassification branch : system.getAllBranches()) {
            if (branch != null) {
                Map<Object, Object> data = new LinkedHashMap<>();
                data.put("uid", branch.getUID());
                data.put("name", branch.getName());
                data.put("scientific", branch.getScientific());
                data.put("description", branch.getDescription());
                result.add(data);
            }
        }
        return result;
    }

    @ScriptCallable(
        name = "getBinnieMutations",
        description = "Mutations in one breeding system.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getBinnieMutations(IBeeHousing housing,
        @Arg(name = "system", description = "Breeding system ident.") String systemName,
        @Optionals @Arg(name = "includeSecret", description = "Include secret mutations.") Boolean includeSecret) {
        BreedingSystem system = system(systemName);
        List<Map<Object, Object>> result = new ArrayList<>();
        if (system == null || system.getAllMutations() == null) {
            return result;
        }
        for (IMutation mutation : system.getAllMutations()) {
            if (mutation != null && (Boolean.TRUE.equals(includeSecret) || !mutation.isSecret())) {
                result.add(describeMutation(mutation));
            }
        }
        return result;
    }

    @ScriptCallable(
        name = "getBinnieResultantMutations",
        description = "Mutations producing one species.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getBinnieResultantMutations(IBeeHousing housing,
        @Arg(name = "system", description = "Breeding system ident.") String systemName,
        @Arg(name = "species", description = "Species uid or name.") String speciesName) {
        BreedingSystem system = system(systemName);
        IAlleleSpecies species = species(system, speciesName);
        List<Map<Object, Object>> result = new ArrayList<>();
        if (system == null || species == null || system.getResultantMutations(species) == null) {
            return result;
        }
        for (IMutation mutation : system.getResultantMutations(species)) {
            if (mutation != null) {
                result.add(describeMutation(mutation));
            }
        }
        return result;
    }

    @ScriptCallable(
        name = "getBinnieFurtherMutations",
        description = "Further mutations involving one species.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getBinnieFurtherMutations(IBeeHousing housing,
        @Arg(name = "system", description = "Breeding system ident.") String systemName,
        @Arg(name = "species", description = "Species uid or name.") String speciesName) {
        BreedingSystem system = system(systemName);
        IAlleleSpecies species = species(system, speciesName);
        List<Map<Object, Object>> result = new ArrayList<>();
        if (system == null || species == null || system.getFurtherMutations(species) == null) {
            return result;
        }
        for (IMutation mutation : system.getFurtherMutations(species)) {
            if (mutation != null) {
                result.add(describeMutation(mutation));
            }
        }
        return result;
    }

    @ScriptCallable(
        name = "getBinnieDiscoveredSpecies",
        description = "Species discovered by the housing owner.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getBinnieDiscoveredSpecies(IBeeHousing housing,
        @Arg(name = "system", description = "Breeding system ident.") String systemName) {
        BreedingSystem system = system(systemName);
        List<Map<Object, Object>> result = new ArrayList<>();
        World world = housing.getWorld();
        GameProfile owner = housing.getOwner();
        if (system == null || world == null || owner == null || system.getDiscoveredSpecies(world, owner) == null) {
            return result;
        }
        for (IAlleleSpecies species : system.getDiscoveredSpecies(world, owner)) {
            if (species != null) {
                result.add(describeSpecies(species));
            }
        }
        return result;
    }

    @ScriptCallable(
        name = "getBinnieDiscoveredMutations",
        description = "Mutations discovered by the housing owner.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getBinnieDiscoveredMutations(IBeeHousing housing,
        @Arg(name = "system", description = "Breeding system ident.") String systemName) {
        BreedingSystem system = system(systemName);
        List<Map<Object, Object>> result = new ArrayList<>();
        World world = housing.getWorld();
        GameProfile owner = housing.getOwner();
        if (system == null || world == null || owner == null || system.getDiscoveredMutations(world, owner) == null) {
            return result;
        }
        for (IMutation mutation : system.getDiscoveredMutations(world, owner)) {
            if (mutation != null) {
                result.add(describeMutation(mutation));
            }
        }
        return result;
    }

    @ScriptCallable(
        name = "getBinnieDiscoveredBranches",
        description = "Branches discovered by the housing owner.",
        returnTypes = { ReturnType.TABLE })
    public List<Map<Object, Object>> getBinnieDiscoveredBranches(IBeeHousing housing,
        @Arg(name = "system", description = "Breeding system ident.") String systemName) {
        BreedingSystem system = system(systemName);
        List<Map<Object, Object>> result = new ArrayList<>();
        World world = housing.getWorld();
        GameProfile owner = housing.getOwner();
        if (system == null || world == null || owner == null || system.getDiscoveredBranches(world, owner) == null) {
            return result;
        }
        for (IClassification branch : system.getDiscoveredBranches(world, owner)) {
            if (branch != null) {
                Map<Object, Object> data = new LinkedHashMap<>();
                data.put("uid", branch.getUID());
                data.put("name", branch.getName());
                result.add(data);
            }
        }
        return result;
    }

    private static BreedingSystem system(String name) {
        if (Binnie.Genetics == null || name == null) {
            return null;
        }
        return Binnie.Genetics.getSystem(name);
    }

    private static IAlleleSpecies species(BreedingSystem system, String name) {
        if (system == null || name == null || system.getAllSpecies() == null) {
            return null;
        }
        String wanted = name.toLowerCase(Locale.ENGLISH);
        for (IAlleleSpecies species : system.getAllSpecies()) {
            if (species != null && (species.getUID()
                .toLowerCase(Locale.ENGLISH)
                .equals(wanted)
                || species.getName()
                    .toLowerCase(Locale.ENGLISH)
                    .equals(wanted))) {
                return species;
            }
        }
        return null;
    }

    private static Map<Object, Object> describeSpecies(IAlleleSpecies species) {
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("uid", species.getUID());
        result.put("name", species.getName());
        result.put("binomial", species.getBinomial());
        result.put("authority", species.getAuthority());
        result.put("complexity", species.getComplexity());
        result.put(
            "temperature",
            species.getTemperature() == null ? ""
                : species.getTemperature()
                    .name());
        result.put(
            "humidity",
            species.getHumidity() == null ? ""
                : species.getHumidity()
                    .name());
        result.put("secret", species.isSecret());
        return result;
    }

    private static Map<Object, Object> describeMutation(IMutation mutation) {
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("first", describeSpecies(mutation.getAllele0()));
        result.put("second", describeSpecies(mutation.getAllele1()));
        IAlleleSpecies resultSpecies = resultSpecies(mutation);
        if (resultSpecies != null) {
            result.put("result", describeSpecies(resultSpecies));
        }
        result.put("chance", mutation.getBaseChance());
        result.put("conditions", mutation.getSpecialConditions());
        result.put("secret", mutation.isSecret());
        return result;
    }

    private static IAlleleSpecies resultSpecies(IMutation mutation) {
        if (mutation.getRoot() == null || mutation.getTemplate() == null) {
            return null;
        }
        IGenome genome = mutation.getRoot()
            .templateAsGenome(mutation.getTemplate());
        IAllele allele = genome.getActiveAllele(
            mutation.getRoot()
                .getKaryotypeKey());
        return allele instanceof IAlleleSpecies ? (IAlleleSpecies) allele : null;
    }
}
