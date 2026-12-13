package com.mrfuzzihead.fuzziperipherals.client.glasses;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import org.lwjgl.opengl.GL11;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesMessage;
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
    public void onRenderOverlayPre(RenderGameOverlayEvent.Pre event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.currentScreen instanceof GuiGlassesCapture && !ClientGlassesCaptureState.hudVisible
            && event.type != RenderGameOverlayEvent.ElementType.ALL) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) {
            return;
        }
        renderForCurrentPlayer();
    }

    /**
     * Render the current player's surface. Also used by the capture screen so drawables stay visible above its
     * background.
     */
    public static void renderForCurrentPlayer() {
        if (!Config.glassesEnabled) {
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
        renderPassiveBackground(minecraft, terminalId);
        List<GlassesObjectEntry> objects = typedObjects(terminalId);
        if (objects.isEmpty()) {
            renderLegacyText(minecraft, terminalId, font);
        } else {
            objects.sort(Comparator.comparingDouble(object -> object.z));
            for (GlassesObjectEntry object : objects) {
                if (!object.visible) {
                    continue;
                }
                renderObject(minecraft, font, object);
            }
        }
        renderMessages(minecraft, font, terminalId);
    }

    private static void renderPassiveBackground(Minecraft minecraft, long terminalId) {
        if (!ClientGlassesHudState.isVisible() || ClientGlassesHudState.getTerminalId() != terminalId) {
            return;
        }
        float alpha = ClientGlassesHudState.getBackgroundAlpha();
        int alphaByte = Math.round(Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F);
        if (alphaByte <= 0) {
            return;
        }
        ScaledResolution resolution = new ScaledResolution(minecraft, minecraft.displayWidth, minecraft.displayHeight);
        Gui.drawRect(
            0,
            0,
            resolution.getScaledWidth(),
            resolution.getScaledHeight(),
            (alphaByte << 24) | (ClientGlassesHudState.getBackground() & 0xFFFFFF));
    }

    private static void renderMessages(Minecraft minecraft, FontRenderer font, long terminalId) {
        List<GlassesMessage> messages = ClientGlassesMessageState.get(terminalId);
        if (messages.isEmpty()) {
            return;
        }
        ScaledResolution resolution = new ScaledResolution(minecraft, minecraft.displayWidth, minecraft.displayHeight);
        int limit = Math.min(messages.size(), Math.max(1, Config.glassesMaxMessages));
        int y = resolution.getScaledHeight() - 2 - font.FONT_HEIGHT;
        int drawn = 0;
        for (int index = messages.size() - 1; index >= 0 && drawn < limit; index--) {
            GlassesMessage message = messages.get(index);
            if (message.text.isEmpty()) {
                continue;
            }
            font.drawStringWithShadow(message.text, 2, y, message.color & 0xFFFFFF);
            y -= font.FONT_HEIGHT + 2;
            drawn++;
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
        float[] bounds = bounds(font, object);
        float centerX = bounds[0] + bounds[2] / 2.0F;
        float centerY = bounds[1] + bounds[3] / 2.0F;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        int shadeModel = GL11.glGetInteger(GL11.GL_SHADE_MODEL);
        GL11.glShadeModel(GL11.GL_SMOOTH);
        GL11.glPushMatrix();
        if (object.rotation != 0.0F) {
            GL11.glTranslatef(centerX, centerY, 0.0F);
            GL11.glRotatef(object.rotation, 0.0F, 0.0F, 1.0F);
            GL11.glTranslatef(-centerX, -centerY, 0.0F);
        }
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
        } else if (object.type == GlassesObjectEntry.GRADIENT_BOX) {
            int x = (int) (object.x + anchorX(object, object.width));
            int y = (int) (object.y + anchorY(object, object.height));
            int right = x + (int) object.width;
            int bottom = y + (int) object.height;
            drawGradientQuad(x, y, right, bottom, object);
        } else if (object.type == GlassesObjectEntry.FLUID_ICON) {
            Fluid fluid = FluidRegistry.getFluid(object.fluidId);
            int color = fluid == null ? object.color : fluid.getColor();
            int x = (int) (object.x + anchorX(object, object.width));
            int y = (int) (object.y + anchorY(object, object.height));
            Gui.drawRect(x, y, x + (int) object.width, y + (int) object.height, 0xFF000000 | color);
        } else if (object.type == GlassesObjectEntry.TEXTURE) {
            drawTexture(minecraft, object);
        } else if (object.type == GlassesObjectEntry.TRIANGLE || object.type == GlassesObjectEntry.GRADIENT_TRIANGLE
            || object.type == GlassesObjectEntry.QUAD
            || object.type == GlassesObjectEntry.GRADIENT_QUAD
            || object.type == GlassesObjectEntry.POLYGON
            || object.type == GlassesObjectEntry.GRADIENT_POLYGON) {
                drawPolygon(object);
            } else
            if (object.type == GlassesObjectEntry.LINE_STRIP || object.type == GlassesObjectEntry.GRADIENT_LINE_STRIP) {
                drawLineStrip(object);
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
        GL11.glPopMatrix();
        GL11.glShadeModel(shadeModel);
        GL11.glPopAttrib();
    }

    private static float[] bounds(FontRenderer font, GlassesObjectEntry object) {
        float left = object.x;
        float top = object.y;
        float width = object.width;
        float height = object.height;
        if (object.type == GlassesObjectEntry.TEXT) {
            width = font.getStringWidth(object.text == null ? "" : object.text);
            height = 8.0F;
        } else if (object.type == GlassesObjectEntry.LINE) {
            left = Math.min(object.x, object.x2);
            top = Math.min(object.y, object.y2);
            width = Math.abs(object.x2 - object.x);
            height = Math.abs(object.y2 - object.y);
        } else if (object.points != null && object.points.length >= 4) {
            float minX = Float.MAX_VALUE;
            float minY = Float.MAX_VALUE;
            float maxX = -Float.MAX_VALUE;
            float maxY = -Float.MAX_VALUE;
            for (int i = 0; i + 1 < object.points.length; i += 2) {
                minX = Math.min(minX, object.points[i]);
                minY = Math.min(minY, object.points[i + 1]);
                maxX = Math.max(maxX, object.points[i]);
                maxY = Math.max(maxY, object.points[i + 1]);
            }
            left = minX;
            top = minY;
            width = maxX - minX;
            height = maxY - minY;
        } else if (object.type == GlassesObjectEntry.ITEM_ICON) {
            width = 16.0F;
            height = 16.0F;
        }
        return new float[] { left + anchorX(object, width), top + anchorY(object, height), width, height };
    }

    private static void drawTexture(Minecraft minecraft, GlassesObjectEntry object) {
        float left = object.x + anchorX(object, object.width);
        float top = object.y + anchorY(object, object.height);
        float right = left + object.width;
        float bottom = top + object.height;
        if (right <= left || bottom <= top) {
            return;
        }
        int tint = argb(object);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        boolean bound = false;
        if (object.textureId != null && !object.textureId.isEmpty()) {
            try {
                minecraft.getTextureManager()
                    .bindTexture(new ResourceLocation(object.textureId));
                bound = true;
            } catch (RuntimeException e) {
                // Missing or unreadable textures fall back to a magenta block instead of crashing the HUD.
                bound = false;
            }
        }
        if (bound) {
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            setColor(tint);
            GL11.glBegin(GL11.GL_QUADS);
            GL11.glTexCoord2f(0.0F, 0.0F);
            GL11.glVertex2f(left, top);
            GL11.glTexCoord2f(0.0F, 1.0F);
            GL11.glVertex2f(left, bottom);
            GL11.glTexCoord2f(1.0F, 1.0F);
            GL11.glVertex2f(right, bottom);
            GL11.glTexCoord2f(1.0F, 0.0F);
            GL11.glVertex2f(right, top);
            GL11.glEnd();
        } else {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glColor4f(1.0F, 0.0F, 1.0F, ((tint >>> 24) & 0xFF) / 255.0F);
            GL11.glBegin(GL11.GL_QUADS);
            GL11.glVertex2f(left, top);
            GL11.glVertex2f(left, bottom);
            GL11.glVertex2f(right, bottom);
            GL11.glVertex2f(right, top);
            GL11.glEnd();
        }
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopAttrib();
    }

    private static void drawGradientQuad(int left, int top, int right, int bottom, GlassesObjectEntry object) {
        int first = argb(object);
        int second = argb(object.color2, object.opacity2);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glBegin(GL11.GL_QUADS);
        setColor(first);
        if (object.gradient == 2) {
            GL11.glVertex2f(left, top);
            GL11.glVertex2f(right, top);
            setColor(second);
            GL11.glVertex2f(right, bottom);
            GL11.glVertex2f(left, bottom);
        } else {
            GL11.glVertex2f(left, top);
            GL11.glVertex2f(left, bottom);
            setColor(second);
            GL11.glVertex2f(right, bottom);
            GL11.glVertex2f(right, top);
        }
        GL11.glEnd();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopAttrib();
    }

    private static void setColor(int argb) {
        GL11.glColor4f(
            ((argb >> 16) & 0xFF) / 255.0F,
            ((argb >> 8) & 0xFF) / 255.0F,
            (argb & 0xFF) / 255.0F,
            ((argb >>> 24) & 0xFF) / 255.0F);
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

    private static void drawPolygon(GlassesObjectEntry object) {
        float[] points = object.points;
        if (points == null || points.length < 6) {
            return;
        }
        int color = argb(object);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(
            ((color >> 16) & 0xFF) / 255.0F,
            ((color >> 8) & 0xFF) / 255.0F,
            (color & 0xFF) / 255.0F,
            ((color >>> 24) & 0xFF) / 255.0F);
        int color2 = argb(object.color2, object.opacity2);
        GL11.glBegin(GL11.GL_TRIANGLE_FAN);
        int vertex = 0;
        for (int i = 0; i + 1 < points.length; i += 2) {
            if (vertex++ == 0) {
                GL11.glColor4f(
                    ((color >> 16) & 0xFF) / 255.0F,
                    ((color >> 8) & 0xFF) / 255.0F,
                    (color & 0xFF) / 255.0F,
                    ((color >>> 24) & 0xFF) / 255.0F);
            } else {
                GL11.glColor4f(
                    ((color2 >> 16) & 0xFF) / 255.0F,
                    ((color2 >> 8) & 0xFF) / 255.0F,
                    (color2 & 0xFF) / 255.0F,
                    ((color2 >>> 24) & 0xFF) / 255.0F);
            }
            GL11.glVertex2f(points[i], points[i + 1]);
        }
        GL11.glEnd();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopAttrib();
    }

    private static void drawLineStrip(GlassesObjectEntry object) {
        float[] points = object.points;
        if (points == null || points.length < 4) {
            return;
        }
        int color = argb(object);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(
            ((color >> 16) & 0xFF) / 255.0F,
            ((color >> 8) & 0xFF) / 255.0F,
            (color & 0xFF) / 255.0F,
            ((color >>> 24) & 0xFF) / 255.0F);
        GL11.glLineWidth(1.0F);
        int color2 = argb(object.color2, object.opacity2);
        GL11.glBegin(GL11.GL_LINE_STRIP);
        int vertex = 0;
        for (int i = 0; i + 1 < points.length; i += 2) {
            if (vertex++ == 0) {
                GL11.glColor4f(
                    ((color >> 16) & 0xFF) / 255.0F,
                    ((color >> 8) & 0xFF) / 255.0F,
                    (color & 0xFF) / 255.0F,
                    ((color >>> 24) & 0xFF) / 255.0F);
            } else {
                GL11.glColor4f(
                    ((color2 >> 16) & 0xFF) / 255.0F,
                    ((color2 >> 8) & 0xFF) / 255.0F,
                    (color2 & 0xFF) / 255.0F,
                    ((color2 >>> 24) & 0xFF) / 255.0F);
            }
            GL11.glVertex2f(points[i], points[i + 1]);
        }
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
        return argb(object.color, object.opacity);
    }

    private static int argb(int color, float opacity) {
        int alpha = Math.round(Math.max(0.0F, Math.min(1.0F, opacity)) * 255.0F);
        return (alpha << 24) | (color & 0xFFFFFF);
    }
}
