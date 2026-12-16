package com.mrfuzzihead.fuzziperipherals.client.nei.doc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.content.upgrade.ItemComputerUpgrade;

class NeiDocumentationTest {

    @Test
    void docsPathStripsPrefixesAndUsesItemBlockFolder() {
        assertEquals(
            "item/tool_host.advanced",
            ResourceDocumentationProvider.docsPath("item.fuzziperipherals.tool_host.advanced", false));
        assertEquals("tile/sensor", ResourceDocumentationProvider.docsPath("tile.fuzziperipherals.sensor", true));
        assertEquals("item/custom", ResourceDocumentationProvider.docsPath("item.custom", false));
        assertEquals("tile/custom", ResourceDocumentationProvider.docsPath("custom", true));
        assertNull(ResourceDocumentationProvider.docsPath("", false));
        assertNull(ResourceDocumentationProvider.docsPath("tile.", true));
    }

    @Test
    void parserSplitsPagesAndFormatsMarkup() {
        List<String> pages = ResourceDocumentationProvider
            .parse("one ${**}bold${**} and ${*}italic${*}\n***\n\nsecond\nline\n");
        assertEquals(2, pages.size());
        assertEquals("one \u00a7r\u00a7lbold\u00a7r and \u00a7r\u00a7oitalic\u00a7r", pages.get(0));
        assertEquals("second\nline", pages.get(1));
        assertTrue(
            ResourceDocumentationProvider.parse("")
                .isEmpty());
    }

    @Test
    void resourceProviderReadsBundledComputerUpgradePage() {
        ResourceDocumentationProvider provider = new ResourceDocumentationProvider("en_US");
        List<String> pages = provider.getPages(new ItemStack(new ItemComputerUpgrade()));
        assertNotNull(pages);
        assertEquals(1, pages.size());
        assertTrue(
            pages.get(0)
                .contains("Computer Upgrade"));
    }

    @Test
    void resourceProviderReadsBundledGlassesAndKeyboardPages() {
        ResourceDocumentationProvider provider = new ResourceDocumentationProvider("en_US");
        List<String> glasses = provider.getPages(new ItemStack(new TestItem("glasses")));
        assertNotNull(glasses);
        assertTrue(glasses.size() >= 2);
        assertTrue(
            glasses.get(0)
                .contains("Glasses"));
        assertTrue(
            glasses.get(1)
                .contains("glasses.widgetsEnabled"));
        List<String> keyboard = provider.getPages(new ItemStack(new TestItem("wireless_keyboard")));
        assertNotNull(keyboard);
        assertTrue(keyboard.size() >= 2);
        assertTrue(
            keyboard.get(0)
                .contains("Wireless Keyboard"));
        assertTrue(
            keyboard.get(1)
                .contains("glasses.getCaptureControl"));
    }

    @Test
    void languageProviderUsesSpecificThenGenericKeys() {
        Item item = new TestItem();
        ItemStack stack = new ItemStack(item);
        LanguageDocumentationProvider provider = new LanguageDocumentationProvider((specific, generic) -> {
            if (specific.endsWith(".information.0")) {
                return "first\\nparagraph";
            }
            if (specific.endsWith(".information.1")) {
                return null;
            }
            return null;
        });
        List<String> pages = provider.getPages(stack);
        assertEquals(Collections.singletonList("first\n\nparagraph"), pages);
    }

    @Test
    void registryReturnsFirstNonEmptyProvider() {
        DocumentationProvider empty = stack -> Collections.emptyList();
        DocumentationProvider found = stack -> Arrays.asList("page");
        DocumentationRegistry registry = new DocumentationRegistry(Arrays.asList(empty, found));
        assertEquals(Collections.singletonList("page"), registry.pages(new ItemStack(new TestItem())));
        assertNull(registry.pages(null));
    }

    private static final class TestItem extends Item {

        private final String name;

        private TestItem() {
            this("test");
        }

        private TestItem(String name) {
            this.name = name;
            setUnlocalizedName("fuzziperipherals." + name);
        }

        @Override
        public String getUnlocalizedName() {
            return "item.fuzziperipherals." + name;
        }

        @Override
        public String getUnlocalizedName(ItemStack stack) {
            return "item.fuzziperipherals." + name;
        }
    }
}
