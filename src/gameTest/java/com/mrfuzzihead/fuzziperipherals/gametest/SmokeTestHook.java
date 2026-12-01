package com.mrfuzzihead.fuzziperipherals.gametest;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * {@code -PsmokeTest} exits once a world exists, so CI can prove a real dedicated server boots and shuts down.
 */
final class SmokeTestHook {

    static final String ENABLE_PROPERTY = "fuzziperipherals.smokeTest";
    static final String SUCCESS_MARKER = "FUZZIPERIPHERALS_SMOKE_TEST_OK";

    private static final CountDownLatch WORLD_LOADED = new CountDownLatch(1);
    private static volatile boolean scheduled;

    private SmokeTestHook() {}

    static boolean isEnabled() {
        return Boolean.getBoolean(ENABLE_PROPERTY);
    }

    static void install() {
        MinecraftForge.EVENT_BUS.register(new WorldListener());
    }

    static void scheduleExit() {
        synchronized (SmokeTestHook.class) {
            if (scheduled) {
                return;
            }
            scheduled = true;
        }

        Thread thread = new Thread(new Runnable() {

            @Override
            public void run() {
                try {
                    WORLD_LOADED.await(10, TimeUnit.MINUTES);
                    Thread.sleep(1500L);
                } catch (InterruptedException e) {
                    Thread.currentThread()
                        .interrupt();
                    return;
                }
                System.out.println(SUCCESS_MARKER + ": world loaded, shutting down");
                FMLCommonHandler.instance()
                    .exitJava(0, false);
            }
        }, "FuzziPeripherals smoke test");
        thread.setDaemon(true);
        thread.start();
    }

    /** Public because FML's event bus generates a handler class outside this package. */
    public static final class WorldListener {

        public WorldListener() {}

        @SubscribeEvent
        public void onWorldLoad(WorldEvent.Load event) {
            WORLD_LOADED.countDown();
        }
    }
}
