package com.mrfuzzihead.fuzziperipherals.content.binnie;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import binnie.Binnie;
import binnie.botany.api.IFlower;
import binnie.botany.api.IFlowerRoot;
import binnie.botany.core.BotanyCore;
import binnie.core.genetics.ManagerGenetics;

class BinnieMetadataTest {

    private IFlowerRoot previousRoot;
    private ManagerGenetics previousGenetics;

    @AfterEach
    void restoreStatics() {
        BotanyCore.speciesRoot = previousRoot;
        Binnie.Genetics = previousGenetics;
    }

    @Test
    void flowerItemGetsIndividualMetadata() {
        previousRoot = BotanyCore.speciesRoot;
        previousGenetics = Binnie.Genetics;
        ItemStack stack = new ItemStack(new Item());
        IFlower flower = mock(IFlower.class);
        when(flower.getDisplayName()).thenReturn("Rose");
        when(flower.getIdent()).thenReturn("rose-1");
        when(flower.isAnalyzed()).thenReturn(false);
        when(flower.isSecret()).thenReturn(false);
        when(flower.hasEffect()).thenReturn(false);
        when(flower.getAge()).thenReturn(1);
        when(flower.getMaxAge()).thenReturn(6);
        IFlowerRoot root = mock(IFlowerRoot.class);
        when(root.getMember(stack)).thenReturn(flower);
        BotanyCore.speciesRoot = root;
        Binnie.Genetics = mock(ManagerGenetics.class);

        Map<Object, Object> details = new LinkedHashMap<>();
        new BinnieIndividualMetadata().addDetails(stack, details);
        assertTrue(details.get("individual") instanceof Map);
        @SuppressWarnings("unchecked")
        Map<Object, Object> individual = (Map<Object, Object>) details.get("individual");
        assertTrue("flower".equals(individual.get("type")));
    }
}
