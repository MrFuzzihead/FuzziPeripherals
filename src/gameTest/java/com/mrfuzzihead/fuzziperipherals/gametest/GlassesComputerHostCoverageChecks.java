package com.mrfuzzihead.fuzziperipherals.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ComputerGlassesHost;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ComputerGlassesHosts;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesCaptureEvents;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesComputerApi;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesComputerApiFactory;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesResolutionCache;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesServerEvents;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesSlots;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWearers;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ItemGlasses;
import com.mrfuzzihead.fuzziperipherals.content.glasses.TileGlassesDebugHost;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesCaptureMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesResolutionReplyMessage;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.filesystem.IMount;
import dan200.computercraft.api.filesystem.IWritableMount;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.shared.computer.blocks.TileComputerBase;
import dan200.computercraft.shared.computer.core.ServerComputer;

/**
 * W5a dedicated-server coverage for binding, per-computer API startup, wearer lifecycle, duplicated terminals and
 * host teardown. Runs synchronously on the server thread without a client.
 */
final class GlassesComputerHostCoverageChecks {

    private static final int BIND_X = 64;
    private static final int BIND_X2 = 66;
    private static final int Y = 120;
    private static final int Z = 28;
    private static final long TERM_API = 0x5A11A001L;
    private static final long TERM_BOUND = 0x5A11A002L;
    private static final long TERM_LIFE = 0x5A11A003L;
    private static final long TERM_REBIND = 0x5A11A004L;
    private static final long TERM_DUP = 0x5A11A005L;
    private static final long TERM_CLEAN = 0x5A11A006L;
    private static final long TERM_STALE = 0x5A11A007L;

    private GlassesComputerHostCoverageChecks() {}

    static void run(WorldServer world) {
        if (!Config.glassesEnabled || ContentRegistry.glasses == null || ComputerCraft.Blocks.computer == null) {
            return;
        }
        ScratchComputer computerA = null;
        ScratchComputer computerB = null;
        List<ComputerGlassesHost> trackedHosts = new ArrayList<>();
        Set<Integer> trackedComputerIds = new HashSet<>();
        Set<Long> trackedTerminals = new HashSet<>();
        GlassesComputerApi api = null;
        try {
            GlassesCaptureEvents.drainForTest();
            checkNoDebugHost("W5a coverage no debug host is registered before computer host checks");

            computerA = placeComputer(world, BIND_X, Y, Z);
            computerB = placeComputer(world, BIND_X2, Y, Z);
            GameTestChecks.check(
                "W5a coverage two real computer tiles provide distinct ids",
                computerA != null && computerB != null
                    && computerA.id > 0
                    && computerB.id > 0
                    && computerA.id != computerB.id);
            if (computerA == null || computerB == null) {
                return;
            }

            bindingChecks(world, computerA, computerB);
            api = apiStartupChecks(world, computerA, computerB, trackedHosts, trackedComputerIds, trackedTerminals);
            apiStartupAfterBindingChecks(world, computerB.id, trackedHosts, trackedComputerIds, trackedTerminals);
            wearerLifecycleChecks(world, trackedHosts, trackedComputerIds, trackedTerminals);
            rebindChecks(world, trackedHosts, trackedComputerIds, trackedTerminals);
            duplicateTerminalChecks(world, trackedHosts, trackedComputerIds, trackedTerminals);
            cleanupChecks(world, trackedHosts, trackedComputerIds, trackedTerminals);

            for (ComputerGlassesHost host : trackedHosts) {
                host.deactivate();
            }
            GlassesServerEvents.drainTasksForTest();
            boolean noComputerEntries = true;
            for (Integer id : trackedComputerIds) {
                if (ComputerGlassesHosts.get(id) != null) {
                    noComputerEntries = false;
                }
            }
            boolean noTerminalEntries = true;
            for (Long terminalId : trackedTerminals) {
                if (GlassesHostRegistry.get(terminalId) != null) {
                    noTerminalEntries = false;
                }
            }
            GameTestChecks
                .check("W5a coverage temporary hosts leave no stale computer host entries", noComputerEntries);
            GameTestChecks
                .check("W5a coverage temporary hosts leave no stale terminal registry entries", noTerminalEntries);
        } catch (Throwable t) {
            GameTestChecks.check("W5a coverage completed without an exception", false);
            System.out.println(GameTestMod.PREFIX + " FAIL W5a coverage exception: " + t);
            t.printStackTrace();
        } finally {
            if (api != null) {
                try {
                    api.shutdown();
                } catch (RuntimeException ignored) {
                    // Best-effort cleanup for a failed assertion path.
                }
            }
            for (ComputerGlassesHost host : trackedHosts) {
                try {
                    host.deactivate();
                } catch (RuntimeException ignored) {
                    // Best-effort cleanup for a failed assertion path.
                }
            }
            GlassesServerEvents.drainTasksForTest();
            if (computerA != null) {
                removeComputer(world, computerA);
            }
            if (computerB != null) {
                removeComputer(world, computerB);
            }
            GlassesWearers.reset();
            GlassesSlots.setActive(null);
            GlassesResolutionCache.clearAll();
        }
    }

