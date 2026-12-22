package com.mrfuzzihead.fuzziperipherals.client.neural;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;

import org.lwjgl.input.Keyboard;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralSlots;
import com.mrfuzzihead.fuzziperipherals.network.neural.NeuralNetwork;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Client debug hotkey for the initial N3 terminal-opening flow. */
@SideOnly(Side.CLIENT)
public final class NeuralKeyHandler {

    public static final String KEY_DESCRIPTION = "key.fuzziperipherals.neural_open";
    public static final String KEY_DESCRIPTION_LINKS = "key.fuzziperipherals.neural_links";
    public static final String KEY_CATEGORY = "key.categories.fuzziperipherals";
    public static final int DEFAULT_KEY = Keyboard.KEY_N;
    public static final int DEFAULT_KEY_LINKS = Keyboard.KEY_L;

    private static KeyBinding openKey;
    private static KeyBinding linksKey;
    private static boolean registered;

    private NeuralKeyHandler() {}

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        openKey = new KeyBinding(KEY_DESCRIPTION, DEFAULT_KEY, KEY_CATEGORY);
        linksKey = new KeyBinding(KEY_DESCRIPTION_LINKS, DEFAULT_KEY_LINKS, KEY_CATEGORY);
        ClientRegistry.registerKeyBinding(openKey);
        ClientRegistry.registerKeyBinding(linksKey);
        FMLCommonHandler.instance()
            .bus()
            .register(new Listener());
    }

    public static KeyBinding getKeyBinding() {
        return openKey;
    }

    public static KeyBinding getLinksKeyBinding() {
        return linksKey;
    }

    static boolean canRequest(boolean enabled, boolean debugHotkeyEnabled, boolean wearing) {
        return enabled && debugHotkeyEnabled && wearing;
    }

    static boolean canRequestLinks(boolean enabled, boolean linkEnabled, boolean wearing) {
        return enabled && linkEnabled && wearing;
    }

    private static void handlePress() {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft == null || minecraft.thePlayer == null || minecraft.currentScreen != null) {
            return;
        }
        boolean wearing = NeuralSlots.isWearing(minecraft.thePlayer);
        if (!canRequest(
            Config.coreEnabled && Config.adaptersEnabled && Config.neuralEnabled,
            Config.neuralDebugHotkeyEnabled,
            wearing)) {
            return;
        }
        NeuralNetwork.sendOpenRequest();
    }

    private static void handleLinksPress() {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft == null || minecraft.thePlayer == null || minecraft.currentScreen != null) {
            return;
        }
        boolean wearing = NeuralSlots.isWearing(minecraft.thePlayer);
        if (!canRequestLinks(
            Config.coreEnabled && Config.adaptersEnabled && Config.neuralEnabled,
            Config.neuralLinkEnabled,
            wearing)) {
            return;
        }
        NeuralNetwork.sendLinksOpenRequest();
    }

    public static final class Listener {

        @SubscribeEvent
        public void onClientTick(TickEvent.ClientTickEvent event) {
            if (event == null || event.phase != TickEvent.Phase.END) {
                return;
            }
            if (openKey != null) {
                while (openKey.isPressed()) {
                    handlePress();
                }
            }
            if (linksKey != null) {
                while (linksKey.isPressed()) {
                    handleLinksPress();
                }
            }
        }
    }
}
