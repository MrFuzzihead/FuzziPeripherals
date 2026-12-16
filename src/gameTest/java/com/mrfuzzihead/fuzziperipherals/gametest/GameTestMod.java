package com.mrfuzzihead.fuzziperipherals.gametest;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;

import com.mrfuzzihead.fuzziperipherals.api.FuzziPeripheralsAPI;
import com.mrfuzzihead.fuzziperipherals.bootstrap.ModuleRegistry;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartedEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Test-only {@code @Mod}, never shipped. Runs the Phase 1 assertions against a real dedicated server and exits with a
 * marker.
 */
@Mod(
    modid = GameTestMod.MOD_ID,
    name = "FuzziPeripherals Game Tests",
    version = "1.0",
    acceptableRemoteVersions = "*",
    dependencies = "required-after:ComputerCraft;required-after:fuzziperipherals")
public class GameTestMod {

    public static final String MOD_ID = "fuzziperipheralsgametest";
    static final String PREFIX = "[FUZZIP-GAMETEST]";
    static final String OK_MARKER = "FUZZIPERIPHERALS_GAMETEST_OK";
    static final String FAIL_MARKER = "FUZZIPERIPHERALS_GAMETEST_FAILED";

    private static final long COMPUTER_TIMEOUT_MILLIS = 90_000L;
    private boolean ran;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        if (SmokeTestHook.isEnabled()) {
            SmokeTestHook.install();
            return;
        }

        FuzziPeripheralsAPI.registerAdapter(new ChestDebugAdapter());
        FMLCommonHandler.instance()
            .bus()
            .register(this);
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            ComputerChecks.keepAlive();
            SensorEventChecks.tick();
            GlassesComputerChecks.tick();
            GlassesComputerHostChecks.tick();
            GlassesWidgetChecks.tick();
            GlassesWidgetCoverageChecks.tick();
            GlassesPocketComputerChecks.tick();
            GlassesTurtleChecks.tick();
            GlassesWorldChecks.tick();
        }
    }

    @Mod.EventHandler
    public void onServerStarted(FMLServerStartedEvent event) {
        if (ran) {
            return;
        }
        ran = true;

        if (SmokeTestHook.isEnabled()) {
            SmokeTestHook.scheduleExit();
            return;
        }

        try {
            WorldServer overworld = MinecraftServer.getServer()
                .worldServerForDimension(0);
            GameTestChecks.runAll(overworld);
            GameTestChecks.check("core module is loaded", ModuleRegistry.isLoaded("core"));
            GameTestChecks.check("debug block exists for the game test", ContentRegistry.debugPeripheral != null);
            int commandResult = MinecraftServer.getServer()
                .getCommandManager()
                .executeCommand(MinecraftServer.getServer(), "fuzziperipherals modules");
            GameTestChecks.check("/fuzziperipherals modules runs", commandResult > 0);
            int selftestResult = MinecraftServer.getServer()
                .getCommandManager()
                .executeCommand(MinecraftServer.getServer(), "fuzziperipherals selftest");
            GameTestChecks.check("/fuzziperipherals selftest runs", selftestResult > 0);
            GlassesComputerHostCoverageChecks.run(overworld);
            GlassesPocketCoverageChecks.run(overworld);
            GlassesTurtleCoverageChecks.run(overworld);
            ComputerChecks.prepare(overworld);
            GlassesComputerChecks.prepare(overworld);
            GlassesComputerHostChecks.prepare(overworld);
            GlassesTurtleChecks.prepareFixtures(overworld);
        } catch (Throwable t) {
            t.printStackTrace();
            System.out.println(FAIL_MARKER + ": " + t);
            exit(1);
            return;
        }

        Thread worker = new Thread(new Runnable() {

            @Override
            public void run() {
                int[] result;
                try {
                    result = ComputerChecks.run(COMPUTER_TIMEOUT_MILLIS);
                    GlassesComputerChecks.await(30_000L);
                    GlassesComputerHostChecks.await(30_000L);
                    GlassesPocketComputerChecks.await(30_000L);
                    GlassesTurtleChecks.await(30_000L);
                    GlassesWidgetChecks.await(30_000L);
                    GlassesWidgetCoverageChecks.await(45_000L);
                    GlassesWorldChecks.await(30_000L);
                } catch (Throwable t) {
                    t.printStackTrace();
                    System.out.println(FAIL_MARKER + ": " + t);
                    exit(1);
                    return;
                }
                int totalFailures = GameTestChecks.failureCount() + result[0];
                int totalChecks = GameTestChecks.checkCount();
                System.out.println(PREFIX + " " + (totalChecks - totalFailures) + "/" + totalChecks + " checks passed");
                if (totalFailures > 0) {
                    System.out.println(FAIL_MARKER + ": " + totalFailures + " assertion(s) failed");
                    exit(1);
                } else {
                    System.out.println(OK_MARKER);
                    exit(0);
                }
            }
        }, "FuzziPeripherals game test");
        worker.setDaemon(true);
        worker.start();
    }

    static void exit(int status) {
        FMLCommonHandler.instance()
            .exitJava(status, false);
    }
}
