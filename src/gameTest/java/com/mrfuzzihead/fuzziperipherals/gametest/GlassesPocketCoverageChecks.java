package com.mrfuzzihead.fuzziperipherals.gametest;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.PocketGlassesHost;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ComputerGlassesHost;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ComputerGlassesHosts;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesBindingService;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesCaptureEvents;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesComputerApi;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesComputerApiFactory;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesPocketHostAdapter;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesResolutionCache;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesServerEvents;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesSlots;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWearers;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ItemGlasses;
import com.mrfuzzihead.fuzziperipherals.content.glasses.PocketComputerGlassesHost;
import com.mrfuzzihead.fuzziperipherals.content.glasses.PocketComputers;
import com.mrfuzzihead.fuzziperipherals.content.glasses.TileGlassesDebugHost;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshot;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesWorldEntry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.WorldRoot;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesCaptureMessage;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.filesystem.IMount;
import dan200.computercraft.api.filesystem.IWritableMount;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.shared.computer.blocks.TileComputerBase;
import dan200.computercraft.shared.computer.core.ComputerFamily;
import dan200.computercraft.shared.computer.core.ServerComputer;
import dan200.computercraft.shared.pocket.items.PocketComputerItemFactory;

/**
 * W5b dedicated-server coverage for Pocket Computer binding, ownership lifecycle, duplicate authorization, the Pocket
 * API surface, tooltip NBT and the fixed-Computer regression. Runs synchronously on the server thread without a
 * client.
 */
final class GlassesPocketCoverageChecks {

    private static final long TERM_BIND_WORN = 0x5B000101L;
    private static final long TERM_BIND_CARRIED = 0x5B000102L;
    private static final long TERM_CARRIED_LOW = 0x5B000103L;
    private static final long TERM_CARRIED_HIGH = 0x5B000104L;
    private static final long TERM_LIFE = 0x5B000201L;
    private static final long TERM_DUP = 0x5B000301L;
    private static final long TERM_API = 0x5B000401L;
    private static final long TERM_TOOLTIP = 0x5B000501L;

    private static final String[] SHARED_API_METHODS = new String[] { "sync", "getGuid", "getUsers", "getSurface",
        "getGlobalSurface", "getPrivateSurface", "getSurfaceByName", "getResolution", "waitForResolution", "addText",
        "clear", "getCaptureControl", "addMessage", "getMessages", "clearMessages", "setHudBackground",
        "setHudVisible" };

    private GlassesPocketCoverageChecks() {}

    static void run(WorldServer world) {
        if (!Config.glassesEnabled || ContentRegistry.glasses == null || ComputerCraft.Items.pocketComputer == null) {
            return;
        }
        List<ComputerGlassesHost> trackedHosts = new ArrayList<>();
        try {
            GlassesServerEvents.drainTasksForTest();
            GlassesCaptureEvents.drainForTest();
            checkNoDebugHost("W5b coverage no debug host is registered before pocket coverage");

            bindingChecks(world, trackedHosts);
            lifecycleChecks(world, trackedHosts);
            worldReattachAndClearChecks(world, trackedHosts);
            duplicateAuthorizationChecks(world, trackedHosts);
            apiSurfaceChecks(world, trackedHosts);
            tooltipAndFixedRegressionChecks(world);
            noDebugDependencyChecks();
            checkNoDebugHost("W5b coverage no debug host is registered after pocket coverage");
        } catch (Throwable t) {
            GameTestChecks.check("W5b coverage completed without an exception", false);
            System.out.println(GameTestMod.PREFIX + " FAIL W5b coverage exception: " + t);
            t.printStackTrace();
        } finally {
            for (ComputerGlassesHost host : trackedHosts) {
                try {
                    host.deactivate();
                } catch (RuntimeException ignored) {
                    // Best-effort cleanup for a failed assertion path.
                }
            }
            GlassesServerEvents.drainTasksForTest();
            GlassesCaptureEvents.drainForTest();
            GlassesWearers.reset();
            GlassesSlots.setActive(null);
            GlassesResolutionCache.clearAll();
        }
    }

