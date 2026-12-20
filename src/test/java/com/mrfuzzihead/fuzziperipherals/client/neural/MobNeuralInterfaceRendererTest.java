package com.mrfuzzihead.fuzziperipherals.client.neural;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelChicken;
import net.minecraft.client.model.ModelPig;
import net.minecraft.client.model.ModelSpider;
import net.minecraft.client.model.ModelVillager;
import net.minecraft.client.model.ModelWolf;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.world.WorldEvent;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MobNeuralInterfaceRendererTest {

    private final MobNeuralInterfaceRenderer renderer = new MobNeuralInterfaceRenderer();

    @BeforeEach
    void setUp() {
        NeuralAttachmentClientState.clear();
    }

    @AfterEach
    void tearDown() {
        NeuralAttachmentClientState.clear();
    }

    @Test
    void clientStateCacheAddsRemovesClearsAndTracksSize() {
        assertEquals(0, NeuralAttachmentClientState.size());
        assertFalse(NeuralAttachmentClientState.isAttached(7));

        NeuralAttachmentClientState.set(7, true);
        NeuralAttachmentClientState.set(7, true);
        NeuralAttachmentClientState.set(-3, true);
        assertEquals(2, NeuralAttachmentClientState.size());
        assertTrue(NeuralAttachmentClientState.isAttached(7));
        assertTrue(NeuralAttachmentClientState.isAttached(-3));

        NeuralAttachmentClientState.set(7, false);
        assertFalse(NeuralAttachmentClientState.isAttached(7));
        assertEquals(1, NeuralAttachmentClientState.size());

        NeuralAttachmentClientState.clear();
        assertEquals(0, NeuralAttachmentClientState.size());
        assertFalse(NeuralAttachmentClientState.isAttached(-3));
    }

    @Test
    void rendererExitsSafelyForNullPlayerDeadAndUncachedEntities() {
        renderer.onRenderLivingPost(null);

        EntityPlayer player = mock(EntityPlayer.class);
        NeuralAttachmentClientState.set(10, true);
        when(player.getEntityId()).thenReturn(10);
        renderer.onRenderLivingPost(new RenderLivingEvent.Post(player, null, 0.0D, 0.0D, 0.0D));

        EntityLivingBase uncached = mock(EntityLivingBase.class);
        when(uncached.getEntityId()).thenReturn(20);
        renderer.onRenderLivingPost(new RenderLivingEvent.Post(uncached, null, 0.0D, 0.0D, 0.0D));

        EntityLivingBase dead = mock(EntityLivingBase.class);
        when(dead.getEntityId()).thenReturn(30);
        dead.isDead = true;
        NeuralAttachmentClientState.set(30, true);
        renderer.onRenderLivingPost(new RenderLivingEvent.Post(dead, null, 0.0D, 0.0D, 0.0D));

        EntityLivingBase invisible = mock(EntityLivingBase.class);
        when(invisible.getEntityId()).thenReturn(40);
        when(invisible.isInvisible()).thenReturn(true);
        NeuralAttachmentClientState.set(40, true);
        renderer.onRenderLivingPost(new RenderLivingEvent.Post(invisible, null, 0.0D, 0.0D, 0.0D));
    }

    @Test
    void headRendererDetectionAndBoxMappingCoverBipedQuadrupedBirdAndOtherPassiveMobs() {
        ModelPig pig = new ModelPig();
        assertTrue(MobNeuralInterfaceRenderer.findHeadRenderer(pig) == pig.head);
        assertArrayEquals(
            new float[] { -4.0F, -4.0F, -8.0F, 1.0F, 1.0F, 1.0F },
            MobNeuralInterfaceRenderer.headBoxMappingPixels(pig.head),
            0.001F);

        ModelChicken chicken = new ModelChicken();
        assertTrue(MobNeuralInterfaceRenderer.findHeadRenderer(chicken) == chicken.head);
        float[] chickenMapping = MobNeuralInterfaceRenderer.headBoxMappingPixels(chicken.head);
        assertArrayEquals(new float[] { -2.0F, -6.0F, -2.0F, 0.5F, 0.75F, 0.375F }, chickenMapping, 0.001F);
        // The bill protrudes to Z=-4 while the head front is Z=-2; the front plate must clear the bill by 0.75px.
        float[] chickenAdjustment = MobNeuralInterfaceRenderer.headMountAdjustmentPixels(chicken, chickenMapping);
        assertArrayEquals(new float[] { 0.0F, 0.0F, -2.3375F }, chickenAdjustment, 0.001F);
        assertArrayEquals(
            new float[] { 0.0F, 0.0F, 0.0F },
            MobNeuralInterfaceRenderer.headMountAdjustmentPixels(pig, chickenMapping),
            0.001F);

        ModelBiped biped = new ModelBiped();
        assertTrue(MobNeuralInterfaceRenderer.findHeadRenderer(biped) == biped.bipedHead);
        assertArrayEquals(
            new float[] { -4.0F, -8.0F, -4.0F, 1.0F, 1.0F, 1.0F },
            MobNeuralInterfaceRenderer.headBoxMappingPixels(biped.bipedHead),
            0.001F);
        biped.bipedHead.rotateAngleZ = 0.5F;
        biped.bipedHead.rotateAngleY = 0.25F;
        biped.bipedHead.rotateAngleX = 0.125F;
        assertArrayEquals(
            new float[] { 0.5F * (180.0F / (float) Math.PI), 0.25F * (180.0F / (float) Math.PI),
                0.125F * (180.0F / (float) Math.PI) },
            MobNeuralInterfaceRenderer.headRotationDegrees(biped.bipedHead),
            0.001F);

        ModelWolf wolf = new ModelWolf();
        assertTrue(MobNeuralInterfaceRenderer.findHeadRenderer(wolf) == wolf.wolfHeadMain);
        assertArrayEquals(
            new float[] { -3.0F, -3.0F, -2.0F, 0.75F, 0.75F, 0.5F },
            MobNeuralInterfaceRenderer.headBoxMappingPixels(wolf.wolfHeadMain),
            0.001F);

        ModelSpider spider = new ModelSpider();
        assertTrue(MobNeuralInterfaceRenderer.findHeadRenderer(spider) == spider.spiderHead);
        assertArrayEquals(
            new float[] { -4.0F, -4.0F, -8.0F, 1.0F, 1.0F, 1.0F },
            MobNeuralInterfaceRenderer.headBoxMappingPixels(spider.spiderHead),
            0.001F);

        ModelVillager villager = new ModelVillager(0.0F);
        assertTrue(MobNeuralInterfaceRenderer.findHeadRenderer(villager) == villager.villagerHead);
        assertArrayEquals(
            new float[] { -4.0F, -10.0F, -4.0F, 1.0F, 1.25F, 1.0F },
            MobNeuralInterfaceRenderer.headBoxMappingPixels(villager.villagerHead),
            0.001F);

        assertNull(MobNeuralInterfaceRenderer.findHeadRenderer(null));
        assertNull(MobNeuralInterfaceRenderer.headBoxMappingPixels(null));
    }

    @Test
    void worldUnloadClearsClientAttachmentCache() {
        NeuralAttachmentClientState.set(1, true);
        NeuralAttachmentClientState.set(2, true);
        assertEquals(2, NeuralAttachmentClientState.size());

        renderer.onWorldUnload(new WorldEvent.Unload(mock(World.class)));
        assertEquals(0, NeuralAttachmentClientState.size());
        renderer.onWorldUnload(null);
    }
}
