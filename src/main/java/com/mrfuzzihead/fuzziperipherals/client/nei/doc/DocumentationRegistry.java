package com.mrfuzzihead.fuzziperipherals.client.nei.doc;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.item.ItemStack;

/** Provider chain for NEI documentation. Resource pages win over language-key fallbacks. */
public final class DocumentationRegistry {

    private static final DocumentationRegistry INSTANCE = new DocumentationRegistry(
        Arrays.asList(new ResourceDocumentationProvider(), new LanguageDocumentationProvider()));

    private final List<DocumentationProvider> providers;

    DocumentationRegistry(List<DocumentationProvider> providers) {
        this.providers = new ArrayList<>(providers);
    }

    public static List<String> getPages(ItemStack stack) {
        return INSTANCE.pages(stack);
    }

    List<String> pages(ItemStack stack) {
        if (stack == null || stack.getItem() == null) {
            return null;
        }
        for (DocumentationProvider provider : providers) {
            List<String> pages = provider.getPages(stack);
            if (pages != null && !pages.isEmpty()) {
                return pages;
            }
        }
        return null;
    }

    List<DocumentationProvider> providers() {
        return new ArrayList<>(providers);
    }
}