    private static void bindingChecks(WorldServer world, List<ComputerGlassesHost> trackedHosts) throws LuaException {
        int firstId = 61101;
        int secondId = 61102;
        FakePlayer holder = player(world, "W5bBindHolder");
        holder.inventory.mainInventory[0] = pocket(firstId, "W5bBindA");
        holder.inventory.mainInventory[1] = pocket(secondId, "W5bBindB");
        ItemStack worn = glasses(TERM_BIND_WORN);
        ItemStack carried = glasses(TERM_BIND_CARRIED);
        holder.inventory.armorInventory[3] = worn;
        holder.inventory.mainInventory[4] = carried;
        setOnline(holder);

        PocketComputerGlassesHost firstHost = new PocketComputerGlassesHost(firstId);
        PocketComputerGlassesHost secondHost = new PocketComputerGlassesHost(secondId);
        trackedHosts.add(firstHost);
        trackedHosts.add(secondHost);
        firstHost.activate();
        secondHost.activate();
        GlassesServerEvents.drainTasksForTest();

        GameTestChecks
            .check("W5b coverage pocket isBound is false before bind", !firstHost.isBound() && !secondHost.isBound());
        long boundTerminal = firstHost.bind();
        GameTestChecks.check(
            "W5b coverage pocket bind prefers worn glasses and preserves the terminal",
            boundTerminal == TERM_BIND_WORN && ComputerBinding.getComputerId(worn) == firstId
                && TerminalId.get(worn) == TERM_BIND_WORN
                && ComputerBinding.getComputerId(carried) == 0
                && TerminalId.get(carried) == TERM_BIND_CARRIED);
        GameTestChecks.check(
            "W5b coverage worn pocket bind isBound is true and serves the holder",
            firstHost.hasSeenPocketHolder() && firstHost.isBound()
                && firstHost.isSessionActive()
                && firstHost.getTerminalId() == TERM_BIND_WORN
                && GlassesHostRegistry.get(TERM_BIND_WORN) == firstHost
                && firstHost.acceptsUser(holder)
                && firstHost.getUsers()
                    .size() == 1);
        GameTestChecks
            .check("W5b coverage second pocket is not bound to the first pocket binding", !secondHost.isBound());

        long replacedTerminal = secondHost.bind();
        GameTestChecks.check(
            "W5b coverage explicit bind on another pocket replaces the binding and preserves the terminal",
            replacedTerminal == TERM_BIND_WORN && ComputerBinding.getComputerId(worn) == secondId
                && TerminalId.get(worn) == TERM_BIND_WORN
                && secondHost.isBound());
        firstHost.refresh();
        secondHost.refresh();
        GameTestChecks.check(
            "W5b coverage replaced binding ends the old host session and moves the registry",
            !firstHost.isSessionActive() && !firstHost.acceptsUser(holder)
                && secondHost.isSessionActive()
                && GlassesHostRegistry.get(TERM_BIND_WORN) == secondHost
                && secondHost.getUsers()
                    .size() == 1);

        boolean unbound = secondHost.unbind();
        GameTestChecks.check(
            "W5b coverage pocket unbind clears only the computer binding and preserves the terminal",
            unbound && !ComputerBinding.isBound(worn)
                && TerminalId.get(worn) == TERM_BIND_WORN
                && !secondHost.isBound()
                && !secondHost.isSessionActive()
                && GlassesHostRegistry.get(TERM_BIND_WORN) == null);
        GameTestChecks.check("W5b coverage repeated pocket unbind returns false", !secondHost.unbind());

        int carriedId = 61103;
        FakePlayer carriedHolder = player(world, "W5bCarriedHolder");
        carriedHolder.inventory.mainInventory[0] = pocket(carriedId, "W5bCarried");
        ItemStack low = glasses(TERM_CARRIED_LOW);
        ItemStack high = glasses(TERM_CARRIED_HIGH);
        carriedHolder.inventory.mainInventory[2] = low;
        carriedHolder.inventory.mainInventory[5] = high;
        setOnline(carriedHolder);
        PocketComputerGlassesHost carriedHost = new PocketComputerGlassesHost(carriedId);
        trackedHosts.add(carriedHost);
        carriedHost.activate();
        GlassesServerEvents.drainTasksForTest();

        GameTestChecks.check("W5b coverage carried fallback isBound is false before bind", !carriedHost.isBound());
        long carriedTerminal = carriedHost.bind();
        GameTestChecks.check(
            "W5b coverage pocket bind falls back to the lowest carried glasses slot",
            carriedTerminal == TERM_CARRIED_LOW && ComputerBinding.getComputerId(low) == carriedId
                && TerminalId.get(low) == TERM_CARRIED_LOW
                && ComputerBinding.getComputerId(high) == 0
                && TerminalId.get(high) == TERM_CARRIED_HIGH
                && carriedHost.isBound());
        GameTestChecks.check(
            "W5b coverage carried bind keeps the session active without claiming a wearer",
            carriedHost.isSessionActive() && carriedHost.getTerminalId() == TERM_CARRIED_LOW
                && carriedHost.getUsers()
                    .isEmpty()
                && GlassesHostRegistry.get(TERM_CARRIED_LOW) == null
                && !carriedHost.acceptsUser(carriedHolder));
        carriedHolder.inventory.mainInventory[2] = null;
        carriedHolder.inventory.armorInventory[3] = low;
        carriedHost.refresh();
        GameTestChecks.check(
            "W5b coverage worn glasses after a carried bind serve and register the terminal",
            carriedHost.isSessionActive() && GlassesHostRegistry.get(TERM_CARRIED_LOW) == carriedHost
                && carriedHost.getUsers()
                    .size() == 1
                && carriedHost.acceptsUser(carriedHolder));
    }

