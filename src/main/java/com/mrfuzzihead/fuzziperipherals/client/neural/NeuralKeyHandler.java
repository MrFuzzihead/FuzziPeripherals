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
    public static final String KEY_CATEGORY = "key.categories.fuzziperipherals";
    public static final int DEFAULT_KEY = Keyboard.KEY_N;

    private static KeyBinding openKey;
    private static boolean registered;

    private NeuralKeyHandler() {}

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        openKey = new KeyBinding(KEY_DESCRIPTION, DEFAULT_KEY, KEY_CATEGORY);
        ClientRegistry.registerKeyBinding(openKey);
        FMLCommonHandler.instance()
            .bus()
            .register(new Listener());
    }

    public static KeyBinding getKeyBinding() {
        return openKey;
    }

    static boolean canRequest(boolean enabled, boolean debugHotkeyEnabled, boolean wearing) {
        return enabled && debugHotkeyEnabled && wearing;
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

    public static final class Listener {

        @SubscribeEvent
        public void onClientTick(TickEvent.ClientTickEvent event) {
            if (event == null || event.phase != TickEvent.Phase.END || openKey == null) {
                return;
            }
            while (openKey.isPressed()) {
                handlePress();
            }
        }
    }
}
