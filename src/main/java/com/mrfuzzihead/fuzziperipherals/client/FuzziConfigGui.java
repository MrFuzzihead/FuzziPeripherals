package com.mrfuzzihead.fuzziperipherals.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.common.config.ConfigCategory;
import net.minecraftforge.common.config.ConfigElement;
import net.minecraftforge.common.config.Configuration;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;

import cpw.mods.fml.client.config.GuiConfig;
import cpw.mods.fml.client.config.IConfigElement;

/** Forge config GUI generated from the live Configuration categories. */
public final class FuzziConfigGui extends GuiConfig {

    public FuzziConfigGui(GuiScreen parent) {
        super(parent, elements(), FuzziPeripherals.MODID, false, false, "FuzziPeripherals Configuration");
    }

    private static List<IConfigElement> elements() {
        List<IConfigElement> result = new ArrayList<>();
        Configuration configuration = Config.getConfiguration();
        if (configuration == null) {
            return result;
        }
        for (String name : configuration.getCategoryNames()) {
            ConfigCategory category = configuration.getCategory(name);
            if (category != null && !category.isChild()) {
                result.add(new ConfigElement(category));
            }
        }
        return result;
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        Config.reloadFromDisk();
    }
}