    private static void lifecycleChecks(WorldServer world, List<ComputerGlassesHost> trackedHosts) {
        int computerId = 61201;
        FakePlayer holder = player(world, "W5bLifeHolder");
        holder.inventory.mainInventory[0] = pocket(computerId, "W5bLifePocket");
        ItemStack worn = glasses(TERM_LIFE);
        holder.inventory.armorInventory[3] = worn;
        setOnline(holder);

        PocketComputerGlassesHost host = new PocketComputerGlassesHost(computerId);
        trackedHosts.add(host);
        host.activate();
        GlassesServerEvents.drainTasksForTest();
        StubComputerAccess access = new StubComputerAccess(computerId);
        host.addComputer(access);
        try {
            host.bind();
        } catch (LuaException e) {
            GameTestChecks.check("W5b coverage lifecycle bind succeeds", false);
            return;
        }
        addText(host, 1, 1, "held", 0xFFFFFF);
        host.addMessage("held-message", 0xFFFFFF, 1.0F);
        host.setHudBackground(0x112233, 0.5F);
        host.setHudVisible(true);
        GameTestChecks.check(
            "W5b coverage held pocket host serves its owner and surface",
            host.isSessionActive() && GlassesHostRegistry.get(TERM_LIFE) == host
                && host.getUsers()
                    .size() == 1
                && host.acceptsUser(holder)
                && host.getGlobalSurface()
                    .getAllIds()
                    .size() == 1);

        ItemStack pocketStack = holder.inventory.mainInventory[0];
        holder.inventory.mainInventory[0] = null;
        host.refresh();
        GameTestChecks.check(
            "W5b coverage dropping the pocket computer ends the session and clears host state",
            !host.isSessionActive() && host.getTerminalId() == 0L
                && GlassesHostRegistry.get(TERM_LIFE) == null
                && host.getUsers()
                    .isEmpty()
                && !host.acceptsUser(holder)
                && host.getGlobalSurface()
                    .getAllIds()
                    .isEmpty()
                && host.getMessages()
                    .isEmpty()
                && !host.isHudVisible()
                && host.getHudBackground() == 0
                && ComputerGlassesHosts.get(computerId) == host);

        holder.inventory.mainInventory[0] = pocketStack;
        host.refresh();
        GameTestChecks.check(
            "W5b coverage returning the pocket computer reattaches the same host and terminal",
            host.isSessionActive() && host.getTerminalId() == TERM_LIFE
                && GlassesHostRegistry.get(TERM_LIFE) == host
                && host.getUsers()
                    .size() == 1
                && host.acceptsUser(holder));
        GameTestChecks.check(
            "W5b coverage reattached pocket host starts with a fresh surface",
            host.getGlobalSurface()
                .getAllIds()
                .isEmpty()
                && host.getMessages()
                    .isEmpty()
                && !host.isHudVisible());

        addText(host, 1, 1, "stored", 0xFFFFFF);
        holder.inventory.mainInventory[0] = null;
        FakePlayer chestStorage = player(world, "W5bChestStorage");
        chestStorage.inventory.mainInventory[7] = pocketStack;
        host.refresh();
        GameTestChecks.check(
            "W5b coverage storing the pocket computer outside the online holder ends the session",
            !host.isSessionActive() && GlassesHostRegistry.get(TERM_LIFE) == null
                && host.getGlobalSurface()
                    .getAllIds()
                    .isEmpty()
                && host.getUsers()
                    .isEmpty());
        holder.inventory.mainInventory[0] = pocketStack;
        chestStorage.inventory.mainInventory[7] = null;
        host.refresh();
        GameTestChecks.check(
            "W5b coverage retrieving the stored pocket computer reattaches the session",
            host.isSessionActive() && GlassesHostRegistry.get(TERM_LIFE) == host && host.acceptsUser(holder));

        holder.inventory.mainInventory[0] = null;
        host.refresh();
        GameTestChecks.check(
            "W5b coverage destroying the pocket computer stack ends the session",
            !host.isSessionActive() && GlassesHostRegistry.get(TERM_LIFE) == null && !host.acceptsUser(holder));
        ItemStack replacementPocket = pocket(computerId, "W5bLifeRestored");
        holder.inventory.mainInventory[0] = replacementPocket;
        host.refresh();
        GameTestChecks.check(
            "W5b coverage a replacement pocket stack with the same computer id reattaches",
            host.isSessionActive() && host.getTerminalId() == TERM_LIFE
                && GlassesHostRegistry.get(TERM_LIFE) == host
                && host.acceptsUser(holder));

        ItemStack duplicateSameHolder = pocket(computerId, "W5bLifeCopySame");
        holder.inventory.mainInventory[3] = duplicateSameHolder;
        host.refresh();
        boolean bindRejected = false;
        try {
            host.bind();
        } catch (LuaException expected) {
            bindRejected = true;
        }
        boolean unbindRejected = false;
        try {
            host.unbind();
        } catch (LuaException expected) {
            unbindRejected = true;
        }
        GameTestChecks.check(
            "W5b coverage copied pocket stacks in one inventory are rejected as ambiguous",
            !host.isSessionActive() && GlassesHostRegistry.get(TERM_LIFE) == null
                && !host.isBound()
                && bindRejected
                && unbindRejected
                && !host.acceptsUser(holder));
        holder.inventory.mainInventory[3] = null;
        host.refresh();
        GameTestChecks.check(
            "W5b coverage removing the same-inventory copy reattaches the pocket host",
            host.isSessionActive() && GlassesHostRegistry.get(TERM_LIFE) == host
                && host.isBound()
                && host.acceptsUser(holder));

        FakePlayer copyHolder = player(world, "W5bLifeCopyOther");
        copyHolder.inventory.mainInventory[0] = pocket(computerId, "W5bLifeCopySplit");
        setOnline(holder, copyHolder);
        host.refresh();
        GameTestChecks.check(
            "W5b coverage copied pocket stacks split across players are rejected as ambiguous",
            !host.isSessionActive() && GlassesHostRegistry.get(TERM_LIFE) == null
                && !host.isBound()
                && host.getUsers()
                    .isEmpty());
        copyHolder.inventory.mainInventory[0] = null;
        setOnline(holder);
        host.refresh();
        GameTestChecks.check(
            "W5b coverage removing the split copy reattaches the pocket host",
            host.isSessionActive() && GlassesHostRegistry.get(TERM_LIFE) == host && host.acceptsUser(holder));

        setOnline();
        host.refresh();
        GameTestChecks.check(
            "W5b coverage owner logout ends the session and clears the terminal registry",
            !host.isSessionActive() && GlassesHostRegistry.get(TERM_LIFE) == null
                && host.getUsers()
                    .isEmpty()
                && !host.acceptsUser(holder));
        setOnline(holder);
        host.refresh();
        GameTestChecks.check(
            "W5b coverage owner login reattaches the pocket host",
            host.isSessionActive() && GlassesHostRegistry.get(TERM_LIFE) == host && host.acceptsUser(holder));

        FakePlayer receiver = player(world, "W5bLifeReceiver");
        receiver.inventory.mainInventory[0] = replacementPocket;
        holder.inventory.mainInventory[0] = null;
        setOnline(receiver);
        host.refresh();
        GameTestChecks.check(
            "W5b coverage transferring the pocket computer without its glasses ends the session",
            !host.isSessionActive() && GlassesHostRegistry.get(TERM_LIFE) == null
                && host.getUsers()
                    .isEmpty());
        holder.inventory.mainInventory[0] = replacementPocket;
        receiver.inventory.mainInventory[0] = null;
        setOnline(holder);
        host.refresh();
        GameTestChecks.check(
            "W5b coverage returning the transferred pocket computer reattaches the host",
            host.isSessionActive() && GlassesHostRegistry.get(TERM_LIFE) == host && host.acceptsUser(holder));

        host.deactivate();
        GameTestChecks.check(
            "W5b coverage turning the pocket computer off defers teardown to the server tick",
            ComputerGlassesHosts.get(computerId) == host && GlassesHostRegistry.get(TERM_LIFE) == host
                && host.hasComputers());
        GlassesServerEvents.drainTasksForTest();
        GameTestChecks.check(
            "W5b coverage pocket computer off clears host, terminal registry and computer handles",
            ComputerGlassesHosts.get(computerId) == null && GlassesHostRegistry.get(TERM_LIFE) == null
                && !host.isSessionActive()
                && host.getTerminalId() == 0L
                && !host.hasComputers()
                && host.getGlobalSurface()
                    .getAllIds()
                    .isEmpty());
    }