    private static void checkNoDebugHost(String name) {
        boolean absent = true;
        for (Object host : GlassesHostRegistry.all()) {
            if (host instanceof TileGlassesDebugHost) {
                absent = false;
            }
        }
        GameTestChecks.check(name, absent);
    }

    private static void bindingChecks(WorldServer world, ScratchComputer computerA, ScratchComputer computerB) {
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        FakePlayer player = wearer(world, "W5aBindWearer");
        player.inventory.currentItem = 0;
        player.inventory.setInventorySlotContents(0, stack);

        GameTestChecks.check(
            "W5a coverage new glasses have no fixed computer binding",
            !ComputerBinding.isBound(stack) && ComputerBinding.getComputerId(stack) == 0);
        GameTestChecks.check(
            "W5a coverage right-click binds unbound glasses to a real computer",
            item.onItemUse(stack, player, world, computerA.x, computerA.y, computerA.z, 1, 0.5F, 0.5F, 0.5F)
                && ComputerBinding.getComputerId(stack) == computerA.id);
        long terminalId = TerminalId.get(stack);
        GameTestChecks.check("W5a coverage binding assigns and preserves a positive terminal id", terminalId > 0L);

        player.setSneaking(false);
        boolean sameBind = item
            .onItemUse(stack, player, world, computerA.x, computerA.y, computerA.z, 1, 0.5F, 0.5F, 0.5F);
        GameTestChecks.check(
            "W5a coverage right-click same computer is a no-op",
            sameBind && ComputerBinding.getComputerId(stack) == computerA.id && TerminalId.get(stack) == terminalId);

        boolean refusedReplace = item
            .onItemUse(stack, player, world, computerB.x, computerB.y, computerB.z, 1, 0.5F, 0.5F, 0.5F);
        GameTestChecks.check(
            "W5a coverage non-sneak right-click keeps the existing computer binding",
            refusedReplace && ComputerBinding.getComputerId(stack) == computerA.id
                && TerminalId.get(stack) == terminalId);

        player.setSneaking(true);
        boolean replaced = item
            .onItemUse(stack, player, world, computerB.x, computerB.y, computerB.z, 1, 0.5F, 0.5F, 0.5F);
        GameTestChecks.check(
            "W5a coverage sneak right-click replaces the computer binding and preserves terminal",
            replaced && ComputerBinding.getComputerId(stack) == computerB.id && TerminalId.get(stack) == terminalId);
        player.setSneaking(false);

        item.clearComputerBinding(stack);
        GameTestChecks.check(
            "W5a coverage clear removes computer binding and preserves terminal",
            !ComputerBinding.isBound(stack) && TerminalId.get(stack) == terminalId);

        boolean rebound = item
            .onItemUse(stack, player, world, computerA.x, computerA.y, computerA.z, 1, 0.5F, 0.5F, 0.5F);
        GameTestChecks.check(
            "W5a coverage cleared glasses can bind again with the same terminal",
            rebound && ComputerBinding.getComputerId(stack) == computerA.id && TerminalId.get(stack) == terminalId);

        TileGlassesDebugHost debug = new TileGlassesDebugHost();
        debug.validate();
        long debugTerminal = debug.getTerminalId();
        ItemStack debugStack = new ItemStack(new ItemGlasses());
        TerminalId.set(debugStack, debugTerminal);
        ((ItemGlasses) debugStack.getItem()).bindToComputer(debugStack, computerA.id);
        GameTestChecks.check(
            "W5a coverage binding to a computer avoids a debug-host terminal",
            ComputerBinding.getComputerId(debugStack) == computerA.id && TerminalId.get(debugStack) > 0L
                && TerminalId.get(debugStack) != debugTerminal);
        debug.invalidate();
    }

