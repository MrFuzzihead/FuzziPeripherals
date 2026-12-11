package com.mrfuzzihead.fuzziperipherals.content.pocket;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Single event-bus listener for all motion detectors; avoids one listener per pocket upgrade rebuild. */
public final class PocketMotionEvents {

    private static final Set<PocketMotionPeripheral> ACTIVE = Collections
        .newSetFromMap(new IdentityHashMap<PocketMotionPeripheral, Boolean>());
    private static boolean initialized;

    private PocketMotionEvents() {}

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        MinecraftForge.EVENT_BUS.register(new Listener());
    }

    static void register(PocketMotionPeripheral peripheral) {
        if (peripheral != null) {
            ACTIVE.add(peripheral);
        }
    }

    static void unregister(PocketMotionPeripheral peripheral) {
        ACTIVE.remove(peripheral);
    }

    public static final class Listener {

        @SubscribeEvent
        public void onPlayerInteract(PlayerInteractEvent event) {
            for (PocketMotionPeripheral peripheral : ACTIVE) {
                peripheral.handleInteraction(event);
            }
        }
    }
}
