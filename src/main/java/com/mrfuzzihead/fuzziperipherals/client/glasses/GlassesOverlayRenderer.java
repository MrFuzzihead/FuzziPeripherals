package com.mrfuzzihead.fuzziperipherals.client.glasses;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
import org.lwjgl.opengl.GL14;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesMessage;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesSlots;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWidgetFocus;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesCoordinates;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesDrawOrder;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesGeometry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesObjectEntry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesPaint;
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
        renderForCurrentPlayer(null, null);
    }

    /**
     * Render the current player's surface with capture-screen hover/pressed widget feedback. HUD callers pass nulls.
     */
    public static void renderForCurrentPlayer(GlassesWidgetFocus hovered, GlassesWidgetFocus pressed) {
        renderForCurrentPlayer(hovered, pressed, null, null);
    }

    /**
     * Render the current player's surface with capture-screen hover/pressed and active text-editor feedback.
     */
    public static void renderForCurrentPlayer(GlassesWidgetFocus hovered, GlassesWidgetFocus pressed,
        GlassesWidgetFocus editorFocus, GlassesTextEdit editor) {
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
        boolean anyTyped = false;
        for (GlassesSurfaceType surfaceType : GlassesDrawOrder.SURFACE_ORDER) {
            if (ClientGlassesState.getTyped(terminalId, surfaceType) != null) {
                anyTyped = true;
                break;
            }
        }
        if (!anyTyped) {
            renderLegacyText(minecraft, terminalId, font);
        } else {
            ScaledResolution resolution = new ScaledResolution(
                minecraft,
                minecraft.displayWidth,
                minecraft.displayHeight);
            for (GlassesSurfaceType surfaceType : GlassesDrawOrder.SURFACE_ORDER) {
                GlassesTypedSnapshot snapshot = ClientGlassesState.getTyped(terminalId, surfaceType);
                if (snapshot != null) {
                    renderSurface(minecraft, font, snapshot, resolution, hovered, pressed, editorFocus, editor);
                }
            }
        }
        renderMessages(minecraft, font, terminalId);
    }

    private static void renderSurface(Minecraft minecraft, FontRenderer font, GlassesTypedSnapshot snapshot,
        ScaledResolution resolution, GlassesWidgetFocus hovered, GlassesWidgetFocus pressed,
        GlassesWidgetFocus editorFocus, GlassesTextEdit editor) {
        Set<Integer> ids = new HashSet<>();
        for (GlassesObjectEntry object : snapshot.objects) {
            ids.add(object.id);
        }
        Map<Integer, List<GlassesObjectEntry>> children = new HashMap<>();
        List<GlassesObjectEntry> roots = new ArrayList<>();
        for (GlassesObjectEntry object : snapshot.objects) {
            if (object.parentId == 0 || !ids.contains(object.parentId)) {
                roots.add(object);
            } else {
                children.computeIfAbsent(object.parentId, key -> new ArrayList<>())
                    .add(object);
            }
        }
        Comparator<GlassesObjectEntry> order = GlassesDrawOrder.OBJECT_ORDER;
        roots.sort(order);
        for (List<GlassesObjectEntry> list : children.values()) {
            list.sort(order);
        }
        Transform origin = new Transform(0.0F, 0.0F, 0.0F);
        Viewport viewport = new Viewport(resolution, snapshot.relativeWidth, snapshot.relativeHeight);
        boolean scaled = viewport.scaleX != 1.0F || viewport.scaleY != 1.0F;
        if (scaled) {
            // One transform for the whole tree: children, anchors, rotations and clips stay in virtual space.
            GL11.glPushMatrix();
            GL11.glScalef(viewport.scaleX, viewport.scaleY, 1.0F);
        }
        for (GlassesObjectEntry root : roots) {
            renderNode(
                minecraft,
                font,
                GlassesCoordinates.resolveRootEntry(root, snapshot.relativeWidth, snapshot.relativeHeight),
                children,
                1.0F,
                origin,
                null,
                viewport,
                snapshot.terminalId,
                snapshot.surfaceType,
                hovered,
                pressed,
                editorFocus,
                editor);
        }
        if (scaled) {
            GL11.glPopMatrix();
        }
    }

    private static void renderNode(Minecraft minecraft, FontRenderer font, GlassesObjectEntry object,
        Map<Integer, List<GlassesObjectEntry>> children, float inheritedOpacity, Transform transform,
        Rect inheritedClip, Viewport viewport, long terminalId, GlassesSurfaceType surfaceType,
        GlassesWidgetFocus hovered, GlassesWidgetFocus pressed, GlassesWidgetFocus editorFocus,
        GlassesTextEdit editor) {
        if (!object.visible) {
            return;
        }
        if (object.type == GlassesObjectEntry.GROUP) {
            float opacity = GlassesPaint.opacity(object.opacity, inheritedOpacity);
            Transform childTransform = transform.child(object.x, object.y, object.rotation);
            Rect clip = inheritedClip;
            if (object.clip) {
                Rect frame = childTransform.bounds(0.0F, 0.0F, object.width, object.height);
                clip = inheritedClip == null ? frame : inheritedClip.intersect(frame);
                if (clip == null || clip.isEmpty()) {
                    return;
                }
            }
            GL11.glPushMatrix();
            GL11.glTranslatef(object.x, object.y, 0.0F);
            if (object.rotation != 0.0F) {
                GL11.glRotatef(object.rotation, 0.0F, 0.0F, 1.0F);
            }
            boolean scissor = object.clip;
            if (scissor) {
                GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_SCISSOR_BIT);
                applyScissor(clip, minecraft, viewport);
            }
            List<GlassesObjectEntry> list = children.get(object.id);
            if (list != null) {
                for (GlassesObjectEntry child : list) {
                    renderNode(
                        minecraft,
                        font,
                        child,
                        children,
                        opacity,
                        childTransform,
                        clip,
                        viewport,
                        terminalId,
                        surfaceType,
                        hovered,
                        pressed,
                        editorFocus,
                        editor);
                }
            }
            if (scissor) {
                GL11.glPopAttrib();
            }
            GL11.glPopMatrix();
            return;
        }
        renderObject(
            minecraft,
            font,
            object,
            inheritedOpacity,
            terminalId,
            surfaceType,
            hovered,
            pressed,
            editorFocus,
            editor);
    }

    /**
     * Scissor rectangles are framebuffer pixels, so they bypass the GL scale matrix: convert virtual bounds through
     * the viewport scale and the GUI scale factor explicitly.
     */
    private static void applyScissor(Rect rect, Minecraft minecraft, Viewport viewport) {
        int scale = Math.max(1, viewport.resolution.getScaleFactor());
        float pixelScaleX = viewport.scaleX * scale;
        float pixelScaleY = viewport.scaleY * scale;
        int left = (int) Math.floor(rect.left * pixelScaleX);
        int right = (int) Math.ceil(rect.right * pixelScaleX);
        int top = (int) Math.floor(rect.top * pixelScaleY);
        int bottom = (int) Math.ceil(rect.bottom * pixelScaleY);
        int x = Math.max(0, left);
        int y = Math.max(0, minecraft.displayHeight - bottom);
        int width = Math.min(minecraft.displayWidth, right) - x;
        int height = Math.min(minecraft.displayHeight, bottom) - Math.max(0, top);
        if (width <= 0 || height <= 0) {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            return;
        }
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(x, y, width, height);
    }

    private static final class Viewport {

        private final ScaledResolution resolution;
        private final float scaleX;
        private final float scaleY;

        private Viewport(ScaledResolution resolution, int relativeWidth, int relativeHeight) {
            this.resolution = resolution;
            this.scaleX = GlassesCoordinates.scaleX(relativeWidth, resolution.getScaledWidth());
            this.scaleY = GlassesCoordinates.scaleY(relativeHeight, resolution.getScaledHeight());
        }
    }

    private static final class Transform {

        private final float originX;
        private final float originY;
        private final float angle;

        private Transform(float originX, float originY, float angle) {
            this.originX = originX;
            this.originY = originY;
            this.angle = angle;
        }

        private Transform child(float x, float y, float rotation) {
            double radians = Math.toRadians(angle);
            double cos = Math.cos(radians);
            double sin = Math.sin(radians);
            return new Transform(
                (float) (originX + x * cos - y * sin),
                (float) (originY + x * sin + y * cos),
                angle + rotation);
        }

        private Rect bounds(float x, float y, float width, float height) {
            double radians = Math.toRadians(angle);
            double cos = Math.cos(radians);
            double sin = Math.sin(radians);
            float minX = Float.MAX_VALUE;
            float minY = Float.MAX_VALUE;
            float maxX = -Float.MAX_VALUE;
            float maxY = -Float.MAX_VALUE;
            float[][] corners = { { x, y }, { x + width, y }, { x + width, y + height }, { x, y + height } };
            for (float[] corner : corners) {
                float mappedX = (float) (originX + corner[0] * cos - corner[1] * sin);
                float mappedY = (float) (originY + corner[0] * sin + corner[1] * cos);
                minX = Math.min(minX, mappedX);
                minY = Math.min(minY, mappedY);
                maxX = Math.max(maxX, mappedX);
                maxY = Math.max(maxY, mappedY);
            }
            return new Rect(minX, minY, maxX, maxY);
        }
    }

    private static final class Rect {

        private final float left;
        private final float top;
        private final float right;
        private final float bottom;

        private Rect(float left, float top, float right, float bottom) {
            this.left = left;
            this.top = top;
            this.right = right;
            this.bottom = bottom;
        }

        private Rect intersect(Rect other) {
            return new Rect(
                Math.max(left, other.left),
                Math.max(top, other.top),
                Math.min(right, other.right),
                Math.min(bottom, other.bottom));
        }

        private boolean isEmpty() {
            return right <= left || bottom <= top;
        }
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

    private static void renderObject(Minecraft minecraft, FontRenderer font, GlassesObjectEntry object,
        float inheritedOpacity, long terminalId, GlassesSurfaceType surfaceType, GlassesWidgetFocus hovered,
        GlassesWidgetFocus pressed, GlassesWidgetFocus editorFocus, GlassesTextEdit editor) {
        if (object.type == GlassesObjectEntry.GROUP) {
            return;
        }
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
                argb(object, inheritedOpacity));
        } else if (object.type == GlassesObjectEntry.BOX) {
            int x = (int) (object.x + anchorX(object, object.width));
            int y = (int) (object.y + anchorY(object, object.height));
            Gui.drawRect(x, y, x + (int) object.width, y + (int) object.height, argb(object, inheritedOpacity));
        } else if (object.type == GlassesObjectEntry.LINE) {
            drawLine(object, inheritedOpacity);
        } else if (object.type == GlassesObjectEntry.GRADIENT_BOX) {
            int x = (int) (object.x + anchorX(object, object.width));
            int y = (int) (object.y + anchorY(object, object.height));
            int right = x + (int) object.width;
            int bottom = y + (int) object.height;
            drawGradientQuad(x, y, right, bottom, object, inheritedOpacity);
        } else if (object.type == GlassesObjectEntry.FLUID_ICON) {
            Fluid fluid = FluidRegistry.getFluid(object.fluidId);
            int color = fluid == null ? object.color : fluid.getColor();
            int x = (int) (object.x + anchorX(object, object.width));
            int y = (int) (object.y + anchorY(object, object.height));
            Gui.drawRect(x, y, x + (int) object.width, y + (int) object.height, argb(color, inheritedOpacity));
        } else if (object.type == GlassesObjectEntry.TEXTURE) {
            drawTexture(minecraft, object, inheritedOpacity);
        } else if (object.type == GlassesObjectEntry.BUTTON) {
            drawWidget(
                minecraft,
                font,
                object,
                inheritedOpacity,
                terminalId,
                surfaceType,
                false,
                hovered,
                pressed,
                editorFocus,
                editor);
        } else if (object.type == GlassesObjectEntry.TEXT_FIELD) {
            drawWidget(
                minecraft,
                font,
                object,
                inheritedOpacity,
                terminalId,
                surfaceType,
                true,
                hovered,
                pressed,
                editorFocus,
                editor);
        } else if (object.type == GlassesObjectEntry.TRIANGLE || object.type == GlassesObjectEntry.GRADIENT_TRIANGLE
            || object.type == GlassesObjectEntry.QUAD
            || object.type == GlassesObjectEntry.GRADIENT_QUAD
            || object.type == GlassesObjectEntry.POLYGON
            || object.type == GlassesObjectEntry.GRADIENT_POLYGON) {
                drawPolygon(object, inheritedOpacity);
            } else
            if (object.type == GlassesObjectEntry.LINE_STRIP || object.type == GlassesObjectEntry.GRADIENT_LINE_STRIP) {
                drawLineStrip(object, inheritedOpacity);
            } else if (object.type == GlassesObjectEntry.ITEM_ICON) {
                Item item = (Item) Item.itemRegistry.getObject(object.itemId);
                if (item != null) {
                    drawItemIcon(minecraft, font, object, item, inheritedOpacity);
                }
            }
        GL11.glPopMatrix();
        GL11.glShadeModel(shadeModel);
        GL11.glPopAttrib();
    }

    private static void drawWidget(Minecraft minecraft, FontRenderer font, GlassesObjectEntry object,
        float inheritedOpacity, long terminalId, GlassesSurfaceType surfaceType, boolean textField,
        GlassesWidgetFocus hovered, GlassesWidgetFocus pressed, GlassesWidgetFocus editorFocus,
        GlassesTextEdit editor) {
        GlassesUiTheme.WidgetState state = GlassesWidgetAppearance
            .resolveState(terminalId, surfaceType, object, hovered, pressed);
        boolean focused = GlassesWidgetAppearance.isFocused(terminalId, surfaceType, object);
        String displayText = GlassesWidgetAppearance.displayText(terminalId, surfaceType, object);
        boolean placeholderVisible = GlassesWidgetAppearance.showPlaceholder(object, state, displayText);
        boolean activeEditor = textField && editor != null
            && editorFocus != null
            && editorFocus.matches(terminalId, surfaceType, object.id);
        if (GlassesUiRenderer.drawWidget(
            minecraft,
            font,
            object,
            inheritedOpacity,
            state,
            focused,
            displayText,
            placeholderVisible,
            activeEditor,
            activeEditor ? editor.getCaret() : -1,
            activeEditor ? editor.getAnchor() : -1)) {
            return;
        }
        drawFlatWidget(minecraft, font, object, inheritedOpacity, terminalId, surfaceType, textField);
    }

    private static void drawFlatWidget(Minecraft minecraft, FontRenderer font, GlassesObjectEntry object,
        float inheritedOpacity, long terminalId, GlassesSurfaceType surfaceType, boolean textField) {
        float left = object.x + anchorX(object, object.width);
        float top = object.y + anchorY(object, object.height);
        int x = Math.round(left);
        int y = Math.round(top);
        int width = Math.round(object.width);
        int height = Math.round(object.height);
        if (width <= 0 || height <= 0) {
            return;
        }
        Gui.drawRect(x, y, x + width, y + height, GlassesWidgetAppearance.backgroundColor(object, inheritedOpacity));
        int disabledOverlay = GlassesWidgetAppearance.disabledOverlayColor(object, inheritedOpacity);
        if ((disabledOverlay >>> 24) != 0) {
            Gui.drawRect(x, y, x + width, y + height, disabledOverlay);
        }
        int activeOverlay = GlassesWidgetAppearance
            .activeOverlayColor(terminalId, surfaceType, object, inheritedOpacity);
        if ((activeOverlay >>> 24) != 0) {
            Gui.drawRect(x, y, x + width, y + height, activeOverlay);
        }
        String text = GlassesWidgetAppearance.displayText(terminalId, surfaceType, object);
        int padding = 2;
        int maxTextWidth = Math.max(0, width - padding * 2);
        String clipped = font.trimStringToWidth(text, maxTextWidth);
        int labelColor = GlassesWidgetAppearance.labelColor(object, inheritedOpacity);
        int textY = y + Math.max(0, (height - font.FONT_HEIGHT) / 2);
        font.drawString(clipped, x + padding, textY, labelColor);
        boolean focused = textField && GlassesWidgetAppearance.isFocused(terminalId, surfaceType, object);
        if (focused) {
            int cursorX = x + padding + font.getStringWidth(clipped) + 1;
            cursorX = Math.min(x + width - padding, cursorX);
            Gui.drawRect(cursorX, y + 2, cursorX + 1, y + height - 2, labelColor);
        }
        int border = GlassesWidgetAppearance.borderColor(terminalId, surfaceType, object, inheritedOpacity);
        if ((border >>> 24) != 0) {
            drawWidgetBorder(x, y, width, height, border);
        } else if (textField) {
            drawWidgetBorder(
                x,
                y,
                width,
                height,
                com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesPaint.argb(
                    0x000000,
                    com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesPaint
                        .opacity(object, inheritedOpacity) * 0.6F));
        }
    }

    private static void drawWidgetBorder(int x, int y, int width, int height, int color) {
        Gui.drawRect(x, y, x + width, y + 1, color);
        Gui.drawRect(x, y + height - 1, x + width, y + height, color);
        Gui.drawRect(x, y, x + 1, y + height, color);
        Gui.drawRect(x + width - 1, y, x + width, y + height, color);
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
            float[] pointBounds = GlassesGeometry.pointBounds(object.points);
            left = pointBounds[0];
            top = pointBounds[1];
            width = pointBounds[2];
            height = pointBounds[3];
        } else if (object.type == GlassesObjectEntry.ITEM_ICON) {
            width = 16.0F;
            height = 16.0F;
        }
        return new float[] { left + anchorX(object, width), top + anchorY(object, height), width, height };
    }

    /**
     * Render a 16px item icon with the composed opacity applied through constant-alpha blending. RenderItem resets
     * the current colour for its own model passes, so a plain {@code glColor4f} alpha would be lost.
     */
    private static void drawItemIcon(Minecraft minecraft, FontRenderer font, GlassesObjectEntry object, Item item,
        float inheritedOpacity) {
        float alpha = GlassesPaint.opacity(object, inheritedOpacity);
        if (alpha <= 0.0F) {
            return;
        }
        int x = (int) (object.x + anchorX(object, 16));
        int y = (int) (object.y + anchorY(object, 16));
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        if (alpha < 1.0F) {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_CONSTANT_ALPHA, GL11.GL_ONE_MINUS_CONSTANT_ALPHA);
            GL14.glBlendColor(0.0F, 0.0F, 0.0F, alpha);
        }
        ITEM_RENDERER.renderItemAndEffectIntoGUI(
            font,
            minecraft.getTextureManager(),
            new ItemStack(item, 1, object.damage),
            x,
            y);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopAttrib();
    }

    private static void drawTexture(Minecraft minecraft, GlassesObjectEntry object, float inheritedOpacity) {
        float left = object.x + anchorX(object, object.width);
        float top = object.y + anchorY(object, object.height);
        float right = left + object.width;
        float bottom = top + object.height;
        if (right <= left || bottom <= top) {
            return;
        }
        int tint = argb(object, inheritedOpacity);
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

    private static void drawGradientQuad(int left, int top, int right, int bottom, GlassesObjectEntry object,
        float inheritedOpacity) {
        int first = argb(object, inheritedOpacity);
        int second = argb(object.color2, object.opacity2 * inheritedOpacity);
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

    private static void drawLine(GlassesObjectEntry object, float inheritedOpacity) {
        float minX = Math.min(object.x, object.x2);
        float maxX = Math.max(object.x, object.x2);
        float minY = Math.min(object.y, object.y2);
        float maxY = Math.max(object.y, object.y2);
        int x1 = (int) (object.x + anchorX(object, maxX - minX));
        int y1 = (int) (object.y + anchorY(object, maxY - minY));
        int x2 = (int) (object.x2 + anchorX(object, maxX - minX));
        int y2 = (int) (object.y2 + anchorY(object, maxY - minY));
        int color = argb(object, inheritedOpacity);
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

    private static void drawPolygon(GlassesObjectEntry object, float inheritedOpacity) {
        float[] points = object.points;
        if (points == null || points.length < 6) {
            return;
        }
        float[] pointBounds = GlassesGeometry.pointBounds(points);
        float offsetX = anchorX(object, pointBounds[2]);
        float offsetY = anchorY(object, pointBounds[3]);
        int color = argb(object, inheritedOpacity);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(
            ((color >> 16) & 0xFF) / 255.0F,
            ((color >> 8) & 0xFF) / 255.0F,
            (color & 0xFF) / 255.0F,
            ((color >>> 24) & 0xFF) / 255.0F);
        int color2 = argb(object.color2, object.opacity2 * inheritedOpacity);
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
            GL11.glVertex2f(points[i] + offsetX, points[i + 1] + offsetY);
        }
        GL11.glEnd();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopAttrib();
    }

    private static void drawLineStrip(GlassesObjectEntry object, float inheritedOpacity) {
        float[] points = object.points;
        if (points == null || points.length < 4) {
            return;
        }
        float[] pointBounds = GlassesGeometry.pointBounds(points);
        float offsetX = anchorX(object, pointBounds[2]);
        float offsetY = anchorY(object, pointBounds[3]);
        int color = argb(object, inheritedOpacity);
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
        int color2 = argb(object.color2, object.opacity2 * inheritedOpacity);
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
            GL11.glVertex2f(points[i] + offsetX, points[i + 1] + offsetY);
        }
        GL11.glEnd();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopAttrib();
    }

    private static float anchorX(GlassesObjectEntry object, float width) {
        return GlassesGeometry.anchorOffsetX(object.anchorX, width);
    }

    private static float anchorY(GlassesObjectEntry object, float height) {
        return GlassesGeometry.anchorOffsetY(object.anchorY, height);
    }

    private static int argb(GlassesObjectEntry object, float inheritedOpacity) {
        return argb(object.color, GlassesPaint.opacity(object, inheritedOpacity));
    }

    private static int argb(int color, float opacity) {
        return GlassesPaint.argb(color, opacity);
    }
}