    private static GlassesComputerApi apiStartupChecks(WorldServer world, ScratchComputer computerA,
        ScratchComputer computerB, List<ComputerGlassesHost> trackedHosts, Set<Integer> trackedComputerIds,
        Set<Long> trackedTerminals) {
        GlassesComputerApiFactory factory = new GlassesComputerApiFactory();
        GameTestChecks.check(
            "W5a coverage API factory publishes the glasses global",
            Arrays.equals(new String[] { "glasses" }, factory.getNames()));

        FakePlayer player = wearer(world, "W5aApiWearer");
        ItemStack stack = new ItemStack(ContentRegistry.glasses);
        TerminalId.set(stack, TERM_API);
        player.inventory.armorInventory[3] = stack;
        GlassesWearers.setSource(() -> Collections.<EntityPlayerMP>singletonList(player));

        StubComputerAccess access = new StubComputerAccess(computerA.id);
        GlassesComputerApi api = new GlassesComputerApi(access);
        trackedComputerIds.add(computerA.id);
        trackedTerminals.add(TERM_API);
        trackedHosts.add(api.getHost());
        GameTestChecks.check("W5a coverage API reports the real computer id", api.getComputerId() == computerA.id);

        api.startup();
        GlassesServerEvents.drainTasksForTest();
        GameTestChecks.check(
            "W5a coverage API startup before binding registers the computer host",
            ComputerGlassesHosts.get(computerA.id) == api.getHost());
        GameTestChecks.check(
            "W5a coverage API startup before binding has no active session",
            !api.getHost()
                .isSessionActive()
                && api.getHost()
                    .getTerminalId() == 0L);
        GameTestChecks.check(
            "W5a coverage API before binding getGuid returns zero",
            TerminalId.format(0L)
                .equals(invokeApiFirst(api, "getGuid")));
        GameTestChecks.check(
            "W5a coverage API before binding has no users",
            api.getHost()
                .getUsers()
                .isEmpty());
        GameTestChecks.check(
            "W5a coverage API startup attached the computer access",
            api.getHost()
                .hasComputers());

        ((ItemGlasses) stack.getItem()).bindToComputer(stack, computerA.id);
        api.advance(0.05D);
        GlassesServerEvents.drainTasksForTest();
        GameTestChecks.check(
            "W5a coverage binding after API startup resolves the wearer session",
            api.getHost()
                .isSessionActive()
                && api.getHost()
                    .getTerminalId() == TERM_API);
        GameTestChecks.check(
            "W5a coverage resolved computer host is registered by terminal id",
            GlassesHostRegistry.get(TERM_API) == api.getHost());
        GameTestChecks.check(
            "W5a coverage resolved host is computer-bound and not a debug host",
            api.getHost() instanceof ComputerGlassesHost
                && !(world.getTileEntity(computerA.x, computerA.y, computerA.z) instanceof TileGlassesDebugHost));
        GameTestChecks.check(
            "W5a coverage resolved computer host lists the wearer",
            api.getHost()
                .getUsers()
                .size() == 1
                && api.getHost()
                    .getUsers()
                    .get(0) == player);
        GameTestChecks.check(
            "W5a coverage API getGuid returns the resolved terminal",
            TerminalId.format(TERM_API)
                .equals(invokeApiFirst(api, "getGuid")));

        Object[] users = invokeApi(api, "getUsers");
        GameTestChecks.check(
            "W5a coverage API getUsers returns a one-user table",
            users != null && users.length > 0 && users[0] instanceof Map && ((Map<?, ?>) users[0]).size() == 1);
        Object[] surfaceResult = invokeApi(api, "getSurface");
        GameTestChecks.check(
            "W5a coverage API getSurface returns an object",
            surfaceResult != null && surfaceResult.length > 0 && surfaceResult[0] != null);
        Object[] globalResult = invokeApi(api, "getGlobalSurface");
        GameTestChecks.check(
            "W5a coverage API getGlobalSurface returns an object",
            globalResult != null && globalResult.length > 0 && globalResult[0] != null);
        Object[] added = invokeApi(api, "addText", 3.0D, 4.0D, "w5a-api", 0xFFFFFF);
        GameTestChecks.check(
            "W5a coverage API addText updates the computer host surface",
            added != null && added.length > 0
                && added[0] != null
                && api.getHost()
                    .getGlobalSurface()
                    .snapshotTexts()
                    .size() == 1
                && "w5a-api".equals(
                    api.getHost()
                        .getGlobalSurface()
                        .snapshotTexts()
                        .get(0).text));
        invokeApi(api, "clear");
        GameTestChecks.check(
            "W5a coverage API clear empties the computer host surface",
            api.getHost()
                .getGlobalSurface()
                .snapshotTexts()
                .isEmpty()
                && api.getHost()
                    .getGlobalSurface()
                    .getAllIds()
                    .isEmpty());
        Object[] privateSurface = invokeApi(api, "getPrivateSurface", "W5aApiWearer");
        GameTestChecks.check(
            "W5a coverage API getPrivateSurface returns the wearer surface",
            privateSurface != null && privateSurface.length > 0
                && privateSurface[0] != null
                && api.getHost()
                    .getPrivateSurface(player) != null);
        Object[] captureControl = invokeApi(api, "getCaptureControl", "W5aApiWearer");
        GameTestChecks.check(
            "W5a coverage API getCaptureControl returns a control object",
            captureControl != null && captureControl.length > 0 && captureControl[0] != null);

        Object[] messageId = invokeApi(api, "addMessage", "w5a-passive", 0xABCDEF, 0.75D);
        GameTestChecks.check(
            "W5a coverage API addMessage queues a passive message",
            messageId != null && messageId.length > 0
                && messageId[0] instanceof Number
                && ((Number) messageId[0]).intValue() > 0
                && api.getHost()
                    .getMessages()
                    .size() == 1);
        Object[] messages = invokeApi(api, "getMessages");
        GameTestChecks.check(
            "W5a coverage API getMessages returns the queued message table",
            messages != null && messages.length > 0
                && messages[0] instanceof Map
                && ((Map<?, ?>) messages[0]).size() == 1);
        invokeApi(api, "setHudBackground", 0x123456, 0.5D);
        GameTestChecks.check(
            "W5a coverage API setHudBackground updates the host HUD",
            api.getHost()
                .getHudBackground() == 0x123456
                && Math.abs(
                    api.getHost()
                        .getHudBackgroundAlpha() - 0.5F)
                    < 0.001F);
        invokeApi(api, "setHudVisible", true);
        GameTestChecks.check(
            "W5a coverage API setHudVisible enables the host HUD",
            api.getHost()
                .isHudVisible());
        invokeApi(api, "clearMessages");
        GameTestChecks.check(
            "W5a coverage API clearMessages empties the host queue",
            api.getHost()
                .getMessages()
                .isEmpty());

        access.clearEvents();
        enqueueCapture(player, TERM_API, GlassesCaptureMessage.CAPTURE_START, 0, 0);
        enqueueCapture(player, TERM_API, GlassesCaptureMessage.KEY_DOWN, 30, 97);
        GlassesCaptureEvents.drainForTest();
        GameTestChecks.check(
            "W5a coverage API capture dispatches glasses_capture to the computer",
            access.hasEvent("glasses_capture"));
        GameTestChecks.check(
            "W5a coverage API capture dispatches glasses_key_down to the computer",
            access.hasEvent("glasses_key_down"));

        api.shutdown();
        GlassesServerEvents.drainTasksForTest();
        GameTestChecks.check(
            "W5a coverage API shutdown clears the computer host map",
            ComputerGlassesHosts.get(computerA.id) == null);
        GameTestChecks
            .check("W5a coverage API shutdown clears the terminal registry", GlassesHostRegistry.get(TERM_API) == null);
        GameTestChecks.check(
            "W5a coverage API shutdown clears the session and computer handles",
            !api.getHost()
                .isSessionActive()
                && !api.getHost()
                    .hasComputers());
        return api;
    }

