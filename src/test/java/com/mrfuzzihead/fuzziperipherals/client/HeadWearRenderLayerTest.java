package com.mrfuzzihead.fuzziperipherals.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;

import net.minecraftforge.client.event.RenderPlayerEvent;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.client.glasses.BaublesGlassesRenderer;
import com.mrfuzzihead.fuzziperipherals.client.neural.BaublesNeuralRenderer;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Locks the explicit head-wear render contract: neural first/slightly behind, glasses after/slightly forward. */
class HeadWearRenderLayerTest {

    @Test
    void neuralAndGlassesPrioritiesAreExplicitAndOrdered() throws Exception {
        SubscribeEvent neural = annotationFor(BaublesNeuralRenderer.class);
        SubscribeEvent glasses = annotationFor(BaublesGlassesRenderer.class);

        assertNotNull(neural, "neural renderer must keep an explicit @SubscribeEvent priority");
        assertNotNull(glasses, "glasses renderer must keep an explicit @SubscribeEvent priority");
        assertEquals(EventPriority.HIGHEST, neural.priority());
        assertEquals(EventPriority.HIGH, glasses.priority());
        assertTrue(
            neural.priority()
                .ordinal()
                < glasses.priority()
                    .ordinal(),
            "neural must run before glasses so glasses draw on top");
    }

    @Test
    void neuralIsBiasedBehindAndGlassesForward() throws Exception {
        assertEquals(1.0F, staticFloat(BaublesNeuralRenderer.class, "DEPTH_BIAS_FACTOR"));
        assertEquals(1.0F, staticFloat(BaublesNeuralRenderer.class, "DEPTH_BIAS_UNITS"));
        assertEquals(-1.0F, staticFloat(BaublesGlassesRenderer.class, "DEPTH_BIAS_FACTOR"));
        assertEquals(-1.0F, staticFloat(BaublesGlassesRenderer.class, "DEPTH_BIAS_UNITS"));
    }

    private static SubscribeEvent annotationFor(Class<?> renderer) throws Exception {
        return renderer.getMethod("onSetArmorModel", RenderPlayerEvent.SetArmorModel.class)
            .getAnnotation(SubscribeEvent.class);
    }

    private static float staticFloat(Class<?> owner, String fieldName) throws Exception {
        Field field = owner.getDeclaredField(fieldName);
        field.setAccessible(true);
        return field.getFloat(null);
    }
}