    private static void worldReattachAndClearChecks(WorldServer world, List<ComputerGlassesHost> trackedHosts)
        throws Exception {
        int computerId = 61501;
        long terminalId = 0x5B000601L;
        FakePlayer holder = player(world, "W5bWorldHolder");
        holder.inventory.mainInventory[0] = pocket(computerId, "W5bWorldPocket");
        ItemStack worn = glasses(terminalId);
        ComputerBinding.bind(worn, computerId);
        holder.inventory.armorInventory[3] = worn;
        setOnline(holder);
        GlassesNetworkProbe.ensureSendable(holder);

        PocketComputerGlassesHost host = new PocketComputerGlassesHost(computerId);
        trackedHosts.add(host);
        host.activate();
        GlassesServerEvents.drainTasksForTest();
        try {
            GlassesSurface global = host.getGlobalSurface();
            GlassesSurface privateSurface = host.getPrivateSurface(holder);
            int buttonId = global.addButtonWithId(10, 0.0D, 0.0D, 30.0D, 12.0D, "Pocket", null)
                .getId();
            WorldRoot root = global.addWorldRootWithId(11, 0.0D, 0.0D, 0.0D, 0x112233);
            int boxId = root.addBoxWithId(12, 0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D, null, null)
                .getId();
            int privateAnchorId = privateSurface.addWorldAnchorWithId(13, 1.0D, 2.0D, 3.0D, 0, null)
                .getId();
            int privateButtonId = privateSurface.addButtonWithId(14, 0.0D, 0.0D, 20.0D, 10.0D, "Priv", null)
                .getId();

            try (GlassesNetworkProbe probe = new GlassesNetworkProbe()) {
                holder.inventory.armorInventory[3] = null;
                holder.inventory.mainInventory[2] = worn;
                host.refresh();
                boolean absent = host.isSessionActive() && host.getTerminalId() == terminalId
                    && GlassesHostRegistry.get(terminalId) == null
                    && host.getUsers()
                        .isEmpty()
                    && host.getGlobalSurface() == global
                    && host.getPrivateSurface(holder) == privateSurface
                    && global.getById(buttonId) != null
                    && global.getWorldById(root.getId()) == root
                    && global.getWorldById(boxId) != null
                    && privateSurface.getById(privateButtonId) != null
                    && privateSurface.getWorldById(privateAnchorId) != null;
                GameTestChecks.check(
                    "W5b coverage temporary glasses absence preserves pocket W3b/W4b surface while unregistering terminal",
                    absent);

                holder.inventory.mainInventory[2] = null;
                holder.inventory.armorInventory[3] = worn;
                probe.clear();
                host.refresh();
                host.sync();
                boolean globalWorld = false;
                boolean privateWorld = false;
                boolean globalWidget = false;
                boolean privateWidget = false;
                for (GlassesTypedSnapshot snapshot : probe.typedSnapshots(holder, terminalId)) {
                    if (snapshot.surfaceType == GlassesSurfaceType.GLOBAL) {
                        globalWorld |= worldEntry(snapshot, root.getId()) != null
                            && worldEntry(snapshot, boxId) != null;
                        globalWidget |= objectEntry(snapshot, buttonId) != null;
                    } else if (snapshot.surfaceType == GlassesSurfaceType.PRIVATE) {
                        privateWorld |= worldEntry(snapshot, privateAnchorId) != null;
                        privateWidget |= objectEntry(snapshot, privateButtonId) != null;
                    }
                }
                boolean reattached = host.isSessionActive() && host.getTerminalId() == terminalId
                    && GlassesHostRegistry.get(terminalId) == host
                    && host.getUsers()
                        .size() == 1
                    && host.acceptsUser(holder)
                    && host.getGlobalSurface() == global
                    && host.getPrivateSurface(holder) == privateSurface
                    && global.getById(buttonId) != null
                    && global.getWorldById(boxId) != null
                    && privateSurface.getWorldById(privateAnchorId) != null
                    && globalWorld
                    && privateWorld
                    && globalWidget
                    && privateWidget;
                GameTestChecks.check(
                    "W5b coverage pocket reattach resends v4 snapshots containing W3b and W4b objects",
                    reattached);

                ItemStack pocketStack = holder.inventory.mainInventory[0];
                holder.inventory.mainInventory[0] = null;
                host.refresh();
                boolean dropped = !host.isSessionActive() && host.getTerminalId() == 0L
                    && GlassesHostRegistry.get(terminalId) == null
                    && host.getGlobalSurface()
                        .getWorldObjects()
                        .isEmpty()
                    && host.getGlobalSurface()
                        .getAllIds()
                        .isEmpty()
                    && host.getPrivateSurface(holder)
                        .getWorldObjects()
                        .isEmpty();
                holder.inventory.mainInventory[0] = pocketStack;
                host.refresh();
                boolean returned = host.isSessionActive() && host.getTerminalId() == terminalId
                    && GlassesHostRegistry.get(terminalId) == host
                    && host.getGlobalSurface()
                        .getAllIds()
                        .isEmpty();

                host.getGlobalSurface()
                    .addButtonWithId(20, 0.0D, 0.0D, 20.0D, 10.0D, "Drop", null);
                host.getGlobalSurface()
                    .addWorldRootWithId(21, 0.0D, 0.0D, 0.0D, null);
                ItemStack copy = pocket(computerId, "W5bWorldCopy");
                holder.inventory.mainInventory[3] = copy;
                host.refresh();
                boolean ambiguous = !host.isSessionActive() && host.getTerminalId() == 0L
                    && GlassesHostRegistry.get(terminalId) == null
                    && host.getGlobalSurface()
                        .getWorldObjects()
                        .isEmpty()
                    && host.getGlobalSurface()
                        .getAllIds()
                        .isEmpty();
                holder.inventory.mainInventory[3] = null;
                host.refresh();
                boolean copyCleared = host.isSessionActive() && GlassesHostRegistry.get(terminalId) == host
                    && host.getGlobalSurface()
                        .getAllIds()
                        .isEmpty();

                host.getGlobalSurface()
                    .addWorldRootWithId(22, 0.0D, 0.0D, 0.0D, null);
                FakePlayer receiver = player(world, "W5bWorldReceiver");
                receiver.inventory.mainInventory[0] = pocketStack;
                holder.inventory.mainInventory[0] = null;
                setOnline(receiver);
                host.refresh();
                boolean transferred = !host.isSessionActive() && host.getTerminalId() == 0L
                    && GlassesHostRegistry.get(terminalId) == null
                    && host.getGlobalSurface()
                        .getWorldObjects()
                        .isEmpty()
                    && host.getGlobalSurface()
                        .getAllIds()
                        .isEmpty();
                holder.inventory.mainInventory[0] = pocketStack;
                receiver.inventory.mainInventory[0] = null;
                setOnline(holder);
                host.refresh();
                boolean transferReturned = host.isSessionActive() && GlassesHostRegistry.get(terminalId) == host
                    && host.getGlobalSurface()
                        .getAllIds()
                        .isEmpty();

                host.getGlobalSurface()
                    .addButtonWithId(23, 0.0D, 0.0D, 20.0D, 10.0D, "Off", null);
                host.getGlobalSurface()
                    .addWorldRootWithId(24, 0.0D, 0.0D, 0.0D, null);
                host.deactivate();
                boolean deferredOff = ComputerGlassesHosts.get(computerId) == host
                    && GlassesHostRegistry.get(terminalId) == host;
                GlassesServerEvents.drainTasksForTest();
                boolean offCleared = deferredOff && ComputerGlassesHosts.get(computerId) == null
                    && GlassesHostRegistry.get(terminalId) == null
                    && !host.isSessionActive()
                    && host.getTerminalId() == 0L
                    && host.getGlobalSurface()
                        .getWorldObjects()
                        .isEmpty()
                    && host.getGlobalSurface()
                        .getAllIds()
                        .isEmpty()
                    && host.getPrivateSurface(holder)
                        .getWorldObjects()
                        .isEmpty();
                GameTestChecks.check(
                    "W5b coverage pocket drop copy transfer and off still clear W4b world and W3b widget state",
                    dropped && returned && ambiguous && copyCleared && transferred && transferReturned && offCleared);
            }
        } finally {
            host.deactivate();
            GlassesServerEvents.drainTasksForTest();
            GlassesWearers.reset();
            GlassesNetworkProbe.detach(holder);
            holder.inventory.armorInventory[3] = null;
            holder.inventory.mainInventory[0] = null;
            holder.inventory.mainInventory[2] = null;
            holder.inventory.mainInventory[3] = null;
        }
    }