    private static void apiStartupAfterBindingChecks(WorldServer world, int computerId,
        List<ComputerGlassesHost> trackedHosts, Set<Integer> trackedComputerIds, Set<Long> trackedTerminals) {
        FakePlayer player = wearer(world, "W5aBoundWearer");
        ItemStack stack = new ItemStack(ContentRegistry.glasses);
        TerminalId.set(stack, TERM_BOUND);
        ComputerBinding.bind(stack, computerId);
        player.inventory.armorInventory[3] = stack;
        GlassesWearers.setSource(() -> Collections.<EntityPlayerMP>singletonList(player));
        trackedComputerIds.add(computerId);
        trackedTerminals.add(TERM_BOUND);

        StubComputerAccess access = new StubComputerAccess(computerId);
        GlassesComputerApi api = new GlassesComputerApi(access);
        trackedHosts.add(api.getHost());
        api.startup();
        GlassesServerEvents.drainTasksForTest();
        GameTestChecks.check(
            "W5a coverage API startup after binding resolves immediately",
            api.getHost()
                .isSessionActive()
                && api.getHost()
                    .getTerminalId() == TERM_BOUND
                && GlassesHostRegistry.get(TERM_BOUND) == api.getHost());
        GameTestChecks.check(
            "W5a coverage API startup after binding getGuid and getUsers work",
            TerminalId.format(TERM_BOUND)
                .equals(invokeApiFirst(api, "getGuid"))
                && api.getHost()
                    .getUsers()
                    .size() == 1);
        api.shutdown();
        GlassesServerEvents.drainTasksForTest();
        GameTestChecks.check(
            "W5a coverage API startup after binding shutdown clears host maps",
            ComputerGlassesHosts.get(computerId) == null && GlassesHostRegistry.get(TERM_BOUND) == null);

        final Throwable[] failure = new Throwable[1];
        StubComputerAccess workerAccess = new StubComputerAccess(computerId);
        final GlassesComputerApi workerApi = new GlassesComputerApi(workerAccess);
        trackedHosts.add(workerApi.getHost());
        runWorker("startup", failure, new Runnable() {

            @Override
            public void run() {
                workerApi.startup();
            }
        });
        GameTestChecks.check(
            "W5a coverage worker API startup defers host registration to the server tick",
            failure[0] == null && ComputerGlassesHosts.get(computerId) == null);
        GlassesServerEvents.drainTasksForTest();
        GameTestChecks.check(
            "W5a coverage worker API startup registers after server tick drain",
            failure[0] == null && ComputerGlassesHosts.get(computerId) == workerApi.getHost()
                && GlassesHostRegistry.get(TERM_BOUND) == workerApi.getHost());
        runWorker("shutdown", failure, new Runnable() {

            @Override
            public void run() {
                workerApi.shutdown();
            }
        });
        GameTestChecks.check(
            "W5a coverage worker API shutdown defers cleanup to the server tick",
            failure[0] == null && ComputerGlassesHosts.get(computerId) == workerApi.getHost()
                && GlassesHostRegistry.get(TERM_BOUND) == workerApi.getHost());
        GlassesServerEvents.drainTasksForTest();
        GameTestChecks.check(
            "W5a coverage worker API shutdown clears host maps after server tick drain",
            failure[0] == null && ComputerGlassesHosts.get(computerId) == null
                && GlassesHostRegistry.get(TERM_BOUND) == null);
    }

