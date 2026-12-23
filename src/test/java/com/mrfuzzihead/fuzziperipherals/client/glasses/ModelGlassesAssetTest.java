package com.mrfuzzihead.fuzziperipherals.client.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

/** Locks the OPA 2x-resolution armor UV contract for the worn glasses model and texture. */
class ModelGlassesAssetTest {

    private static final String MODEL_TEXTURE = "/assets/fuzziperipherals/textures/models/glasses.png";

    @Test
    void modelUsesStandardBipedArmorUvSpace() {
        ModelGlasses model = ModelGlasses.get();
        assertEquals(64.0F, model.textureWidth);
        assertEquals(32.0F, model.textureHeight);
        assertNotNull(model.bipedHead);
        assertEquals(1, model.bipedHead.cubeList.size());
    }

    @Test
    void modelTextureIsTwoTimesBipedArmorResolutionAndFitsHeadUvRegion() throws IOException {
        BufferedImage texture = loadArgb(MODEL_TEXTURE);
        assertEquals(128, texture.getWidth());
        assertEquals(64, texture.getHeight());
        assertTrue(
            texture.getColorModel()
                .hasAlpha());

        // ModelBiped's 64x32 UV layout spans this 128x64 2x texture. The glasses artwork must stay inside the
        // head's nominal UV rectangle (x 0..24, y 0..16) scaled by 2, and outside the unused transparent rest.
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = -1;
        int maxY = -1;
        for (int y = 0; y < texture.getHeight(); y++) {
            for (int x = 0; x < texture.getWidth(); x++) {
                if (((texture.getRGB(x, y) >>> 24) & 0xFF) == 0) {
                    continue;
                }
                minX = Math.min(minX, x);
                minY = Math.min(minY, y);
                maxX = Math.max(maxX, x);
                maxY = Math.max(maxY, y);
            }
        }
        assertEquals(8, minX);
        assertEquals(23, minY);
        assertEquals(39, maxX);
        assertEquals(26, maxY);
        assertTrue(maxX < 48 && maxY < 32, "glasses pixels must fit the 2x head UV region");
    }

    private static BufferedImage loadArgb(String resource) throws IOException {
        try (InputStream stream = ModelGlassesAssetTest.class.getResourceAsStream(resource)) {
            assertNotNull(stream, "missing classpath resource " + resource);
            BufferedImage raw = ImageIO.read(stream);
            assertNotNull(raw, "ImageIO could not decode " + resource);
            BufferedImage argb = new BufferedImage(raw.getWidth(), raw.getHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = argb.createGraphics();
            try {
                graphics.drawImage(raw, 0, 0, null);
            } finally {
                graphics.dispose();
            }
            return argb;
        }
    }
}
