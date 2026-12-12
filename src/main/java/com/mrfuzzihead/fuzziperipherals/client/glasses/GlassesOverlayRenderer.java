package com.mrfuzzihead.fuzziperipherals.client.glasses;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.RenderGameOverlayEvent;

import org.lwjgl.opengl.GL11;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesSlots;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesObjectEntry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSnapshot;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTextEntry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshot;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** W1 overlay: text, boxes, lines and item icons. */
@SideOnly(Side.CLIENT)
public final class GlassesOverlayRenderer {

    private static final RenderItem ITEM_RENDERER = RenderItem.getInstance();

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
        FontRenderer font = minecraft.fontRenderer;
        if (font == null) {
            return;
        }
        List<GlassesObjectEntry> objects = typedObjects(terminalId);
        if (objects.isEmpty()) {
            renderLegacyText(minecraft, terminalId, font);
            return;
        }
        objects.sort(Comparator.comparingDouble(object -> object.z));
        for (GlassesObjectEntry object : objects) {
            if (!object.visible) {
                continue;
            }
            renderObject(minecraft, font, object);
        }
    }

    private static List<GlassesObjectEntry> typedObjects(long terminalId) {
        List<GlassesObjectEntry> result = new ArrayList<>();
        GlassesTypedSnapshot global = ClientGlassesState.getTyped(terminalId, GlassesSurfaceType.GLOBAL);
        GlassesTypedSnapshot privateSurface = ClientGlassesState.getTyped(terminalId, GlassesSurfaceType.PRIVATE);
        if (global != null) {
            result.addAll(global.objects);
        }
        if (privateSurface != null) {
            result.addAll(privateSurface.objects);
        }
        return result;
    }

    private static void renderLegacyText(Minecraft minecraft, long terminalId, FontRenderer font) {
        GlassesSnapshot snapshot = ClientGlassesState.get(terminalId);
        if (snapshot == null) {
            return;
        }
        for (GlassesTextEntry entry : snapshot.texts) {
            if (entry.visible && entry.text != null && !entry.text.isEmpty()) {
                font.drawString(entry.text, (int) entry.x, (int) entry.y, entry.color & 0xFFFFFF);
            }
        }
    }

    private static void renderObject(Minecraft minecraft, FontRenderer font, GlassesObjectEntry object) {
        if (object.type == GlassesObjectEntry.TEXT) {
            int width = font.getStringWidth(object.text == null ? "" : object.text);
            font.drawString(
                object.text == null ? "" : object.text,
                (int) (object.x + anchorX(object, width)),
                (int) (object.y + anchorY(object, 8)),
                object.color & 0xFFFFFF);
        } else if (object.type == GlassesObjectEntry.BOX) {
            int x = (int) (object.x + anchorX(object, object.width));
            int y = (int) (object.y + anchorY(object, object.height));
            Gui.drawRect(x, y, x + (int) object.width, y + (int) object.height, argb(object));
        } else if (object.type == GlassesObjectEntry.LINE) {
            drawLine(object);
        } else if (object.type == GlassesObjectEntry.ITEM_ICON) {
            Item item = (Item) Item.itemRegistry.getObject(object.itemId);
            if (item != null) {
                int x = (int) (object.x + anchorX(object, 16));
                int y = (int) (object.y + anchorY(object, 16));
                ITEM_RENDERER.renderItemAndEffectIntoGUI(
                    font,
                    minecraft.getTextureManager(),
                    new ItemStack(item, 1, object.damage),
                    x,
                    y);
                GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            }
        }
    }

    private static void drawLine(GlassesObjectEntry object) {
        float minX = Math.min(object.x, object.x2);
        float maxX = Math.max(object.x, object.x2);
        float minY = Math.min(object.y, object.y2);
        float maxY = Math.max(object.y, object.y2);
        int x1 = (int) (object.x + anchorX(object, maxX - minX));
        int y1 = (int) (object.y + anchorY(object, maxY - minY));
        int x2 = (int) (object.x2 + anchorX(object, maxX - minX));
        int y2 = (int) (object.y2 + anchorY(object, maxY - minY));
        int color = argb(object);
        float alpha = ((color >>> 24) & 0xFF) / 255.0F;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(((color >> 16) & 0xFF) / 255.0F, ((color >> 8) & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, alpha);
        GL11.glLineWidth(1.0F);
        GL11.glBegin(GL11.GL_LINES);
        GL11.glVertex2f(x1, y1);
        GL11.glVertex2f(x2, y2);
        GL11.glEnd();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopAttrib();
    }

    private static float anchorX(GlassesObjectEntry object, float width) {
        if (object.anchorX == 1) {
            return -width / 2.0F;
        }
        if (object.anchorX == 2) {
            return -width;
        }
        return 0;
    }

    private static float anchorY(GlassesObjectEntry object, float height) {
        if (object.anchorY == 1) {
            return -height / 2.0F;
        }
        if (object.anchorY == 2) {
            return -height;
        }
        return 0;
    }

    private static int argb(GlassesObjectEntry object) {
        int alpha = Math.round(Math.max(0.0F, Math.min(1.0F, object.opacity)) * 255.0F);
        return (alpha << 24) | (object.color & 0xFFFFFF);
    }
}