    private static void wearerLifecycleChecks(WorldServer world, List<ComputerGlassesHost> trackedHosts,
        Set<Integer> trackedComputerIds, Set<Long> trackedTerminals) {
        int computerId = 52001;
        FakePlayer player = wearer(world, "W5aLifeWearer");
        ItemStack stack = new ItemStack(ContentRegistry.glasses);
        TerminalId.set(stack, TERM_LIFE);
        ComputerBinding.bind(stack, computerId);
        player.inventory.armorInventory[3] = stack;
        GlassesWearers.setSource(() -> Collections.<EntityPlayerMP>singletonList(player));
        trackedComputerIds.add(computerId);
        trackedTerminals.add(TERM_LIFE);

        ComputerGlassesHost host = new ComputerGlassesHost(computerId);
        trackedHosts.add(host);
        host.activate();
        GlassesServerEvents.drainTasksForTest();
        StubComputerAccess access = new StubComputerAccess(computerId);
        host.addComputer(access);
        int textId = addText(host, 1, 1, "persistent", 0xFFFFFF);
        host.addMessage("before-detach", 0xFFFFFF, 1.0F);
        host.setHudBackground(0x112233, 0.5F);
        host.setHudVisible(true);
        GameTestChecks.check(
            "W5a coverage lifecycle host active with preserve surface",
            host.isSessionActive() && GlassesHostRegistry.get(TERM_LIFE) == host
                && host.getGlobalSurface()
                    .getById(textId) != null);

        host.onUserDetached(player);
        GameTestChecks.check(
            "W5a coverage wearer detach callback resets passive HUD and messages",
            host.getMessages()
                .isEmpty() && host.getHudBackground() == 0
                && host.getHudBackgroundAlpha() == 0.0F
                && !host.isHudVisible());
        GameTestChecks.check(
            "W5a coverage wearer detach callback preserves surface objects",
            host.getGlobalSurface()
                .getAllIds()
                .size() == 1
                && host.getGlobalSurface()
                    .getById(textId) != null
                && "persistent".equals(
                    host.getGlobalSurface()
                        .getById(textId)
                        .toEntry().text));

        GlassesWearers.setSource(Collections::<EntityPlayerMP>emptyList);
        host.refresh();
        GameTestChecks.check(
            "W5a coverage wearer detach unregisters terminal and clears active users",
            GlassesHostRegistry.get(TERM_LIFE) == null && host.getUsers()
                .isEmpty());
        GameTestChecks.check(
            "W5a coverage wearer detach keeps session terminal and surface state",
            host.isSessionActive() && host.getTerminalId() == TERM_LIFE
                && host.getGlobalSurface()
                    .getById(textId) != null);

        access.clearEvents();
        enqueueCapture(player, TERM_LIFE, GlassesCaptureMessage.CAPTURE_START, 0, 0);
        GlassesCaptureEvents.drainForTest();
        GameTestChecks.check(
            "W5a coverage detached wearer capture is dropped while terminal is unregistered",
            !access.hasEvent("glasses_capture"));

        GlassesWearers.setSource(() -> Collections.<EntityPlayerMP>singletonList(player));
        host.refresh();
        GameTestChecks.check(
            "W5a coverage wearer reattach rejoins terminal registry and users",
            GlassesHostRegistry.get(TERM_LIFE) == host && host.getUsers()
                .size() == 1
                && host.getUsers()
                    .get(0) == player);
        GameTestChecks.check(
            "W5a coverage wearer reattach preserves the same surface object",
            host.getGlobalSurface()
                .getAllIds()
                .size() == 1
                && host.getGlobalSurface()
                    .getById(textId) != null
                && "persistent".equals(
                    host.getGlobalSurface()
                        .getById(textId)
                        .toEntry().text));

        access.clearEvents();
        enqueueCapture(player, TERM_LIFE, GlassesCaptureMessage.CAPTURE_START, 0, 0);
        GlassesCaptureEvents.drainForTest();
        GameTestChecks
            .check("W5a coverage reattached wearer capture dispatches again", access.hasEvent("glasses_capture"));

        host.addMessage("before-dimension", 0xFFFFFF, 1.0F);
        host.setHudBackground(0x223344, 0.75F);
        host.setHudVisible(true);
        host.onUserDimensionChanged(player);
        GameTestChecks.check(
            "W5a coverage dimension change resets passive HUD and messages",
            host.getMessages()
                .isEmpty() && host.getHudBackground() == 0
                && host.getHudBackgroundAlpha() == 0.0F
                && !host.isHudVisible());
        GameTestChecks.check(
            "W5a coverage dimension change preserves surface objects",
            host.getGlobalSurface()
                .getById(textId) != null && "persistent".equals(
                    host.getGlobalSurface()
                        .getById(textId)
                        .toEntry().text));

        host.deactivate();
        GlassesServerEvents.drainTasksForTest();
    }

