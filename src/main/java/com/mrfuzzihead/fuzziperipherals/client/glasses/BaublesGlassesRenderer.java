package com.mrfuzzihead.fuzziperipherals.client.glasses;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraftforge.client.event.RenderPlayerEvent;

import org.lwjgl.opengl.GL11;

import com.mrfuzzihead.fuzziperipherals.content.glasses.BaublesGlassesCompat;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesSlots;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Renders glasses worn in the Baubles glasses slot during the helmet armor pass, below a vanilla helmet. */
@SideOnly(Side.CLIENT)
public final class BaublesGlassesRenderer {

    private static final float MODEL_SCALE = 0.0625F;

    @SubscribeEvent
    public void onSetArmorModel(RenderPlayerEvent.SetArmorModel event) {
        if (event == null || event.entityPlayer == null || event.slot != 3) {
            return;
        }
        EntityPlayer player = event.entityPlayer;
        if (player.isPotionActive(Potion.invisibility)) {
            return;
        }
        ItemStack glasses = BaublesGlassesCompat.getGlasses(player);
        if (glasses == null || GlassesSlots.worn(player) != glasses) {
            return;
        }
        render(player, event.partialRenderTick);
    }

    private static void render(EntityPlayer player, float partialTicks) {
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_LIGHTING_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(ModelGlasses.TEXTURE);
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
            ModelGlasses model = ModelGlasses.get();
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