    private static GlassesWorldEntry worldEntry(GlassesTypedSnapshot snapshot, int id) {
        for (GlassesWorldEntry entry : snapshot.worldObjects) {
            if (entry.id == id) {
                return entry;
            }
        }
        return null;
    }

    private static com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesObjectEntry objectEntry(
        GlassesTypedSnapshot snapshot, int id) {
        for (com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesObjectEntry entry : snapshot.objects) {
            if (entry.id == id) {
                return entry;
            }
        }
        return null;
    }

    private static void duplicateAuthorizationChecks(WorldServer world, List<ComputerGlassesHost> trackedHosts) {
        int ownerId = 61301;
        int copyId = 61302;
        FakePlayer owner = player(world, "W5bDupOwner");
        FakePlayer copier = player(world, "W5bDupCopier");
        owner.inventory.mainInventory[0] = pocket(ownerId, "W5bDupOwnerPocket");
        copier.inventory.mainInventory[0] = pocket(copyId, "W5bDupCopyPocket");
        ItemStack ownerGlasses = glasses(TERM_DUP);
        ComputerBinding.bind(ownerGlasses, ownerId);
        owner.inventory.armorInventory[3] = ownerGlasses;
        ItemStack copyGlasses = glasses(TERM_DUP);
        ComputerBinding.bind(copyGlasses, copyId);
        copier.inventory.armorInventory[3] = copyGlasses;
        setOnline(owner, copier);

        PocketComputerGlassesHost ownerHost = new PocketComputerGlassesHost(ownerId);
        PocketComputerGlassesHost copyHost = new PocketComputerGlassesHost(copyId);
        trackedHosts.add(ownerHost);
        trackedHosts.add(copyHost);
        ownerHost.activate();
        GlassesServerEvents.drainTasksForTest();
        StubComputerAccess ownerAccess = new StubComputerAccess(ownerId);
        ownerHost.addComputer(ownerAccess);
        copyHost.activate();
        GlassesServerEvents.drainTasksForTest();
        StubComputerAccess copyAccess = new StubComputerAccess(copyId);
        copyHost.addComputer(copyAccess);

        GameTestChecks.check(
            "W5b coverage copied glasses cannot steal the active pocket terminal owner",
            GlassesHostRegistry.get(TERM_DUP) == ownerHost && ownerHost.isSessionActive()
                && !copyHost.isSessionActive());
        GameTestChecks.check(
            "W5b coverage copied glasses holder is rejected by both pocket hosts",
            ownerHost.acceptsUser(owner) && !ownerHost.acceptsUser(copier)
                && !copyHost.acceptsUser(copier)
                && copyHost.getUsers()
                    .isEmpty());

        ownerAccess.clearEvents();
        copyAccess.clearEvents();
        boolean copiedTerminalAuthorized = GlassesCaptureEvents.isAuthorized(copier, TERM_DUP);
        enqueueCapture(copier, TERM_DUP, GlassesCaptureMessage.CAPTURE_START, 0, 0);
        GlassesCaptureEvents.drainForTest();
        GameTestChecks.check(
            "W5b coverage copied glasses capture is dropped despite terminal authorization",
            copiedTerminalAuthorized && !ownerAccess.hasEvent("glasses_capture")
                && !copyAccess.hasEvent("glasses_capture"));

        ownerAccess.clearEvents();
        enqueueCapture(owner, TERM_DUP, GlassesCaptureMessage.CAPTURE_START, 0, 0);
        enqueueCapture(owner, TERM_DUP, GlassesCaptureMessage.KEY_DOWN, 30, 97);
        GlassesCaptureEvents.drainForTest();
        GameTestChecks.check(
            "W5b coverage owning pocket wearer capture is delivered to the owning host",
            ownerAccess.hasEvent("glasses_capture") && ownerAccess.hasEvent("glasses_key_down"));

        setOnline(copier);
        ownerHost.refresh();
        copyHost.refresh();
        GameTestChecks.check(
            "W5b coverage copied pocket glasses take over only after the original owner is unavailable",
            GlassesHostRegistry.get(TERM_DUP) == copyHost && copyHost.isSessionActive()
                && copyHost.acceptsUser(copier)
                && !ownerHost.isSessionActive());

        ownerHost.deactivate();
        copyHost.deactivate();
        GlassesServerEvents.drainTasksForTest();
        GameTestChecks.check(
            "W5b coverage duplicate pocket hosts clean up computer host and terminal registries",
            ComputerGlassesHosts.get(ownerId) == null && ComputerGlassesHosts.get(copyId) == null
                && GlassesHostRegistry.get(TERM_DUP) == null);
    }