    private static void rebindChecks(WorldServer world, List<ComputerGlassesHost> trackedHosts,
        Set<Integer> trackedComputerIds, Set<Long> trackedTerminals) {
        int oldComputerId = 53001;
        int newComputerId = 53002;
        FakePlayer player = wearer(world, "W5aRebindWearer");
        ItemStack stack = new ItemStack(ContentRegistry.glasses);
        TerminalId.set(stack, TERM_REBIND);
        ComputerBinding.bind(stack, oldComputerId);
        player.inventory.armorInventory[3] = stack;
        GlassesWearers.setSource(() -> Collections.<EntityPlayerMP>singletonList(player));
        trackedComputerIds.add(oldComputerId);
        trackedComputerIds.add(newComputerId);
        trackedTerminals.add(TERM_REBIND);

        ComputerGlassesHost oldHost = new ComputerGlassesHost(oldComputerId);
        ComputerGlassesHost newHost = new ComputerGlassesHost(newComputerId);
        trackedHosts.add(oldHost);
        trackedHosts.add(newHost);
        oldHost.activate();
        oldHost.addComputer(new StubComputerAccess(oldComputerId));
        addText(oldHost, 1, 1, "old", 0xFFFFFF);
        newHost.activate();
        GlassesServerEvents.drainTasksForTest();
        GameTestChecks.check(
            "W5a coverage new host stays inactive while wearer is bound to old computer",
            GlassesHostRegistry.get(TERM_REBIND) == oldHost && !newHost.isSessionActive()
                && newHost.getUsers()
                    .isEmpty());
        GameTestChecks.check(
            "W5a coverage inactive new host rejects the still-bound wearer",
            oldHost.acceptsUser(player) && !newHost.acceptsUser(player));

        ((ItemGlasses) stack.getItem()).bindToComputer(stack, newComputerId);
        GameTestChecks.check(
            "W5a coverage rebind to another computer preserves the terminal id",
            ComputerBinding.getComputerId(stack) == newComputerId && TerminalId.get(stack) == TERM_REBIND);

        oldHost.refresh();
        newHost.refresh();
        GameTestChecks.check(
            "W5a coverage rebind detaches the old host from the terminal registry",
            GlassesHostRegistry.get(TERM_REBIND) == newHost && !containsHost(oldHost));
        GameTestChecks.check(
            "W5a coverage rebind attaches the new host and user",
            newHost.isSessionActive() && newHost.getTerminalId() == TERM_REBIND
                && newHost.getUsers()
                    .size() == 1
                && newHost.getUsers()
                    .get(0) == player);
        GameTestChecks.check(
            "W5a coverage rebind old host rejects user and new host accepts user",
            !oldHost.acceptsUser(player) && newHost.acceptsUser(player));
        addText(newHost, 2, 2, "new", 0xFFFFFF);
        GameTestChecks.check(
            "W5a coverage rebound host starts with fresh surface state",
            newHost.getGlobalSurface()
                .getAllIds()
                .size() == 1 && "new".equals(
                    newHost.getGlobalSurface()
                        .snapshotTexts()
                        .get(0).text));
        oldHost.deactivate();
        newHost.deactivate();
        GlassesServerEvents.drainTasksForTest();
    }

    private static void duplicateTerminalChecks(WorldServer world, List<ComputerGlassesHost> trackedHosts,
        Set<Integer> trackedComputerIds, Set<Long> trackedTerminals) {
        int firstComputerId = 54001;
        int secondComputerId = 54002;
        FakePlayer owner = wearer(world, "W5aDupOwner");
        ItemStack ownerStack = new ItemStack(ContentRegistry.glasses);
        TerminalId.set(ownerStack, TERM_DUP);
        ComputerBinding.bind(ownerStack, firstComputerId);
        owner.inventory.armorInventory[3] = ownerStack;
        FakePlayer copied = wearer(world, "W5aDupCopied");
        ItemStack copiedStack = new ItemStack(ContentRegistry.glasses);
        TerminalId.set(copiedStack, TERM_DUP);
        ComputerBinding.bind(copiedStack, secondComputerId);
        copied.inventory.armorInventory[3] = copiedStack;
        GlassesWearers.setSource(() -> Arrays.<EntityPlayerMP>asList(owner, copied));
        trackedComputerIds.add(firstComputerId);
        trackedComputerIds.add(secondComputerId);
        trackedTerminals.add(TERM_DUP);

        ComputerGlassesHost ownerHost = new ComputerGlassesHost(firstComputerId);
        ComputerGlassesHost copyHost = new ComputerGlassesHost(secondComputerId);
        trackedHosts.add(ownerHost);
        trackedHosts.add(copyHost);
        ownerHost.activate();
        copyHost.activate();
        StubComputerAccess ownerAccess = new StubComputerAccess(firstComputerId);
        ownerHost.addComputer(ownerAccess);
        GlassesServerEvents.drainTasksForTest();
        GameTestChecks.check(
            "W5a coverage copied terminal cannot steal an active terminal owner",
            GlassesHostRegistry.get(TERM_DUP) == ownerHost && !copyHost.isSessionActive());
        GameTestChecks.check(
            "W5a coverage owning host accepts its wearer and rejects the copied wearer",
            ownerHost.acceptsUser(owner) && !ownerHost.acceptsUser(copied));
        GameTestChecks.check(
            "W5a coverage duplicate host remains inactive and rejects the copied wearer",
            copyHost.getUsers()
                .isEmpty() && !copyHost.acceptsUser(copied));

        ownerAccess.clearEvents();
        GameTestChecks.check(
            "W5a coverage copied wearer is terminal-authorized but host-rejected",
            GlassesCaptureEvents.isAuthorized(copied, TERM_DUP));
        enqueueCapture(copied, TERM_DUP, GlassesCaptureMessage.CAPTURE_START, 0, 0);
        GlassesCaptureEvents.drainForTest();
        GameTestChecks.check(
            "W5a coverage copied wearer capture is dropped by host authorization",
            !ownerAccess.hasEvent("glasses_capture"));
        enqueueCapture(owner, TERM_DUP, GlassesCaptureMessage.CAPTURE_START, 0, 0);
        GlassesCaptureEvents.drainForTest();
        GameTestChecks.check(
            "W5a coverage owning wearer capture is delivered to the owning host",
            ownerAccess.hasEvent("glasses_capture"));

        GlassesWearers.setSource(() -> Collections.<EntityPlayerMP>singletonList(copied));
        ownerHost.refresh();
        copyHost.refresh();
        GameTestChecks.check(
            "W5a coverage copied terminal takes over only after the original owner releases",
            GlassesHostRegistry.get(TERM_DUP) == copyHost && copyHost.isSessionActive()
                && copyHost.acceptsUser(copied)
                && !containsHost(ownerHost));
        ownerHost.deactivate();
        copyHost.deactivate();
        GlassesServerEvents.drainTasksForTest();
    }

