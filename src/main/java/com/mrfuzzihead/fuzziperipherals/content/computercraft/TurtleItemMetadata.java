package com.mrfuzzihead.fuzziperipherals.content.computercraft;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.core.meta.ItemMetadataProvider;

import dan200.computercraft.api.turtle.ITurtleUpgrade;
import dan200.computercraft.api.turtle.TurtleSide;
import dan200.computercraft.shared.turtle.items.ITurtleItem;

/** Turtle-specific item metadata: upgrades and fuel. */
public final class TurtleItemMetadata implements ItemMetadataProvider {

    @Override
    public void addDetails(ItemStack stack, Map<Object, Object> details) {
        Item item = stack.getItem();
        if (!(item instanceof ITurtleItem)) {
            return;
        }
        ITurtleItem turtle = (ITurtleItem) item;
        Map<Object, Object> result = new LinkedHashMap<>();
        addSide(result, "left", turtle.getUpgrade(stack, TurtleSide.Left));
        addSide(result, "right", turtle.getUpgrade(stack, TurtleSide.Right));
        result.put("fuel", turtle.getFuelLevel(stack));
        details.put("turtle", result);
    }

    static void addSide(Map<Object, Object> result, String side, ITurtleUpgrade upgrade) {
        if (upgrade == null) {
            return;
        }
        Map<Object, Object> data = new LinkedHashMap<>();
        data.put("adjective", upgrade.getUnlocalisedAdjective());
        data.put(
            "type",
            upgrade.getType() == null ? ""
                : upgrade.getType()
                    .name());
        result.put(side, data);
    }
}
