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

/** Validates the shipped glasses UI atlas pixels without needing a live OpenGL/Minecraft client. */
class GlassesUiAssetTest {

    private static final String ATLAS_RESOURCE = "/assets/fuzziperipherals/" + GlassesUiTheme.ATLAS_PATH;
    private static final String LEGACY_TEST_TEXTURE = "/assets/fuzziperipherals/textures/gui/w3a_test.png";

    private static final GlassesUiTheme.Region[] COLORED_REGIONS = { GlassesUiTheme.Region.BUTTON_NORMAL,
        GlassesUiTheme.Region.BUTTON_HOVER, GlassesUiTheme.Region.BUTTON_PRESSED, GlassesUiTheme.Region.BUTTON_DISABLED,
        GlassesUiTheme.Region.FIELD_NORMAL, GlassesUiTheme.Region.FIELD_HOVER, GlassesUiTheme.Region.FIELD_FOCUSED,
        GlassesUiTheme.Region.FIELD_DISABLED, GlassesUiTheme.Region.PANEL, GlassesUiTheme.Region.PANEL_HEADER,
        GlassesUiTheme.Region.FOCUS_RING };

    private static final GlassesUiTheme.Region[] NEUTRAL_REGIONS = { GlassesUiTheme.Region.WHITE,
        GlassesUiTheme.Region.ROUNDED_MASK, GlassesUiTheme.Region.FRAME_PANEL, GlassesUiTheme.Region.FRAME_BORDER,
        GlassesUiTheme.Region.FRAME_TEXT_BACKING, GlassesUiTheme.Region.FRAME_HEADER,
        GlassesUiTheme.Region.ICON_KEYBOARD, GlassesUiTheme.Region.ICON_MOUSE, GlassesUiTheme.Region.STATUS_DOT,
        GlassesUiTheme.Region.ICON_GLASSES };

    private static final GlassesUiTheme.Region[] CENTER_OPAQUE_REGIONS = { GlassesUiTheme.Region.BUTTON_NORMAL,
        GlassesUiTheme.Region.BUTTON_HOVER, GlassesUiTheme.Region.BUTTON_PRESSED, GlassesUiTheme.Region.BUTTON_DISABLED,
        GlassesUiTheme.Region.FIELD_NORMAL, GlassesUiTheme.Region.FIELD_HOVER, GlassesUiTheme.Region.FIELD_FOCUSED,
        GlassesUiTheme.Region.FIELD_DISABLED, GlassesUiTheme.Region.PANEL, GlassesUiTheme.Region.PANEL_HEADER,
        GlassesUiTheme.Region.WHITE, GlassesUiTheme.Region.ROUNDED_MASK, GlassesUiTheme.Region.FRAME_PANEL,
        GlassesUiTheme.Region.FRAME_TEXT_BACKING };

    @Test
    void atlasLoadsAsArgb128SquareWithTransparentGutters() throws IOException {
        BufferedImage atlas = loadArgb(ATLAS_RESOURCE);
        assertEquals(GlassesUiTheme.TEXTURE_SIZE, atlas.getWidth());
        assertEquals(GlassesUiTheme.TEXTURE_SIZE, atlas.getHeight());
        assertTrue(
            atlas.getColorModel()
                .hasAlpha());

        boolean[][] inCell = new boolean[atlas.getWidth()][atlas.getHeight()];
        for (GlassesUiTheme.Region region : GlassesUiTheme.Region.values()) {
            for (int dy = 0; dy < region.pixelSize(); dy++) {
                for (int dx = 0; dx < region.pixelSize(); dx++) {
                    inCell[region.pixelX() + dx][region.pixelY() + dy] = true;
                }
            }
        }
        int nonTransparentGutters = 0;
        for (int y = 0; y < atlas.getHeight(); y++) {
            for (int x = 0; x < atlas.getWidth(); x++) {
                if (!inCell[x][y] && ((atlas.getRGB(x, y) >>> 24) & 0xFF) != 0) {
                    nonTransparentGutters++;
                }
            }
        }
        assertEquals(0, nonTransparentGutters, "atlas gutters outside all cells must be transparent");
    }

