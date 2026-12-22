package com.mrfuzzihead.fuzziperipherals.content.selector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

class SelectorResourceTest {

    private static final String ASSETS = "/assets/fuzziperipherals/";

    @Test
    void blockTexturesAreBundledAsSixteenPixelPngs() throws IOException {
        for (String name : new String[] { "item_selector.png", "item_selector_side.png", "item_selector_bottom.png" }) {
            byte[] png = readBytes(ASSETS + "textures/blocks/" + name);
            assertTrue(png.length >= 24, "truncated PNG " + name);
            assertEquals((byte) 0x89, png[0]);
            assertEquals((byte) 'P', png[1]);
            assertEquals((byte) 'N', png[2]);
            assertEquals((byte) 'G', png[3]);
            assertEquals((byte) 'I', png[12]);
            assertEquals((byte) 'H', png[13]);
            assertEquals((byte) 'D', png[14]);
            assertEquals((byte) 'R', png[15]);
            assertEquals(16, readInt(png, 16), name + " width");
            assertEquals(16, readInt(png, 20), name + " height");
        }
    }

    @Test
    void localizationIncludesTitleGridLabelsAndTooltip() throws IOException {
        String lang = new String(readBytes(ASSETS + "lang/en_US.lang"), StandardCharsets.UTF_8);
        for (String key : new String[] { "tile.fuzziperipherals.item_selector.name",
            "tile.fuzziperipherals.item_selector.tooltip", "container.fuzziperipherals.item_selector",
            "gui.fuzziperipherals.item_selector.grid", "gui.fuzziperipherals.item_selector.gridEmpty",
            "gui.fuzziperipherals.item_selector.grid1", "gui.fuzziperipherals.item_selector.grid2",
            "gui.fuzziperipherals.item_selector.grid3" }) {
            assertTrue(lang.contains(key + "="), "missing lang key " + key);
        }
    }

    @Test
    void bundledDocumentationAndExampleDescribeSupportedFeature() throws IOException {
        String tileDocs = new String(readBytes(ASSETS + "docs/en_US/tile/item_selector.txt"), StandardCharsets.UTF_8);
        assertTrue(tileDocs.contains("slot_click"));
        assertTrue(tileDocs.contains("ghost"));
        assertTrue(tileDocs.contains("12-direction"));
        assertFalse(tileDocs.contains("experimental"));
        assertFalse(tileDocs.contains("disabled by default"));

        String example = new String(readBytes(ASSETS + "lua/examples/item_selector.lua"), StandardCharsets.UTF_8);
        assertTrue(example.contains("peripheral.find(\"item_selector\")"));
        assertTrue(example.contains("setSlot"));
        assertTrue(example.contains("slot_click"));
        assertTrue(example.contains("getSlots"));
        assertFalse(example.contains("deferred"));
    }

    private static byte[] readBytes(String resource) throws IOException {
        try (InputStream stream = SelectorResourceTest.class.getResourceAsStream(resource)) {
            assertNotNull(stream, "missing resource " + resource);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = stream.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return out.toByteArray();
        }
    }

    private static int readInt(byte[] bytes, int offset) {
        return ((bytes[offset] & 0xFF) << 24) | ((bytes[offset + 1] & 0xFF) << 16)
            | ((bytes[offset + 2] & 0xFF) << 8)
            | (bytes[offset + 3] & 0xFF);
    }
}
