package com.mrfuzzihead.fuzziperipherals.client.glasses;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.RenderGameOverlayEvent;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesSlots;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSnapshot;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTextEntry;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** W0 overlay: text only, read from the immutable client snapshot. */
@SideOnly(Side.CLIENT)
public final class GlassesOverlayRenderer {

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (!Config.glassesEnabled || event.type != RenderGameOverlayEvent.ElementType.ALL) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayer player = minecraft.thePlayer;
        if (player == null) {
            return;
        }
        long terminalId = GlassesSlots.terminalId(player);
        if (terminalId <= 0L) {
            return;
        }
        GlassesSnapshot snapshot = ClientGlassesState.get(terminalId);
        if (snapshot == null || snapshot.texts.isEmpty()) {
            return;
        }
        FontRenderer font = minecraft.fontRenderer;
        if (font == null) {
            return;
        }
        for (GlassesTextEntry entry : snapshot.texts) {
            if (entry.visible && entry.text != null && !entry.text.isEmpty()) {
                font.drawString(entry.text, (int) entry.x, (int) entry.y, entry.color & 0xFFFFFF);
            }
        }
    }
}
