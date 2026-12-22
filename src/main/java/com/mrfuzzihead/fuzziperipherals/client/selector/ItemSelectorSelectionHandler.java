package com.mrfuzzihead.fuzziperipherals.client.selector;

import net.minecraft.block.Block;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;

import com.mrfuzzihead.fuzziperipherals.content.selector.BlockItemSelector;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Updates the selector's slot-aware selection box before vanilla draws the block outline. */
public final class ItemSelectorSelectionHandler {

    @SubscribeEvent
    public void onDrawBlockHighlight(DrawBlockHighlightEvent event) {
        if (event == null || event.target == null
            || event.target.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK
            || event.player == null
            || event.player.worldObj == null) {
            return;
        }
        World world = event.player.worldObj;
        int x = event.target.blockX;
        int y = event.target.blockY;
        int z = event.target.blockZ;
        Block block = world.getBlock(x, y, z);
        if (block instanceof BlockItemSelector) {
            ((BlockItemSelector) block).updateSelection(world, x, y, z, event.target);
        }
    }
}
