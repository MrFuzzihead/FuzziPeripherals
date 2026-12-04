package com.mrfuzzihead.fuzziperipherals.core.docs;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class FuzzipResourceMountTest {

    @Test
    void containsTheBundledLuaFiles() throws Exception {
        FuzzipResourceMount mount = new FuzzipResourceMount();
        assertTrue(mount.exists("README"));
        assertTrue(mount.exists("docs"));
        assertTrue(mount.exists("multiperipheral"));
        assertTrue(mount.exists("examples/sensor.lua"));
        assertTrue(mount.isDirectory(""));
        assertTrue(mount.isDirectory("examples"));
        assertFalse(mount.exists("missing"));

        List<String> root = new ArrayList<>();
        mount.list("", root);
        assertTrue(root.contains("README"));
        assertTrue(root.contains("docs"));
        assertTrue(root.contains("multiperipheral"));
        assertTrue(root.contains("examples"));

        List<String> examples = new ArrayList<>();
        mount.list("examples", examples);
        assertTrue(examples.contains("sensor.lua"));

        try (InputStream stream = mount.openForRead("README")) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[128];
            int read;
            while ((read = stream.read(buffer)) >= 0) {
                out.write(buffer, 0, read);
            }
            String text = new String(out.toByteArray(), StandardCharsets.UTF_8);
            assertTrue(text.contains("FuzziPeripherals"));
        }
    }
}