    private static void cleanupChecks(WorldServer world, List<ComputerGlassesHost> trackedHosts,
        Set<Integer> trackedComputerIds, Set<Long> trackedTerminals) {
        int computerId = 55001;
        FakePlayer player = wearer(world, "W5aCleanupWearer");
        ItemStack stack = new ItemStack(ContentRegistry.glasses);
        TerminalId.set(stack, TERM_CLEAN);
        ComputerBinding.bind(stack, computerId);
        player.inventory.armorInventory[3] = stack;
        GlassesWearers.setSource(() -> Collections.<EntityPlayerMP>singletonList(player));
        trackedComputerIds.add(computerId);
        trackedTerminals.add(TERM_CLEAN);

        ComputerGlassesHost host = new ComputerGlassesHost(computerId);
        trackedHosts.add(host);
        host.activate();
        GlassesServerEvents.drainTasksForTest();
        StubComputerAccess access = new StubComputerAccess(computerId);
        host.addComputer(access);
        addText(host, 1, 1, "cleanup", 0xFFFFFF);
        host.addMessage("cleanup", 0xFFFFFF, 1.0F);
        host.setHudVisible(true);
        GameTestChecks
            .check(
                "W5a coverage cleanup setup accepted resolution cache entry",
                GlassesResolutionCache.accept(player, new GlassesResolutionReplyMessage(TERM_CLEAN, 0, 320, 180))
                    == GlassesResolutionCache.Result.ACCEPTED
                    && GlassesResolutionCache.get(player, TERM_CLEAN) != null);

        host.deactivate();
        GameTestChecks.check(
            "W5a coverage host deactivation is deferred to the server tick",
            ComputerGlassesHosts.get(computerId) == host && GlassesHostRegistry.get(TERM_CLEAN) == host
                && host.hasComputers());
        GlassesServerEvents.drainTasksForTest();
        GameTestChecks.check(
            "W5a coverage host deactivation removes the computer host map entry",
            ComputerGlassesHosts.get(computerId) == null);
        GameTestChecks.check(
            "W5a coverage host deactivation removes the terminal registry entry",
            GlassesHostRegistry.get(TERM_CLEAN) == null);
        GameTestChecks.check(
            "W5a coverage host deactivation clears session and computer handles",
            !host.isSessionActive() && host.getTerminalId() == 0L && !host.hasComputers());
        GameTestChecks.check(
            "W5a coverage host deactivation clears surface and resolution cache",
            host.getGlobalSurface()
                .getAllIds()
                .isEmpty()
                && host.getMessages()
                    .isEmpty()
                && !host.isHudVisible()
                && GlassesResolutionCache.get(player, TERM_CLEAN) == null);

        int staleComputerId = 55002;
        FakePlayer stalePlayer = wearer(world, "W5aStaleWearer");
        ItemStack staleStack = new ItemStack(ContentRegistry.glasses);
        TerminalId.set(staleStack, TERM_STALE);
        ComputerBinding.bind(staleStack, staleComputerId);
        stalePlayer.inventory.armorInventory[3] = staleStack;
        GlassesWearers.setSource(() -> Collections.<EntityPlayerMP>singletonList(stalePlayer));
        trackedComputerIds.add(staleComputerId);
        trackedTerminals.add(TERM_STALE);

        ComputerGlassesHost stale = new ComputerGlassesHost(staleComputerId);
        trackedHosts.add(stale);
        stale.activate();
        GlassesServerEvents.drainTasksForTest();
        stale.addComputer(new StubComputerAccess(staleComputerId));
        addText(stale, 1, 1, "stale", 0xFFFFFF);
        ComputerGlassesHost fresh = new ComputerGlassesHost(staleComputerId);
        trackedHosts.add(fresh);
        ComputerGlassesHosts.register(fresh);
        GameTestChecks.check(
            "W5a coverage replacing a computer host updates the host map",
            ComputerGlassesHosts.get(staleComputerId) == fresh);
        GameTestChecks.check(
            "W5a coverage replacing a computer host tears down the stale session and handles",
            !stale.isSessionActive() && !stale.hasComputers() && stale.getTerminalId() == 0L);
        GameTestChecks.check(
            "W5a coverage replacing a computer host clears the stale terminal registry entry",
            GlassesHostRegistry.get(TERM_STALE) == null);
        fresh.activate();
        GlassesServerEvents.drainTasksForTest();
        GameTestChecks.check(
            "W5a coverage fresh replacement host resolves and registers the terminal",
            GlassesHostRegistry.get(TERM_STALE) == fresh && fresh.isSessionActive()
                && fresh.getTerminalId() == TERM_STALE);
        fresh.deactivate();
        GlassesServerEvents.drainTasksForTest();
    }

