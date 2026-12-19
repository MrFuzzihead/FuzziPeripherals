package com.mrfuzzihead.fuzziperipherals.client.neural;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.minecraft.client.model.ModelPig;
import net.minecraft.client.model.ModelQuadruped;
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
    void quadrupedHeadOffsetMapsPigHeadPivotForSharedInterfaceGeometry() {
        ModelPig pig = new ModelPig();
        assertArrayEquals(
            new float[] { 0.0F, 16.0F, -10.0F },
            MobNeuralInterfaceRenderer.quadrupedHeadOffsetPixels(pig),
            0.001F);
        assertNull(MobNeuralInterfaceRenderer.quadrupedHeadOffsetPixels(null));
        assertNull(MobNeuralInterfaceRenderer.quadrupedHeadOffsetPixels(new ModelQuadruped(6, 0.0F) {

            {
                head = null;
            }
        }));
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