    private static void apiSurfaceChecks(WorldServer world, List<ComputerGlassesHost> trackedHosts) {
        int computerId = 61401;
        FakePlayer holder = player(world, "W5bApiHolder");
        holder.inventory.mainInventory[0] = pocket(computerId, "W5bApiPocket");
        ItemStack worn = glasses(TERM_API);
        holder.inventory.armorInventory[3] = worn;
        setOnline(holder);

        StubComputerAccess access = new StubComputerAccess(computerId);
        GlassesComputerApiFactory factory = new GlassesComputerApiFactory();
        GameTestChecks.check(
            "W5b coverage API factory still publishes only the glasses global",
            Arrays.equals(new String[] { "glasses" }, factory.getNames()));

        GlassesComputerApi api = new GlassesComputerApi(access);
        trackedHosts.add(api.getHost());
        GameTestChecks.check(
            "W5b coverage pocket API auto-detects the pocket host family",
            api.getHost() instanceof PocketComputerGlassesHost);
        api.startup();
        GlassesServerEvents.drainTasksForTest();
        GameTestChecks.check(
            "W5b coverage pocket API startup registers the computer host",
            ComputerGlassesHosts.get(computerId) == api.getHost());

        String[] methods = api.getMethodNames();
        boolean allShared = true;
        for (String expected : SHARED_API_METHODS) {
            if (!Arrays.asList(methods)
                .contains(expected)) {
                allShared = false;
            }
        }
        GameTestChecks.check("W5b coverage pocket API exposes the shared host methods", allShared);
        GameTestChecks.check(
            "W5b coverage pocket API exposes bind, unbind and isBound",
            Arrays.asList(methods)
                .contains("bind")
                && Arrays.asList(methods)
                    .contains("unbind")
                && Arrays.asList(methods)
                    .contains("isBound"));
        boolean noInternalLeak = true;
        for (String forbidden : new String[] { "getHost", "getComputerId", "isSessionActive", "hasComputers",
            "computerCount", "activateNow", "deactivateNow", "clearState", "resetPassiveHud", "setSource", "reset",
            "drainTasksForTest", "markRequestForTest", "hasSeenPocketHolder" }) {
            if (Arrays.asList(methods)
                .contains(forbidden)) {
                noInternalLeak = false;
            }
        }
        GameTestChecks.check("W5b coverage pocket API does not leak internal or test seams", noInternalLeak);

        GameTestChecks.check(
            "W5b coverage pocket API isBound is false before bind",
            Boolean.FALSE.equals(invokeApiFirst(api, "isBound")));
        Object bindResult = invokeApiFirst(api, "bind");
        GameTestChecks.check(
            "W5b coverage pocket API bind returns the preserved terminal GUID",
            TerminalId.format(TERM_API)
                .equals(bindResult) && ComputerBinding.getComputerId(worn) == computerId
                && TerminalId.get(worn) == TERM_API
                && Boolean.TRUE.equals(invokeApiFirst(api, "isBound"))
                && api.getHost()
                    .isSessionActive()
                && GlassesHostRegistry.get(TERM_API) == api.getHost());
        GameTestChecks.check(
            "W5b coverage pocket API getGuid and getUsers resolve the holder",
            TerminalId.format(TERM_API)
                .equals(invokeApiFirst(api, "getGuid")) && hasOneUserTable(invokeApi(api, "getUsers")));

        Object[] surfaceResult = invokeApi(api, "getSurface");
        Object[] globalResult = invokeApi(api, "getGlobalSurface");
        Object[] privateResult = invokeApi(api, "getPrivateSurface", "W5bApiHolder");
        Object[] captureControl = invokeApi(api, "getCaptureControl", "W5bApiHolder");
        GameTestChecks.check(
            "W5b coverage pocket API exposes global, alias, private and capture-control objects",
            surfaceResult != null && surfaceResult.length > 0
                && surfaceResult[0] != null
                && globalResult != null
                && globalResult.length > 0
                && globalResult[0] != null
                && privateResult != null
                && privateResult.length > 0
                && privateResult[0] != null
                && captureControl != null
                && captureControl.length > 0
                && captureControl[0] != null
                && api.getHost()
                    .getPrivateSurface(holder) != null);

        Object[] added = invokeApi(api, "addText", 3.0D, 4.0D, "w5b-api", 0xFFFFFF);
        GameTestChecks.check(
            "W5b coverage pocket API addText updates the global surface",
            added != null && added.length > 0
                && added[0] != null
                && api.getHost()
                    .getGlobalSurface()
                    .snapshotTexts()
                    .size() == 1);
        invokeApi(api, "clear");
        GameTestChecks.check(
            "W5b coverage pocket API clear empties the global surface",
            api.getHost()
                .getGlobalSurface()
                .getAllIds()
                .isEmpty());

        Object[] messageId = invokeApi(api, "addMessage", "w5b-passive", 0xABCDEF, 0.75D);
        Object[] messages = invokeApi(api, "getMessages");
        GameTestChecks.check(
            "W5b coverage pocket API addMessage and getMessages manage the passive queue",
            messageId != null && messageId.length > 0
                && messageId[0] instanceof Number
                && ((Number) messageId[0]).intValue() > 0
                && api.getHost()
                    .getMessages()
                    .size() == 1
                && hasOneUserTable(messages));
        invokeApi(api, "setHudBackground", 0x123456, 0.5D);
        invokeApi(api, "setHudVisible", true);
        GameTestChecks.check(
            "W5b coverage pocket API setHudBackground and setHudVisible update host HUD",
            api.getHost()
                .getHudBackground() == 0x123456
                && Math.abs(
                    api.getHost()
                        .getHudBackgroundAlpha() - 0.5F)
                    < 0.001F
                && api.getHost()
                    .isHudVisible());
        invokeApi(api, "clearMessages");
        GameTestChecks.check(
            "W5b coverage pocket API clearMessages empties the passive queue",
            api.getHost()
                .getMessages()
                .isEmpty());

        access.clearEvents();
        enqueueCapture(holder, TERM_API, GlassesCaptureMessage.CAPTURE_START, 0, 0);
        enqueueCapture(holder, TERM_API, GlassesCaptureMessage.KEY_DOWN, 30, 97);
        GlassesCaptureEvents.drainForTest();
        GameTestChecks.check(
            "W5b coverage pocket API dispatches capture and key events to the computer",
            access.hasEvent("glasses_capture") && access.hasEvent("glasses_key_down"));

        Object unbindResult = invokeApiFirst(api, "unbind");
        GameTestChecks.check(
            "W5b coverage pocket API unbind clears the binding and preserves the terminal",
            Boolean.TRUE.equals(unbindResult) && !ComputerBinding.isBound(worn)
                && TerminalId.get(worn) == TERM_API
                && Boolean.FALSE.equals(invokeApiFirst(api, "isBound"))
                && !api.getHost()
                    .isSessionActive()
                && GlassesHostRegistry.get(TERM_API) == null);
        GameTestChecks.check(
            "W5b coverage pocket API repeated unbind returns false",
            Boolean.FALSE.equals(invokeApiFirst(api, "unbind")));

        GlassesComputerApi fixedApi = new GlassesComputerApi(new StubComputerAccess(61499), false);
        String[] fixedMethods = fixedApi.getMethodNames();
        boolean fixedShared = true;
        for (String expected : SHARED_API_METHODS) {
            if (!Arrays.asList(fixedMethods)
                .contains(expected)) {
                fixedShared = false;
            }
        }
        GameTestChecks.check(
            "W5b coverage fixed computer API keeps shared methods without pocket ownership calls",
            fixedShared && !(fixedApi.getHost() instanceof PocketGlassesHost)
                && !Arrays.asList(fixedMethods)
                    .contains("bind")
                && !Arrays.asList(fixedMethods)
                    .contains("unbind")
                && !Arrays.asList(fixedMethods)
                    .contains("isBound"));
    }