    @Test
    void roundedCellsHaveTransparentCornersAndOpaqueCenters() throws IOException {
        BufferedImage atlas = loadArgb(ATLAS_RESOURCE);
        for (GlassesUiTheme.Region region : GlassesUiTheme.Region.values()) {
            int x0 = region.pixelX();
            int y0 = region.pixelY();
            int x1 = x0 + region.pixelSize() - 1;
            int y1 = y0 + region.pixelSize() - 1;
            if (region == GlassesUiTheme.Region.WHITE) {
                assertEquals(0xFF, alpha(atlas, x0, y0));
                assertEquals(0xFF, alpha(atlas, x1, y1));
            } else {
                assertEquals(0, alpha(atlas, x0, y0), region + " top-left corner");
                assertEquals(0, alpha(atlas, x1, y0), region + " top-right corner");
                assertEquals(0, alpha(atlas, x0, y1), region + " bottom-left corner");
                assertEquals(0, alpha(atlas, x1, y1), region + " bottom-right corner");
            }
        }
        for (GlassesUiTheme.Region region : CENTER_OPAQUE_REGIONS) {
            int center = atlas.getRGB(region.pixelX() + 8, region.pixelY() + 8);
            assertTrue(((center >>> 24) & 0xFF) >= 190, region + " center should be opaque");
        }
        assertEquals(0xFF, alpha(atlas, GlassesUiTheme.Region.WHITE.pixelX(), GlassesUiTheme.Region.WHITE.pixelY()));
    }

    @Test
    void coloredW3bCellsAreTintedAndGlyphCellsAreNeutral() throws IOException {
        BufferedImage atlas = loadArgb(ATLAS_RESOURCE);
        for (GlassesUiTheme.Region region : COLORED_REGIONS) {
            int opaque = 0;
            boolean colored = false;
            for (int dy = 0; dy < region.pixelSize(); dy++) {
                for (int dx = 0; dx < region.pixelSize(); dx++) {
                    int argb = atlas.getRGB(region.pixelX() + dx, region.pixelY() + dy);
                    if (((argb >>> 24) & 0xFF) == 0) {
                        continue;
                    }
                    opaque++;
                    int red = (argb >>> 16) & 0xFF;
                    int green = (argb >>> 8) & 0xFF;
                    int blue = argb & 0xFF;
                    if (red != green || green != blue) {
                        colored = true;
                    }
                }
            }
            assertTrue(opaque > 0, region + " has opaque pixels");
            assertTrue(colored, region + " should retain baked Slate Terminal color");
        }
        for (GlassesUiTheme.Region region : NEUTRAL_REGIONS) {
            for (int dy = 0; dy < region.pixelSize(); dy++) {
                for (int dx = 0; dx < region.pixelSize(); dx++) {
                    int argb = atlas.getRGB(region.pixelX() + dx, region.pixelY() + dy);
                    if (((argb >>> 24) & 0xFF) == 0) {
                        continue;
                    }
                    int red = (argb >>> 16) & 0xFF;
                    int green = (argb >>> 8) & 0xFF;
                    int blue = argb & 0xFF;
                    assertEquals(red, green, region + " neutral glyph red==green");
                    assertEquals(green, blue, region + " neutral glyph green==blue");
                }
            }
            assertTrue(hasOpaquePixel(atlas, region), region + " should contain a glyph or fill");
        }
    }

    @Test
    void existingWorldTestTextureStillLoads() throws IOException {
        BufferedImage legacy = loadArgb(LEGACY_TEST_TEXTURE);
        assertTrue(legacy.getWidth() > 0);
        assertTrue(legacy.getHeight() > 0);
    }

    private static BufferedImage loadArgb(String resource) throws IOException {
        try (InputStream stream = GlassesUiAssetTest.class.getResourceAsStream(resource)) {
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

    private static int alpha(BufferedImage image, int x, int y) {
        return (image.getRGB(x, y) >>> 24) & 0xFF;
    }

    private static boolean hasOpaquePixel(BufferedImage image, GlassesUiTheme.Region region) {
        for (int dy = 0; dy < region.pixelSize(); dy++) {
            for (int dx = 0; dx < region.pixelSize(); dx++) {
                if (alpha(image, region.pixelX() + dx, region.pixelY() + dy) != 0) {
                    return true;
                }
            }
        }
        return false;
    }
}
