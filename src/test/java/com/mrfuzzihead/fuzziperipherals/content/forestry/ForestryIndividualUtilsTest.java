package com.mrfuzzihead.fuzziperipherals.content.forestry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import forestry.api.apiculture.EnumBeeChromosome;
import forestry.api.apiculture.IBee;
import forestry.api.apiculture.IBeeGenome;
import forestry.api.core.EnumTemperature;
import forestry.api.genetics.AlleleManager;
import forestry.api.genetics.IAlleleFloat;
import forestry.api.genetics.IAlleleRegistry;
import forestry.api.genetics.IAlleleSpecies;
import forestry.api.genetics.IChromosomeType;
import forestry.api.genetics.ISpeciesRoot;

class ForestryIndividualUtilsTest {

    @AfterEach
    void clearRegistry() {
        AlleleManager.alleleRegistry = null;
    }

    @Test
    void analyzedBeeIncludesTypeLivingAndGenomeTables() {
        IBee bee = mock(IBee.class);
        IBeeGenome genome = mock(IBeeGenome.class);
        ISpeciesRoot root = mock(ISpeciesRoot.class);
        IAlleleSpecies species = mock(IAlleleSpecies.class);
        IAlleleFloat speed = mock(IAlleleFloat.class);
        when(bee.getDisplayName()).thenReturn("Forest Bee");
        when(bee.getIdent()).thenReturn("bee-1");
        when(bee.isAnalyzed()).thenReturn(true);
        when(bee.isSecret()).thenReturn(false);
        when(bee.hasEffect()).thenReturn(true);
        when(bee.getHealth()).thenReturn(10);
        when(bee.getMaxHealth()).thenReturn(20);
        when(bee.isAlive()).thenReturn(true);
        when(bee.canSpawn()).thenReturn(true);
        when(bee.getGeneration()).thenReturn(2);
        when(bee.isNatural()).thenReturn(true);
        when(bee.getGenome()).thenReturn(genome);
        when(genome.getSpeciesRoot()).thenReturn(root);
        when(root.getKaryotype()).thenReturn(EnumBeeChromosome.VALUES);
        when(genome.getActiveAllele(any(IChromosomeType.class))).thenReturn(null);
        when(genome.getInactiveAllele(any(IChromosomeType.class))).thenReturn(null);
        when(genome.getActiveAllele(EnumBeeChromosome.SPECIES)).thenReturn(species);
        when(genome.getInactiveAllele(EnumBeeChromosome.SPECIES)).thenReturn(species);
        when(genome.getActiveAllele(EnumBeeChromosome.SPEED)).thenReturn(speed);
        when(genome.getInactiveAllele(EnumBeeChromosome.SPEED)).thenReturn(speed);
        when(species.getName()).thenReturn("Forest");
        when(species.getAuthority()).thenReturn("Author");
        when(species.getBinomial()).thenReturn("Apis forestis");
        when(species.getComplexity()).thenReturn(2);
        when(species.getTemperature()).thenReturn(EnumTemperature.NORMAL);
        when(species.getHumidity()).thenReturn(forestry.api.core.EnumHumidity.NORMAL);
        when(speed.getValue()).thenReturn(1.5F);

        Map<Object, Object> result = ForestryIndividualUtils.describe(bee);
        assertEquals("bee", result.get("type"));
        assertEquals("Forest Bee", result.get("displayName"));
        assertEquals(2, result.get("generation"));
        assertEquals(Boolean.TRUE, result.get("isNatural"));
        assertEquals(10, result.get("health"));
        @SuppressWarnings("unchecked")
        Map<Object, Object> active = (Map<Object, Object>) result.get("active");
        assertNotNull(active);
        assertEquals(1.5F, active.get("speed"));
        assertTrue(active.get("species") instanceof Map);
    }

    @Test
    void itemMetadataAddsIndividualDetails() {
        IAlleleRegistry registry = mock(IAlleleRegistry.class);
        AlleleManager.alleleRegistry = registry;
        ItemStack stack = new ItemStack(new Item());
        IBee bee = mock(IBee.class);
        when(registry.isIndividual(stack)).thenReturn(true);
        when(registry.getIndividual(stack)).thenReturn(bee);
        when(bee.getDisplayName()).thenReturn("Bee");
        when(bee.getIdent()).thenReturn("id");
        when(bee.isAnalyzed()).thenReturn(false);

        Map<Object, Object> details = new java.util.LinkedHashMap<>();
        new ForestryIndividualMetadata().addDetails(stack, details);
        assertTrue(details.get("individual") instanceof Map);
    }
}
