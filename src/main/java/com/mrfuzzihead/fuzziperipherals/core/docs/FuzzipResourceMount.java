package com.mrfuzzihead.fuzziperipherals.core.docs;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dan200.computercraft.api.filesystem.IMount;

/**
 * Small read-only classpath mount for the bundled Lua files.
 *
 * <p>
 * ComputerCraft's {@code createResourceMount} is unreliable from a development class
 * directory: it tries to open the class output directory as a jar and can return null. This
 * mount reads from the mod classpath directly, so it works in both dev and packaged builds.
 * </p>
 */
final class FuzzipResourceMount implements IMount {

    private static final String ROOT = "assets/fuzziperipherals/lua/";
    private static final List<String> FILES = Arrays.asList(
        "README",
        "docs",
        "multiperipheral",
        "localai",
        "examples/computer_upgrade.lua",
        "examples/environment_sensor.lua",
        "examples/item_selector.lua",
        "examples/player_interface.lua",
        "examples/sensor.lua",
        "examples/teleporter.lua",
        "examples/tool_manipulator.lua",
        "examples/tts.lua",
        "examples/localai.lua",
        "examples/glasses.lua",
        "examples/glasses_widgets.lua",
        "examples/glasses_world.lua",
        "examples/neural.lua",
        "examples/neural_modules.lua",
        "examples/neural_control.lua",
        "examples/neural_bay.lua",
        "examples/neural_mob.lua",
        "examples/neural_glasses.lua");
    private static final List<String> DIRECTORIES = Arrays.asList("", "examples");

    private final Map<String, byte[]> contents = new HashMap<>();

    FuzzipResourceMount() {
        for (String file : FILES) {
            try {
                byte[] data = readResource(file);
                if (data != null) {
                    contents.put(file, data);
                }
            } catch (IOException ignored) {}
        }
    }

    @Override
    public boolean exists(String path) {
        return contents.containsKey(normalize(path)) || DIRECTORIES.contains(normalize(path));
    }

    @Override
    public boolean isDirectory(String path) {
        return DIRECTORIES.contains(normalize(path));
    }

    @Override
    public void list(String path, List<String> names) {
        String directory = normalize(path);
        if (!DIRECTORIES.contains(directory)) {
            return;
        }
        for (String file : FILES) {
            int slash = file.indexOf('/');
            String parent = slash < 0 ? "" : file.substring(0, slash);
            String name = slash < 0 ? file : file.substring(slash + 1);
            if (!directory.equals(parent)) {
                continue;
            }
            if (!names.contains(name)) {
                names.add(name);
            }
        }
        if (directory.isEmpty() && !names.contains("examples")) {
            names.add("examples");
        }
    }

    @Override
    public long getSize(String path) {
        byte[] data = contents.get(normalize(path));
        return data == null ? 0L : data.length;
    }

    @Override
    public InputStream openForRead(String path) throws IOException {
        byte[] data = contents.get(normalize(path));
        if (data == null) {
            throw new IOException("No such file: " + path);
        }
        return new ByteArrayInputStream(data);
    }

    private static String normalize(String path) {
        if (path == null) {
            return "";
        }
        return path.startsWith("/") ? path.substring(1) : path;
    }

    private static byte[] readResource(String path) throws IOException {
        InputStream stream = FuzzipResourceMount.class.getResourceAsStream("/" + ROOT + path);
        if (stream == null) {
            return null;
        }
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = stream.read(buffer)) >= 0) {
                out.write(buffer, 0, read);
            }
            return out.toByteArray();
        } finally {
            stream.close();
        }
    }
}