    private static void tooltipAndFixedRegressionChecks(WorldServer world) {
        ItemGlasses item = (ItemGlasses) ContentRegistry.glasses;
        ItemStack stack = new ItemStack(item);
        TerminalId.set(stack, TERM_TOOLTIP);
        ComputerBinding.bind(stack, 42);
        NBTTagCompound root = stack.getTagCompound();
        GameTestChecks.check(
            "W5b coverage binding NBT stores the computer id and terminal GUID together",
            root != null && root.hasKey(ComputerBinding.BOUND_COMPUTER_TAG)
                && root.getInteger(ComputerBinding.BOUND_COMPUTER_TAG) == 42
                && root.hasKey(TerminalId.ROOT_TAG)
                && root.getCompoundTag(TerminalId.ROOT_TAG)
                    .getLong(TerminalId.GUID_TAG) == TERM_TOOLTIP);

        List<String> tooltip = new ArrayList<>();
        item.addInformation(stack, null, tooltip, false);
        GameTestChecks.check(
            "W5b coverage tooltip shows the bound computer plus the terminal GUID",
            tooltip.size() == 3 && "\u00a7bBound to Computer 42".equals(tooltip.get(1))
                && ("\u00a7bTerminal: " + TerminalId.format(TERM_TOOLTIP)).equals(tooltip.get(2)));

        ComputerBinding.clear(stack);
        root = stack.getTagCompound();
        List<String> unboundTooltip = new ArrayList<>();
        item.addInformation(stack, null, unboundTooltip, false);
        GameTestChecks.check(
            "W5b coverage unbinding preserves terminal NBT and the tooltip terminal line",
            root != null && !root.hasKey(ComputerBinding.BOUND_COMPUTER_TAG)
                && root.hasKey(TerminalId.ROOT_TAG)
                && root.getCompoundTag(TerminalId.ROOT_TAG)
                    .getLong(TerminalId.GUID_TAG) == TERM_TOOLTIP
                && unboundTooltip.size() == 3
                && "\u00a7bNot bound to a computer".equals(unboundTooltip.get(1))
                && ("\u00a7bTerminal: " + TerminalId.format(TERM_TOOLTIP)).equals(unboundTooltip.get(2)));

        int x = 72;
        int y = 120;
        int z = 30;
        ServerComputer server = null;
        try {
            for (int dx = -1; dx <= 1; dx++) {
                world.setBlock(x + dx, y - 1, z, Blocks.stone);
                world.setBlockToAir(x + dx, y, z);
            }
            Block computerBlock = ComputerCraft.Blocks.computer;
            world.setBlock(x, y, z, computerBlock, 0, 3);
            TileEntity tile = world.getTileEntity(x, y, z);
            if (!(tile instanceof TileComputerBase)) {
                throw new IllegalStateException("real fixed computer tile missing");
            }
            TileComputerBase computerTile = (TileComputerBase) tile;
            server = computerTile.createServerComputer();
            if (server == null) {
                throw new IllegalStateException("real fixed computer was not created");
            }
            int fixedComputerId = server.getID();
            computerTile.updateInput();
            ItemStack fixedStack = new ItemStack(item);
            TerminalId.set(fixedStack, TERM_TOOLTIP + 1L);
            EntityPlayer fixedPlayer = player(world, "W5bFixedUser");
            boolean bound = item.onItemUse(fixedStack, fixedPlayer, world, x, y, z, 1, 0.5F, 0.5F, 0.5F);
            GameTestChecks.check(
                "W5b coverage fixed computer right-click binding remains intact",
                bound && ComputerBinding.getComputerId(fixedStack) == fixedComputerId
                    && TerminalId.get(fixedStack) == TERM_TOOLTIP + 1L
                    && fixedComputerId > 0);

            setOnline();
            GlassesComputerApi autoFixed = new GlassesComputerApi(new StubComputerAccess(fixedComputerId));
            GameTestChecks.check(
                "W5b coverage fixed computer auto-detection remains a non-pocket host",
                !(autoFixed.getHost() instanceof PocketGlassesHost)
                    && !(autoFixed.getHost() instanceof PocketComputerGlassesHost)
                    && !Arrays.asList(autoFixed.getMethodNames())
                        .contains("bind"));
        } catch (Throwable t) {
            GameTestChecks.check("W5b coverage fixed computer regression completed", false);
            System.out.println(GameTestMod.PREFIX + " FAIL fixed computer regression: " + t);
        } finally {
            if (server != null) {
                server.shutdown();
            }
            world.setBlockToAir(x, y, z);
        }
    }

