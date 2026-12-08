package com.mrfuzzihead.fuzziperipherals.client.nei.doc;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

/** Fallback documentation from {@code <item>.information.N} language keys. */
public final class LanguageDocumentationProvider implements DocumentationProvider {

    private static final String NEWLINE_ESCAPE = "\\n";

    interface Translator {

        String translate(String specific, String generic);
    }

    private static final Translator DEFAULT = new Translator() {

        @Override
        public String translate(String specific, String generic) {
            if (StatCollector.canTranslate(specific)) {
                return StatCollector.translateToLocal(specific);
            }
            return StatCollector.canTranslate(generic) ? StatCollector.translateToLocal(generic) : null;
        }
    };

    private final Translator translator;

    public LanguageDocumentationProvider() {
        this(DEFAULT);
    }

    LanguageDocumentationProvider(Translator translator) {
        this.translator = translator;
    }

    @Override
    public List<String> getPages(ItemStack stack) {
        if (stack == null || stack.getItem() == null) {
            return null;
        }
        String specific = stack.getUnlocalizedName() + ".information.";
        String generic = stack.getItem()
            .getUnlocalizedName() + ".information.";
        List<String> pages = new ArrayList<>();
        for (int index = 0;; index++) {
            String translated = translator.translate(specific + index, generic + index);
            if (translated == null) {
                break;
            }
            pages.add(translated.replace(NEWLINE_ESCAPE, "\n\n"));
        }
        return pages;
    }
}
