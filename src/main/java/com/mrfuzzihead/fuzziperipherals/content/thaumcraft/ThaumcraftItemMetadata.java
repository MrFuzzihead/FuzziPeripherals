package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadataProvider;

import thaumcraft.api.IGoggles;
import thaumcraft.api.IRunicArmor;
import thaumcraft.api.ThaumcraftApiHelper;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IEssentiaContainerItem;
import thaumcraft.api.wands.IWandFocus;
import thaumcraft.api.wands.ItemFocusBasic;
import thaumcraft.api.wands.WandCap;
import thaumcraft.api.wands.WandRod;
import thaumcraft.common.items.ItemResearchNotes;
import thaumcraft.common.items.wands.ItemWandCasting;
import thaumcraft.common.lib.research.ResearchManager;
import thaumcraft.common.lib.research.ResearchNoteData;

/** Aspect, essentia, focus, runic and goggles metadata for inventory item tables. */
public final class ThaumcraftItemMetadata implements ItemMetadataProvider {

    @Override
    public void addDetails(ItemStack stack, Map<Object, Object> details) {
        Item item = stack.getItem();
        if (item instanceof IEssentiaContainerItem) {
            AspectList aspects = ((IEssentiaContainerItem) item).getAspects(stack);
            details.put("essentia_container", ThaumcraftAspectUtils.entries(aspects));
        }
        if (item instanceof IWandFocus) {
            IWandFocus focus = (IWandFocus) item;
            Map<Object, Object> data = new LinkedHashMap<>();
            data.put("cost", ThaumcraftAspectUtils.entries(focus.getVisCost()));
            data.put("isPerTick", focus.isVisCostPerTick());
            data.put("color", focus.getFocusColor());
            details.put("wand_focus", data);
        } else if (item instanceof ItemFocusBasic) {
            ItemFocusBasic focus = (ItemFocusBasic) item;
            Map<Object, Object> data = new LinkedHashMap<>();
            data.put("cost", ThaumcraftAspectUtils.entries(focus.getVisCost(stack)));
            data.put("isPerTick", focus.isVisCostPerTick(stack));
            data.put("color", focus.getFocusColor(stack));
            details.put("wand_focus", data);
        }
        if (item instanceof IRunicArmor) {
            Map<Object, Object> data = new LinkedHashMap<>();
            data.put("charge", ((IRunicArmor) item).getRunicCharge(stack));
            details.put("runic", data);
        }
        if (item instanceof IGoggles) {
            details.put("goggles", true);
        }
        if (item instanceof ItemWandCasting) {
            try {
                ItemWandCasting wand = (ItemWandCasting) item;
                Map<Object, Object> data = new LinkedHashMap<>();
                data.put("maxVis", wand.getMaxVis(stack));
                data.put("vis", ThaumcraftAspectUtils.entries(wand.getAllVis(stack)));
                WandRod rod = wand.getRod(stack);
                if (rod != null) {
                    data.put("rod", rod.getTag());
                }
                WandCap cap = wand.getCap(stack);
                if (cap != null) {
                    data.put("cap", cap.getTag());
                }
                ItemStack focus = wand.getFocusItem(stack);
                if (focus != null) {
                    data.put("focus", focus);
                }
                data.put("staff", wand.isStaff(stack));
                data.put("sceptre", wand.isSceptre(stack));
                data.put("runes", wand.hasRunes(stack));
                details.put("wand", data);
            } catch (RuntimeException ignored) {
                // An incompletely initialised wand is still a valid inventory item.
            }
        }
        if (item instanceof ItemResearchNotes) {
            try {
                ResearchNoteData note = ResearchManager.getData(stack);
                if (note != null) {
                    Map<Object, Object> data = new LinkedHashMap<>();
                    data.put("key", note.key == null ? "" : note.key);
                    data.put("complete", note.isComplete());
                    data.put("copies", note.copies);
                    data.put("color", note.color);
                    details.put("research_note", data);
                }
            } catch (Throwable ignored) {
                // Research-note parsing is optional metadata.
            }
        }
        try {
            AspectList aspects = ThaumcraftApiHelper.getObjectAspects(stack);
            if (aspects != null && aspects.size() > 0) {
                details.put("thaumcraft_aspects", ThaumcraftAspectUtils.entries(aspects));
            }
        } catch (Throwable ignored) {
            // Aspect lookup is optional metadata and may fail during unusual bootstrap states.
        }
    }
}
