package com.mrfuzzihead.fuzziperipherals.client.nei.doc;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

/** Reads documentation from {@code assets/fuzziperipherals/docs/<lang>/<item|tile>/<name>.txt}. */
public final class ResourceDocumentationProvider implements DocumentationProvider {

    private static final String ROOT = "/assets/fuzziperipherals/docs/";
    private static final String FALLBACK_LANGUAGE = "en_US";
    private static final String MOD_PREFIX = "fuzziperipherals.";

    private final Map<String, List<String>> cache = new HashMap<>();
    private final String language;

    public ResourceDocumentationProvider() {
        this(null);
    }

    ResourceDocumentationProvider(String language) {
        this.language = language;
    }

    @Override
    public List<String> getPages(ItemStack stack) {
        String path = docsPath(stack);
        if (path == null) {
            return null;
        }
        String currentLanguage = language == null ? currentLanguage() : language;
        String key = currentLanguage + ':' + path;
        List<String> pages = cache.get(key);
        if (pages == null) {
            pages = read(path, currentLanguage);
            cache.put(key, pages);
        }
        return pages.isEmpty() ? null : pages;
    }

    private static String currentLanguage() {
        try {
            Minecraft minecraft = Minecraft.getMinecraft();
            if (minecraft != null && minecraft.gameSettings != null && minecraft.gameSettings.language != null) {
                return minecraft.gameSettings.language;
            }
        } catch (RuntimeException ignored) {
            // Dedicated server or unit test: use the fallback.
        }
        return FALLBACK_LANGUAGE;
    }

    private static String docsPath(ItemStack stack) {
        if (stack == null || stack.getItem() == null) {
            return null;
        }
        return docsPath(stack.getUnlocalizedName(), stack.getItem() instanceof ItemBlock);
    }

    static String docsPath(String unlocalizedName, boolean blockItem) {
        if (unlocalizedName == null || unlocalizedName.isEmpty()) {
            return null;
        }
        String name = unlocalizedName;
        String folder = null;
        if (name.startsWith("item.")) {
            folder = "item";
            name = name.substring("item.".length());
        } else if (name.startsWith("tile.")) {
            folder = "tile";
            name = name.substring("tile.".length());
        }
        if (name.startsWith(MOD_PREFIX)) {
            name = name.substring(MOD_PREFIX.length());
        }
        if (name.isEmpty() || "null".equals(name)) {
            return null;
        }
        return (folder == null ? (blockItem ? "tile" : "item") : folder) + '/' + name;
    }

    private static List<String> read(String path, String currentLanguage) {
        String text = readResource(ROOT + currentLanguage + '/' + path + ".txt");
        if (text == null && !FALLBACK_LANGUAGE.equals(currentLanguage)) {
            text = readResource(ROOT + FALLBACK_LANGUAGE + '/' + path + ".txt");
        }
        return text == null ? Collections.<String>emptyList() : parse(text);
    }

    private static String readResource(String path) {
        InputStream stream = ResourceDocumentationProvider.class.getResourceAsStream(path);
        if (stream == null) {
            return null;
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, "UTF-8"))) {
            StringBuilder text = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                text.append(line)
                    .append('\n');
            }
            return text.toString();
        } catch (IOException ignored) {
            return null;
        }
    }

    static List<String> parse(String text) {
        List<String> pages = new ArrayList<>();
        if (text == null) {
            return pages;
        }
        StringBuilder page = new StringBuilder();
        for (String line : text.split("\n", -1)) {
            if ("***".equals(line.trim())) {
                addPage(pages, page);
                page.setLength(0);
            } else {
                if (page.length() > 0) {
                    page.append('\n');
                }
                page.append(line);
            }
        }
        addPage(pages, page);
        return pages;
    }

    private static void addPage(List<String> pages, StringBuilder page) {
        String formatted = format(page.toString()).trim();
        if (!formatted.isEmpty()) {
            pages.add(formatted);
        }
    }

    static String format(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        StringBuilder out = new StringBuilder(text.length());
        boolean bold = false;
        boolean italic = false;
        for (int i = 0; i < text.length();) {
            if (text.startsWith("${**}", i)) {
                bold = !bold;
                appendStyle(out, bold, italic);
                i += 5;
            } else if (text.startsWith("${*}", i)) {
                italic = !italic;
                appendStyle(out, bold, italic);
                i += 4;
            } else if (text.startsWith("${", i)) {
                int end = text.indexOf('}', i + 2);
                if (end < 0) {
                    out.append(text.charAt(i++));
                } else {
                    i = end + 1;
                }
            } else {
                out.append(text.charAt(i++));
            }
        }
        return out.toString();
    }

    private static void appendStyle(StringBuilder out, boolean bold, boolean italic) {
        if (!bold && !italic) {
            out.append("\u00a7r");
            return;
        }
        out.append("\u00a7r");
        if (bold) {
            out.append("\u00a7l");
        }
        if (italic) {
            out.append("\u00a7o");
        }
    }
}