    private static void noDebugDependencyChecks() throws IOException {
        boolean clean = true;
        for (Class<?> type : new Class<?>[] { PocketComputerGlassesHost.class, GlassesPocketHostAdapter.class,
            PocketComputers.class, GlassesBindingService.class, PocketGlassesHost.class, GlassesComputerApi.class }) {
            String bytecode = classResourceText(type);
            if (bytecode.contains("GlassesDebugHost") || bytecode.contains("org/junit")
                || bytecode.contains("org/mockito")
                || bytecode.contains("gametest")) {
                clean = false;
                System.out.println(GameTestMod.PREFIX + " FAIL W5b class dependency check: " + type.getSimpleName());
            }
        }
        GameTestChecks
            .check("W5b coverage pocket host classes have no debug-host or test dependency in bytecode", clean);
    }

    private static String classResourceText(Class<?> type) throws IOException {
        String resource = type.getSimpleName() + ".class";
        InputStream stream = type.getResourceAsStream(resource);
        if (stream == null) {
            return "";
        }
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = stream.read(buffer)) >= 0) {
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), StandardCharsets.ISO_8859_1);
        } finally {
            stream.close();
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

    private static FakePlayer player(WorldServer world, String name) {
        return FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), name));
    }

    private static ItemStack pocket(int computerId, String label) {
        ItemStack stack = PocketComputerItemFactory.create(computerId, label, ComputerFamily.Normal, false);
        if (stack == null) {
            throw new IllegalStateException("real pocket computer item missing for " + computerId);
        }
        return stack;
    }

    private static ItemStack glasses(long terminalId) {
        ItemStack stack = new ItemStack(ContentRegistry.glasses);
        TerminalId.set(stack, terminalId);
        return stack;
    }

    private static void setOnline(EntityPlayerMP... players) {
        final List<EntityPlayerMP> online = Arrays.asList(players);
        GlassesWearers.setSource(new GlassesWearers.Source() {

            @Override
            public List<EntityPlayerMP> online() {
                return online;
            }
        });
    }

    private static int addText(ComputerGlassesHost host, double x, double y, String text, int color) {
        try {
            return host.getGlobalSurface()
                .addText(x, y, text, color)
                .getId();
        } catch (LuaException e) {
            throw new RuntimeException(e);
        }
    }

    private static boolean hasOneUserTable(Object[] result) {
        return result != null && result.length > 0 && result[0] instanceof Map && ((Map<?, ?>) result[0]).size() == 1;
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
            System.out.println(GameTestMod.PREFIX + " FAIL W5b API call " + method + " threw " + e);
            return null;
        }
    }

    private static Object invokeApiFirst(GlassesComputerApi api, String method, Object... args) {
        Object[] result = invokeApi(api, method, args);
        return result == null || result.length == 0 ? null : result[0];
    }

    private static void enqueueCapture(EntityPlayerMP player, long terminalId, int type, int key, int character) {
        GlassesCaptureEvents.enqueue(player, new GlassesCaptureMessage(terminalId, type, key, character, 0, 0, 0, 0));
    }

    private static final class StubComputerAccess implements IComputerAccess {

        private final int id;
        private final List<String> events = new ArrayList<>();

        private StubComputerAccess(int id) {
            this.id = id;
        }

        private void clearEvents() {
            events.clear();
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
        }

        @Override
        public String getAttachmentName() {
            return "w5b-coverage";
        }
    }
}
