package com.mrfuzzihead.fuzziperipherals.compat.postea;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.PosteaCompatModule;

class PosteaCompatModuleTest {

    @Test
    void canLoadRequiresCoreMigrationGateAndPostea() throws Exception {
        Method canLoad = PosteaCompatModule.class
            .getDeclaredMethod("canLoad", boolean.class, boolean.class, boolean.class);
        canLoad.setAccessible(true);
        assertTrue((Boolean) canLoad.invoke(null, true, true, true));
        assertFalse((Boolean) canLoad.invoke(null, false, true, true));
        assertFalse((Boolean) canLoad.invoke(null, true, false, true));
        assertFalse((Boolean) canLoad.invoke(null, true, true, false));
    }

    @Test
    void statusExplainsWhyTheModuleIsInactive() throws Exception {
        assertEquals("core disabled", status(false, true, true, "registered 1 mapping"));
        assertEquals("disabled by migration.postea", status(true, false, true, "registered 1 mapping"));
        assertEquals("Postea is not installed", status(true, true, false, "registered 1 mapping"));
        assertEquals("registered 1 mapping", status(true, true, true, "registered 1 mapping"));
    }

    @Test
    void onlyCompatPosteaReferencesPosteaClasses() throws Exception {
        Path root = Paths.get("src/main/java");
        Path compat = root.resolve("com/mrfuzzihead/fuzziperipherals/compat/postea");
        int scanned = 0;
        try (java.util.stream.Stream<Path> files = Files.walk(root)) {
            for (Path file : (Iterable<Path>) files.filter(
                path -> path.toString()
                    .endsWith(".java"))::iterator) {
                scanned++;
                String source = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
                boolean importsPostea = source.contains("import com.gtnewhorizons.postea");
                boolean directReference = source.contains("com.gtnewhorizons.postea.")
                    && !file.endsWith("bootstrap/modules/PosteaCompatModule.java")
                    && !file.endsWith("bootstrap\\modules\\PosteaCompatModule.java");
                if (importsPostea || directReference) {
                    assertTrue(file.startsWith(compat), "Postea references must stay under compat/postea: " + file);
                }
                if (file.getFileName()
                    .toString()
                    .equals("PosteaCompatModule.java")) {
                    assertFalse(source.contains("import com.gtnewhorizons.postea"));
                    assertTrue(source.contains("@Optional.Method"));
                    assertTrue(source.contains("Loader.isModLoaded"));
                    assertFalse(source.contains("Class.forName"));
                }
            }
        }
        assertTrue(scanned > 100);
    }

    private static String status(boolean core, boolean enabled, boolean postea, String state) throws Exception {
        Method status = PosteaCompatModule.class
            .getDeclaredMethod("statusDetail", boolean.class, boolean.class, boolean.class, String.class);
        status.setAccessible(true);
        return (String) status.invoke(null, core, enabled, postea, state);
    }
}
