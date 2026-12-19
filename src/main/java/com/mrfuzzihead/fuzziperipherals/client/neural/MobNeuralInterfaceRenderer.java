package com.mrfuzzihead.fuzziperipherals.client.neural;

import java.lang.reflect.Field;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelQuadruped;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Timer;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.world.WorldEvent;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Renders a mob-attached Neural Interface on the entity's head using the shared worn model. */
@SideOnly(Side.CLIENT)
public final class MobNeuralInterfaceRenderer {

    private static final float MODEL_SCALE = 0.0625F;

    @SubscribeEvent
    public void onRenderLivingPost(RenderLivingEvent.Post event) {
        if (event == null || event.entity == null || event.entity instanceof EntityPlayer) {
            return;
        }
        EntityLivingBase entity = event.entity;
        if (!NeuralAttachmentClientState.isAttached(entity.getEntityId()) || entity.isDead) {
            return;
        }
        if (entity.isInvisible()) {
            return;
        }
        float partialTicks = 0.0F;
        try {
            Minecraft minecraft = Minecraft.getMinecraft();
            if (minecraft != null) {
                Timer timer = cpw.mods.fml.relauncher.ReflectionHelper
                    .getPrivateValue(Minecraft.class, minecraft, "timer", "field_71428_T");
                if (timer != null) {
                    partialTicks = timer.renderPartialTicks;
                }
            }
        } catch (RuntimeException ignored) {
            partialTicks = 0.0F;
        }
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_LIGHTING_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
            GL11.glPolygonOffset(1.0F, 1.0F);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(ModelNeuralInterface.TEXTURE);
            float bodyYaw = interpolateAngle(entity.prevRenderYawOffset, entity.renderYawOffset, partialTicks);
            float headYaw = interpolateAngle(entity.prevRotationYawHead, entity.rotationYawHead, partialTicks);
            float headPitch = entity.prevRotationPitch
                + (entity.rotationPitch - entity.prevRotationPitch) * partialTicks;
            ModelBase mainModel = mainModel(event.renderer);
            ModelQuadruped quadruped = mainModel instanceof ModelQuadruped ? (ModelQuadruped) mainModel : null;
            float bodyScale = quadruped != null ? 1.0F : Math.max(0.35F, Math.min(1.6F, entity.height / 1.8F));
            // Replicate RendererLivingEntity's model-space transform after Post has restored the camera matrix.
            GL11.glTranslated(event.x, event.y, event.z);
            GL11.glRotatef(180.0F - bodyYaw, 0.0F, 1.0F, 0.0F);
            GL11.glScalef(bodyScale, bodyScale, bodyScale);
            GL11.glScalef(-1.0F, -1.0F, 1.0F);
            GL11.glTranslatef(0.0F, -24.0F * MODEL_SCALE - 0.0078125F, 0.0F);
            if (quadruped != null) {
                float[] headOffset = quadrupedHeadOffsetPixels(quadruped);
                if (headOffset != null) {
                    GL11.glTranslatef(
                        headOffset[0] * MODEL_SCALE,
                        headOffset[1] * MODEL_SCALE,
                        headOffset[2] * MODEL_SCALE);
                }
            }
            ModelNeuralInterface model = ModelNeuralInterface.get();
            model.isSneak = entity.isSneaking();
            model.isChild = entity.isChild();
            model.render(
                entity,
                entity.limbSwing - entity.limbSwingAmount * (1.0F - partialTicks),
                Math.min(
                    1.0F,
                    entity.prevLimbSwingAmount + (entity.limbSwingAmount - entity.prevLimbSwingAmount) * partialTicks),
                entity.ticksExisted + partialTicks,
                headYaw - bodyYaw,
                headPitch,
                MODEL_SCALE);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        NeuralAttachmentClientState.clear();
    }

    /**
     * Maps the shared biped-head model coordinates onto a {@link ModelQuadruped} head pivot. The quadruped head
     * box is offset four pixels up and four pixels forward from the biped head box within its rotation pivot.
     */
    static float[] quadrupedHeadOffsetPixels(ModelQuadruped model) {
        if (model == null || model.head == null) {
            return null;
        }
        return new float[] { model.head.rotationPointX, model.head.rotationPointY + 4.0F,
            model.head.rotationPointZ - 4.0F };
    }

    private static ModelBase mainModel(Object renderer) {
        if (renderer == null) {
            return null;
        }
        for (Class<?> type = renderer.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (!ModelBase.class.isAssignableFrom(field.getType())) {
                    continue;
                }
                try {
                    field.setAccessible(true);
                    Object value = field.get(renderer);
                    return value instanceof ModelBase ? (ModelBase) value : null;
                } catch (ReflectiveOperationException | RuntimeException e) {
                    return null;
                }
            }
        }
        return null;
    }

    private static float interpolateAngle(float previous, float current, float partialTicks) {
        float delta = current - previous;
        while (delta < -180.0F) {
            delta += 360.0F;
        }
        while (delta >= 180.0F) {
            delta -= 360.0F;
        }
        return previous + delta * partialTicks;
    }
}
