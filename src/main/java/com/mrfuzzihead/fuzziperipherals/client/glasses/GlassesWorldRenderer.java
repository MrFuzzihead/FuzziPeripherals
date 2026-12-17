package com.mrfuzzihead.fuzziperipherals.client.glasses;

import java.io.IOException;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.resources.IResource;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.client.glasses.GlassesUiGeometry.Quad;
import com.mrfuzzihead.fuzziperipherals.client.glasses.GlassesWorldFrameStyle.Part;
import com.mrfuzzihead.fuzziperipherals.client.glasses.GlassesWorldFrameStyle.Source;
import com.mrfuzzihead.fuzziperipherals.client.glasses.GlassesWorldRenderPlanner.CameraContext;
import com.mrfuzzihead.fuzziperipherals.client.glasses.GlassesWorldRenderPlanner.DrawItem;
import com.mrfuzzihead.fuzziperipherals.client.glasses.GlassesWorldRenderPlanner.RenderPlan;
import com.mrfuzzihead.fuzziperipherals.client.glasses.GlassesWorldRenderPlanner.SurfaceView;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesSlots;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesDrawOrder;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldEntry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldGeometry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldGeometry.Basis;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldGeometry.Vec3;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Renders glasses world-space objects during RenderWorldLastEvent. */
@SideOnly(Side.CLIENT)
public final class GlassesWorldRenderer {

    private static final FloatBuffer MODELVIEW_BUFFER = BufferUtils.createFloatBuffer(16);
    private static final int[][] BOX_FACES = { { 0, 1, 5, 4 }, { 2, 6, 7, 3 }, { 0, 1, 3, 2 }, { 4, 5, 7, 6 },
        { 0, 2, 6, 4 }, { 1, 3, 7, 5 } };

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        if (event == null || !Config.glassesEnabled || !Config.glassesWorldEnabled) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayer player = minecraft.thePlayer;
        EntityLivingBase viewEntity = minecraft.renderViewEntity;
        if (minecraft.theWorld == null || player == null || viewEntity == null) {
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
        float partialTicks = event.partialTicks;
        Vec3 cameraPosition = new Vec3(
            interpolate(viewEntity.lastTickPosX, viewEntity.posX, partialTicks),
            interpolate(viewEntity.lastTickPosY, viewEntity.posY, partialTicks),
            interpolate(viewEntity.lastTickPosZ, viewEntity.posZ, partialTicks));
        Basis cameraBasis = GlassesWorldGeometry.cameraBasisFromModelview(readModelview());
        double eyeY = interpolate(player.lastTickPosY, player.posY, partialTicks) + player.getEyeHeight();
        Vec3 wearerEye = new Vec3(
            interpolate(player.lastTickPosX, player.posX, partialTicks),
            eyeY,
            interpolate(player.lastTickPosZ, player.posZ, partialTicks));
        float headYaw = interpolate(player.prevRotationYaw, player.rotationYaw, partialTicks);
        float headPitch = interpolate(player.prevRotationPitch, player.rotationPitch, partialTicks);
        CameraContext camera = new CameraContext(cameraPosition, cameraBasis, wearerEye, headYaw, headPitch);
        List<SurfaceView> surfaces = new ArrayList<>();
        for (GlassesSurfaceType surfaceType : GlassesDrawOrder.SURFACE_ORDER) {
            List<GlassesWorldEntry> entries = ClientGlassesWorldState.getInterpolated(terminalId, surfaceType);
            if (!entries.isEmpty()) {
                surfaces.add(new SurfaceView(surfaceType, entries));
            }
        }
        if (surfaces.isEmpty()) {
            return;
        }
        int dimension = player.worldObj == null ? 0 : player.worldObj.provider.dimensionId;
        RenderPlan plan = GlassesWorldRenderPlanner.plan(
            surfaces,
            camera,
            dimension,
            Config.glassesWorldMaxRange,
            Config.glassesWorldFade,
            Config.glassesMaxWorldObjects);
        if (plan.isEmpty()) {
            return;
        }
        renderPlan(minecraft, font, plan, cameraPosition);
    }