    private static ScratchComputer placeComputer(WorldServer world, int x, int y, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            world.setBlock(x + dx, y - 1, z, Blocks.stone);
            world.setBlockToAir(x + dx, y, z);
        }
        world.setBlock(x, y, z, ComputerCraft.Blocks.computer, 0, 3);
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof TileComputerBase)) {
            return null;
        }
        TileComputerBase computerTile = (TileComputerBase) tile;
        ServerComputer server = computerTile.createServerComputer();
        if (server == null) {
            return null;
        }
        computerTile.updateInput();
        return new ScratchComputer(server, server.getID(), x, y, z);
    }

    private static void removeComputer(WorldServer world, ScratchComputer computer) {
        if (computer.computer != null) {
            computer.computer.shutdown();
        }
        world.setBlockToAir(computer.x, computer.y, computer.z);
    }

    private static FakePlayer wearer(WorldServer world, String name) {
        return FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), name));
    }

    private static int addText(ComputerGlassesHost host, double x, double y, String text, int color) {
        try {
            return host.getGlobalSurface()
                .addText(x, y, text, color)
                .getId();
        } catch (dan200.computercraft.api.lua.LuaException e) {
            throw new RuntimeException(e);
        }
    }

    private static void enqueueCapture(EntityPlayerMP player, long terminalId, int type, int key, int character) {
        GlassesCaptureEvents.enqueue(player, new GlassesCaptureMessage(terminalId, type, key, character, 0, 0, 0, 0));
    }

    private static Object[] invokeApi(GlassesComputerApi api, String method, Object... args) {
        int index = Arrays.asList(api.getMethodNames())
            .indexOf(method);
        if (index < 0) {
            return null;
        }
        try {
            Object result = api.callMethod(null, index, args);
            if (result instanceof Object[]) {
                return (Object[]) result;
            }
            return new Object[] { result };
        } catch (Exception e) {
            System.out.println(GameTestMod.PREFIX + " FAIL W5a API call " + method + " threw " + e);
            return null;
        }
    }

    private static Object invokeApiFirst(GlassesComputerApi api, String method, Object... args) {
        Object[] result = invokeApi(api, method, args);
        return result == null || result.length == 0 ? null : result[0];
    }

    private static void runWorker(String action, Throwable[] failure, Runnable runnable) {
        Thread worker = new Thread(runnable, "ComputerCraft worker");
        worker.start();
        try {
            worker.join(5000L);
        } catch (InterruptedException e) {
            Thread.currentThread()
                .interrupt();
            failure[0] = e;
            return;
        }
        if (worker.isAlive()) {
            failure[0] = new IllegalStateException("worker " + action + " did not finish");
        }
    }

    private static boolean containsHost(ComputerGlassesHost host) {
        for (Object registered : GlassesHostRegistry.all()) {
            if (registered == host) {
                return true;
            }
        }
        return false;
    }

    private static final class ScratchComputer {

        private final ServerComputer computer;
        private final int id;
        private final int x;
        private final int y;
        private final int z;

        private ScratchComputer(ServerComputer computer, int id, int x, int y, int z) {
            this.computer = computer;
            this.id = id;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private static final class StubComputerAccess implements IComputerAccess {

        private final int id;
        private final List<String> events = new ArrayList<>();
        private final List<Object[]> eventArgs = new ArrayList<>();

        private StubComputerAccess(int id) {
            this.id = id;
        }

        private void clearEvents() {
            events.clear();
            eventArgs.clear();
        }

        private boolean hasEvent(String name) {
            return events.contains(name);
        }

        @Override
        public String mount(String name, IMount mount) {
            return name;
        }

        @Override
        public String mount(String name, IMount mount, String location) {
            return location;
        }

        @Override
        public String mountWritable(String name, IWritableMount mount) {
            return name;
        }

        @Override
        public String mountWritable(String name, IWritableMount mount, String location) {
            return location;
        }

        @Override
        public void unmount(String location) {}

        @Override
        public int getID() {
            return id;
        }

        @Override
        public void queueEvent(String event, Object[] args) {
            events.add(event);
            eventArgs.add(args);
        }

        @Override
        public String getAttachmentName() {
            return "w5a-coverage";
        }
    }
}
