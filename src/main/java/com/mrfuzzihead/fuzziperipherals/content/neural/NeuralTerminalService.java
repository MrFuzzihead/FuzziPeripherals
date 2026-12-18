package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongSupplier;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.shared.computer.core.ServerComputer;

/**
 * Server-authoritative neural terminal open flow: validates the sender's active worn host, applies the configured
 * per-player open-request rate limit, and opens the owner's terminal with the live server instance id.
 */
public final class NeuralTerminalService {

    /** Unique FML GUI id; the integer args carry x=live instance id, y=persistent computer id, z=0. */
    public static final int GUI_ID = 50;

    private static final LongSupplier DEFAULT_CLOCK = new LongSupplier() {

        @Override
        public long getAsLong() {
            return System.currentTimeMillis();
        }
    };

    private static final Map<UUID, RateWindow> RATE_WINDOWS = new HashMap<>();
    private static volatile LongSupplier clock = DEFAULT_CLOCK;

    private NeuralTerminalService() {}

    public static boolean isTerminalEnabled() {
        return Config.coreEnabled && Config.adaptersEnabled && Config.neuralEnabled && Config.neuralDebugHotkeyEnabled;
    }

    public static void reset() {
        synchronized (RATE_WINDOWS) {
            RATE_WINDOWS.clear();
        }
    }

    public static void resetForTest() {
        reset();
        clock = DEFAULT_CLOCK;
    }

    static void setClockForTest(LongSupplier testClock) {
        clock = testClock == null ? DEFAULT_CLOCK : testClock;
    }

    /** Server-side C2S open request. Returns true when the owned terminal GUI was opened for this sender. */
    public static boolean handleOpenRequest(EntityPlayerMP player) {
        if (player == null || !isTerminalEnabled()) {
            return false;
        }
        if (player.isDead || player.worldObj == null) {
            NeuralHostManager.auditDenied(player.getUniqueID(), "open-denied", "dead-or-no-world");
            return false;
        }
        if (!allowRequest(player.getUniqueID())) {
            NeuralHostManager.auditDenied(player.getUniqueID(), "open-rate-limited", "terminal-open");
            return false;
        }
        NeuralComputer computer = NeuralHostManager.ensureActiveComputer(player);
        if (computer == null) {
            NeuralHostManager.auditDenied(player.getUniqueID(), "open-denied", "no-active-host");
            return false;
        }
        if (!NeuralHostManager.isAuthorizedOwner(computer, player)) {
            NeuralHostManager.auditDenied(player.getUniqueID(), "open-denied", "not-authorized");
            return false;
        }
        if (computer.getWorld() != player.worldObj) {
            NeuralHostManager.auditDenied(player.getUniqueID(), "open-denied", "dimension-mismatch");
            return false;
        }
        // The hotkey is the recovery path after a terminal is shut down with Ctrl+T; turn it back on before opening.
        computer.turnOn();
        computer.sendState(player);
        player
            .openGui(FuzziPeripherals.instance, GUI_ID, player.worldObj, computer.getInstanceID(), computer.getID(), 0);
        return true;
    }

    /** Server GUI factory used by FuzziGuiHandler; validates the live instance id and active owner. */
    public static ContainerNeuralComputer createServerContainer(EntityPlayer player, int instanceId) {
        if (!canUseContainer(player, instanceId)) {
            return null;
        }
        return new ContainerNeuralComputer(player, instanceId);
    }

    public static boolean canUseContainer(EntityPlayer player, int instanceId) {
        if (!isTerminalEnabled() || player == null || player.isDead || player.worldObj == null || instanceId < 0) {
            return false;
        }
        ServerComputer live = ComputerCraft.serverComputerRegistry == null ? null
            : ComputerCraft.serverComputerRegistry.get(instanceId);
        if (!(live instanceof NeuralComputer)) {
            return false;
        }
        NeuralComputer neural = (NeuralComputer) live;
        if (!neural.isOwner(player) || neural.getWorld() != player.worldObj) {
            return false;
        }
        return NeuralHostManager.isAuthorizedOwner(neural, player);
    }

    private static synchronized boolean allowRequest(UUID playerId) {
        if (playerId == null) {
            return false;
        }
        int limit = Config.neuralOpenRequestsPerSecond;
        if (limit <= 0) {
            return false;
        }
        long now = clock.getAsLong();
        RateWindow window = RATE_WINDOWS.get(playerId);
        if (window == null || now - window.windowStart >= 1000L || now < window.windowStart) {
            window = new RateWindow(now);
            RATE_WINDOWS.put(playerId, window);
        }
        if (window.count >= limit) {
            return false;
        }
        window.count++;
        return true;
    }

    private static final class RateWindow {

        private final long windowStart;
        private int count;

        private RateWindow(long windowStart) {
            this.windowStart = windowStart;
        }
    }
}