    private static float[] readModelview() {
        MODELVIEW_BUFFER.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, MODELVIEW_BUFFER);
        MODELVIEW_BUFFER.rewind();
        float[] matrix = new float[16];
        MODELVIEW_BUFFER.get(matrix);
        return matrix;
    }

    private static double interpolate(double previous, double current, float partialTicks) {
        return previous + (current - previous) * partialTicks;
    }

    private static float interpolate(float previous, float current, float partialTicks) {
        return previous + (current - previous) * partialTicks;
    }

    private static void renderPlan(Minecraft minecraft, FontRenderer font, RenderPlan plan, Vec3 cameraPosition) {
        int previousMatrixMode = GL11.glGetInteger(GL11.GL_MATRIX_MODE);
        int previousTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        try {
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_FOG);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            renderBatch(minecraft, font, plan.opaque, cameraPosition, true, true);
            renderBatch(minecraft, font, plan.translucent, cameraPosition, true, false);
            renderBatch(minecraft, font, plan.depthDisabled, cameraPosition, false, false);
        } finally {
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glLineWidth(1.0F);
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glPopMatrix();
            GL11.glPopAttrib();
            GL11.glMatrixMode(previousMatrixMode);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, previousTexture);
        }
    }

    private static void renderBatch(Minecraft minecraft, FontRenderer font, List<DrawItem> items, Vec3 cameraPosition,
        boolean depthTest, boolean depthMask) {
        if (items.isEmpty()) {
            return;
        }
        if (depthTest) {
            GL11.glEnable(GL11.GL_DEPTH_TEST);
        } else {
            GL11.glDisable(GL11.GL_DEPTH_TEST);
        }
        GL11.glDepthMask(depthMask);
        for (DrawItem item : items) {
            int type = item.entry.type;
            if (type == GlassesWorldEntry.WORLD_BOX) {
                drawBox(item, cameraPosition);
            } else if (type == GlassesWorldEntry.WORLD_LINE) {
                drawLine(item, cameraPosition);
            } else if (type == GlassesWorldEntry.WORLD_FRAME) {
                drawFrame(minecraft, font, item, cameraPosition, depthMask);
            }
        }
    }

    private static void drawBox(DrawItem item, Vec3 cameraPosition) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        Vec3[] corners = item.geometry;
        if (corners == null || corners.length < 8) {
            return;
        }
        GL11.glBegin(GL11.GL_QUADS);
        for (int face = 0; face < BOX_FACES.length; face++) {
            int rgb = GlassesWorldAppearance.shade(item.entry.color, GlassesWorldAppearance.boxFaceShade(face));
            setColor(GlassesWorldAppearance.argb(rgb, item.opacity));
            for (int vertex : BOX_FACES[face]) {
                float[] relative = GlassesWorldGeometry.cameraRelativeFloat(corners[vertex], cameraPosition);
                GL11.glVertex3f(relative[0], relative[1], relative[2]);
            }
        }
        GL11.glEnd();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void drawLine(DrawItem item, Vec3 cameraPosition) {
        if (item.geometry == null || item.geometry.length < 2) {
            return;
        }
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        setColor(GlassesWorldAppearance.argb(item.entry.color, item.opacity));
        GL11.glLineWidth(GlassesWorldAppearance.lineWidth(item.entry.thickness, (float) item.scale));
        float[] start = GlassesWorldGeometry.cameraRelativeFloat(item.geometry[0], cameraPosition);
        float[] end = GlassesWorldGeometry.cameraRelativeFloat(item.geometry[1], cameraPosition);
        GL11.glBegin(GL11.GL_LINES);
        GL11.glVertex3f(start[0], start[1], start[2]);
        GL11.glVertex3f(end[0], end[1], end[2]);
        GL11.glEnd();
        GL11.glLineWidth(1.0F);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void drawFrame(Minecraft minecraft, FontRenderer font, DrawItem item, Vec3 cameraPosition,
        boolean depthMask) {
        GlassesWorldEntry entry = item.entry;
        Vec3[] corners = item.geometry;
        if (corners == null || corners.length < 4) {
            return;
        }
        drawSolidQuad(corners, cameraPosition, GlassesWorldAppearance.frameBackdropColor(entry, item.opacity));
        boolean textured = entry.textureId != null && !entry.textureId.isEmpty();
        if (textured) {
            if (!drawTexturedQuad(minecraft, entry, item, corners, cameraPosition)) {
                drawSolidQuad(corners, cameraPosition, GlassesWorldAppearance.frameFallbackColor(entry, item.opacity));
            }
        }
        boolean hasText = entry.text != null && !entry.text.isEmpty();
        int textWidth = hasText ? font.getStringWidth(entry.text) : 0;
        boolean atlasBound = GlassesUiTextures.bind(minecraft);
        List<Part> parts = atlasBound ? GlassesWorldFrameStyle.build(entry, item.opacity, textWidth, textured, true)
            : Collections.emptyList();
        if (!parts.isEmpty() || hasText) {
            boolean polygonOffset = item.batch != GlassesWorldAppearance.Batch.DEPTH_DISABLED;
            if (polygonOffset) {
                GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
                GL11.glPolygonOffset(-1.0F, -1.0F);
            }
            GL11.glDepthMask(false);
            try {
                if (!parts.isEmpty()) {
                    drawFrameStyle(parts, item, corners, cameraPosition);
                }
                if (hasText) {
                    drawFrameText(font, item, cameraPosition);
                }
            } finally {
                GL11.glDepthMask(depthMask);
                if (polygonOffset) {
                    GL11.glPolygonOffset(0.0F, 0.0F);
                    GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
                }
            }
        }
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void drawFrameStyle(List<Part> parts, DrawItem item, Vec3[] corners, Vec3 cameraPosition) {
        GlassesWorldEntry entry = item.entry;
        double frameWidth = entry.width;
        double frameHeight = entry.height;
        for (Part part : parts) {
            if (part == null) {
                continue;
            }
            setColor(part.argb);
            if (part.source == Source.SOLID) {
                GL11.glDisable(GL11.GL_TEXTURE_2D);
                drawMappedSolidPart(part, corners, frameWidth, frameHeight, cameraPosition);
            } else {
                GL11.glEnable(GL11.GL_TEXTURE_2D);
                List<Quad> quads = GlassesUiGeometry
                    .nineSlice(part.left, part.top, part.width(), part.height(), part.region);
                if (!quads.isEmpty()) {
                    GL11.glBegin(GL11.GL_QUADS);
                    for (Quad quad : quads) {
                        emitMappedFrameVertex(
                            corners,
                            frameWidth,
                            frameHeight,
                            quad.x0,
                            quad.y1,
                            quad.u0,
                            quad.v1,
                            cameraPosition);
                        emitMappedFrameVertex(
                            corners,
                            frameWidth,
                            frameHeight,
                            quad.x1,
                            quad.y1,
                            quad.u1,
                            quad.v1,
                            cameraPosition);
                        emitMappedFrameVertex(
                            corners,
                            frameWidth,
                            frameHeight,
                            quad.x1,
                            quad.y0,
                            quad.u1,
                            quad.v0,
                            cameraPosition);
                        emitMappedFrameVertex(
                            corners,
                            frameWidth,
                            frameHeight,
                            quad.x0,
                            quad.y0,
                            quad.u0,
                            quad.v0,
                            cameraPosition);
                    }
                    GL11.glEnd();
                }
            }
        }
    }

    private static void drawMappedSolidPart(Part part, Vec3[] corners, double frameWidth, double frameHeight,
        Vec3 cameraPosition) {
        GL11.glBegin(GL11.GL_QUADS);
        emitMappedFrameVertex(corners, frameWidth, frameHeight, part.left, part.bottom, 0.0F, 0.0F, cameraPosition);
        emitMappedFrameVertex(corners, frameWidth, frameHeight, part.right, part.bottom, 0.0F, 0.0F, cameraPosition);
        emitMappedFrameVertex(corners, frameWidth, frameHeight, part.right, part.top, 0.0F, 0.0F, cameraPosition);
        emitMappedFrameVertex(corners, frameWidth, frameHeight, part.left, part.top, 0.0F, 0.0F, cameraPosition);
        GL11.glEnd();
    }

    private static void emitMappedFrameVertex(Vec3[] corners, double frameWidth, double frameHeight, float pixelX,
        float pixelY, float u, float v, Vec3 cameraPosition) {
        Vec3 world = GlassesWorldFrameStyle.mapFramePoint(corners, frameWidth, frameHeight, pixelX, pixelY);
        float[] relative = GlassesWorldGeometry.cameraRelativeFloat(world, cameraPosition);
        GL11.glTexCoord2f(u, v);
        GL11.glVertex3f(relative[0], relative[1], relative[2]);
    }

    private static void drawSolidQuad(Vec3[] corners, Vec3 cameraPosition, int argb) {
        if (((argb >>> 24) & 0xFF) == 0) {
            return;
        }
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        setColor(argb);
        GL11.glBegin(GL11.GL_QUADS);
        for (int i = 0; i < 4; i++) {
            float[] relative = GlassesWorldGeometry.cameraRelativeFloat(corners[i], cameraPosition);
            GL11.glVertex3f(relative[0], relative[1], relative[2]);
        }
        GL11.glEnd();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static boolean drawTexturedQuad(Minecraft minecraft, GlassesWorldEntry entry, DrawItem item, Vec3[] corners,
        Vec3 cameraPosition) {
        ResourceLocation resource;
        try {
            resource = new ResourceLocation(entry.textureId);
        } catch (RuntimeException invalid) {
            return false;
        }
        if (!resourceExists(minecraft, resource)) {
            return false;
        }
        try {
            minecraft.getTextureManager()
                .bindTexture(resource);
        } catch (RuntimeException missing) {
            return false;
        }
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        setColor(GlassesWorldAppearance.frameTextureTint(entry, item.opacity));
        float[][] uvs = { { 0.0F, 1.0F }, { 1.0F, 1.0F }, { 1.0F, 0.0F }, { 0.0F, 0.0F } };
        GL11.glBegin(GL11.GL_QUADS);
        for (int i = 0; i < 4; i++) {
            float[] relative = GlassesWorldGeometry.cameraRelativeFloat(corners[i], cameraPosition);
            GL11.glTexCoord2f(uvs[i][0], uvs[i][1]);
            GL11.glVertex3f(relative[0], relative[1], relative[2]);
        }
        GL11.glEnd();
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        return true;
    }

    private static boolean resourceExists(Minecraft minecraft, ResourceLocation resource) {
        try {
            IResource loaded = minecraft.getResourceManager()
                .getResource(resource);
            try (InputStream stream = loaded.getInputStream()) {
                return stream != null;
            }
        } catch (IOException | RuntimeException missing) {
            return false;
        }
    }

    private static void drawFrameText(FontRenderer font, DrawItem item, Vec3 cameraPosition) {
        GlassesWorldEntry entry = item.entry;
        Vec3[] corners = item.geometry;
        Vec3 center = new Vec3(
            (corners[0].x + corners[1].x + corners[2].x + corners[3].x) * 0.25D,
            (corners[0].y + corners[1].y + corners[2].y + corners[3].y) * 0.25D,
            (corners[0].z + corners[1].z + corners[2].z + corners[3].z) * 0.25D);
        float[] relative = GlassesWorldGeometry.cameraRelativeFloat(center, cameraPosition);
        int textWidth = font.getStringWidth(entry.text);
        int color = GlassesWorldAppearance.frameTextColor(entry, item.opacity);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_TEXTURE_BIT);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(relative[0], relative[1], relative[2]);
            float[] matrix = { (float) item.basis.right.x, (float) item.basis.right.y, (float) item.basis.right.z, 0.0F,
                (float) item.basis.up.x, (float) item.basis.up.y, (float) item.basis.up.z, 0.0F,
                (float) item.basis.forward.x, (float) item.basis.forward.y, (float) item.basis.forward.z, 0.0F, 0.0F,
                0.0F, 0.0F, 1.0F };
            FloatBuffer matrixBuffer = BufferUtils.createFloatBuffer(16);
            matrixBuffer.put(matrix)
                .flip();
            GL11.glMultMatrix(matrixBuffer);
            float scale = (float) item.scale;
            GL11.glScalef(scale, -scale, 1.0F);
            // FontRenderer binds its font texture per glyph but does not enable texturing itself; the world pass
            // leaves GL_TEXTURE_2D disabled after drawing untextured geometry.
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            font.drawString(entry.text, -textWidth / 2, -font.FONT_HEIGHT / 2, color);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        } finally {
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private static void setColor(int argb) {
        GL11.glColor4f(
            ((argb >> 16) & 0xFF) / 255.0F,
            ((argb >> 8) & 0xFF) / 255.0F,
            (argb & 0xFF) / 255.0F,
            ((argb >>> 24) & 0xFF) / 255.0F);
    }
}
