package com.mrfuzzihead.fuzziperipherals.content.glasses.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class GlassesSurfaceHitTest {

    @Test
    void returnsTopmostClickableObjectAndHonoursVisibility() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        TextObject lower = surface.addText(10, 10, "one", 0xFFFFFF);
        lower.setZ(0);
        BoxObject upper = surface.addBox(10, 10, 40, 20, 0xFF0000);
        upper.setZ(2);

        assertEquals(
            upper.getId(),
            surface.findHit(20, 15)
                .getId());
        upper.setClickable(false);
        assertEquals(
            lower.getId(),
            surface.findHit(20, 15)
                .getId());
        lower.setVisible(false);
        assertNull(surface.findHit(20, 15));
    }

    @Test
    void rotationChangesHitArea() throws Exception {
        GlassesSurface surface = new GlassesSurface(1L);
        BoxObject box = surface.addBox(0, 0, 100, 10, 0xFFFFFF);
        assertNull(surface.findHit(50, 50));
        box.setRotation(90);
        assertEquals(
            box.getId(),
            surface.findHit(50, 50)
                .getId());
    }
}
