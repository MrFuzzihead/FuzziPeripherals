package com.mrfuzzihead.fuzziperipherals.client.neural;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraftforge.client.event.RenderPlayerEvent;

import org.lwjgl.opengl.GL11;

import com.mrfuzzihead.fuzziperipherals.content.neural.BaublesNeuralCompat;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralSlots;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Renders the worn Brain bauble in the Baubles slot during the helmet armor pass. This is the lower head-wear layer:
 * it runs before the glasses renderer and biasses slightly behind it; both remain below the vanilla helmet pass.
 */
@SideOnly(Side.CLIENT)
public final class BaublesNeuralRenderer {

    private static final float MODEL_SCALE = 0.0625F;
    private static final float DEPTH_BIAS_FACTOR = 1.0F;
    private static final float DEPTH_BIAS_UNITS = 1.0F;

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onSetArmorModel(RenderPlayerEvent.SetArmorModel event) {
        if (event == null || event.entityPlayer == null || event.slot != 3) {
            return;
        }
        EntityPlayer player = event.entityPlayer;
        if (player.isPotionActive(Potion.invisibility)) {
            return;
        }
        ItemStack neural = BaublesNeuralCompat.getNeural(player);
        if (neural == null || NeuralSlots.worn(player) != neural) {
            return;
        }
        render(player, event.partialRenderTick);
    }

    private static void render(EntityPlayer player, float partialTicks) {
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_LIGHTING_BIT | GL11.GL_POLYGON_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
            GL11.glPolygonOffset(DEPTH_BIAS_FACTOR, DEPTH_BIAS_UNITS);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(ModelNeuralInterface.TEXTURE);
            float limbSwing = player.limbSwing - player.limbSwingAmount * (1.0F - partialTicks);
            float limbSwingAmount = player.prevLimbSwingAmount
                + (player.limbSwingAmount - player.prevLimbSwingAmount) * partialTicks;
            if (limbSwingAmount > 1.0F) {
                limbSwingAmount = 1.0F;
            }
            float bodyYaw = interpolateAngle(player.prevRenderYawOffset, player.renderYawOffset, partialTicks);
            float headYaw = interpolateAngle(player.prevRotationYawHead, player.rotationYawHead, partialTicks);
            float headPitch = player.prevRotationPitch
                + (player.rotationPitch - player.prevRotationPitch) * partialTicks;
            ModelNeuralInterface model = ModelNeuralInterface.get();
            model.isSneak = player.isSneaking();
            model.render(
                player,
                limbSwing,
                limbSwingAmount,
                player.ticksExisted + partialTicks,
                headYaw - bodyYaw,
                headPitch,
                MODEL_SCALE);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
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
