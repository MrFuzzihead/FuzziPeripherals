package com.mrfuzzihead.fuzziperipherals.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldBindings;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldHand;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldHands;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ComputerGlassesHost;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ComputerGlassesHosts;
import com.mrfuzzihead.fuzziperipherals.content.glasses.ComputerHostResolver;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesComputerApi;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesResolutionCache;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesServerEvents;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesSlot;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesSlots;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWearers;
import com.mrfuzzihead.fuzziperipherals.content.glasses.NeuralComputerGlassesHost;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralComputer;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralComputers;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralHostManager;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralHosts;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralSlot;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralSlots;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.filesystem.IMount;
import dan200.computercraft.api.filesystem.IWritableMount;
import dan200.computercraft.api.peripheral.IComputerAccess;

/** Dedicated-server checks for N4 glasses -> neural link, real HUD host reuse, copy denial and cleanup. */
final class NeuralGlassesChecks {

    private NeuralGlassesChecks() {}

    static void run(WorldServer world) {
        if (world == null || !Config.glassesEnabled
            || !Config.neuralEnabled
            || ContentRegistry.glasses == null
            || ContentRegistry.neuralInterface == null) {
            return;
        }
        FakePlayer owner = FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), "NeuralGlassesOwner"));
        FakePlayer copier = FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), "NeuralGlassesCopy"));
        ItemStack oldOwnerMain = owner.inventory.mainInventory[0];
        ItemStack oldOwnerArmor = owner.inventory.armorInventory[3];
        ItemStack oldCopierMain = copier.inventory.mainInventory[0];
        int oldOwnerSlot = owner.inventory.currentItem;
        boolean oldOwnerSneakin = owner.isSneaking();
        boolean oldCopierSneakin = copier.isSneaking();

        TestNeuralSlot neuralSlot = new TestNeuralSlot();
        TestGlassesSlot glassesSlot = new TestGlassesSlot();
        NeuralSlots.setActive(neuralSlot);
        GlassesSlots.setActive(glassesSlot);
        NeuralHostManager.resetForTest();
        GlassesServerEvents.reset();
        GlassesResolutionCache.clearAll();
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        HeldHands.resetForTest();

        ItemStack neural = new ItemStack(ContentRegistry.neuralInterface);
        ItemStack glasses = new ItemStack(ContentRegistry.glasses);
        neuralSlot.setWorn(owner, neural);
        List<EntityPlayerMP> online = Arrays.asList(owner, copier);
        NeuralHostManager.setPlayerSourceForTest(() -> online);
        GlassesWearers.setSource(() -> online);
        owner.setSneaking(true);
        copier.setSneaking(true);
        GlassesComputerApi api = null;
        try {
            NeuralHostManager.scan(online);
            NeuralComputer computer = NeuralHostManager.getActiveComputer(owner.getUniqueID());
            GameTestChecks.check("N4 worn neural activates a real NeuralComputer", computer != null);
            if (computer == null) {
                return;
            }
            int computerId = computer.getID();
            GameTestChecks.check("N4 neural computer is marked expected", NeuralComputers.isExpected(computerId));
            GameTestChecks
                .check("N4 glasses resolver selects neural family", ComputerHostResolver.isNeuralComputer(computerId));
            GameTestChecks.check(
                "N4 live computer is in the CC registry",
                ComputerCraft.serverComputerRegistry.get(computer.getInstanceID()) == computer);

            // Held glasses + held neural in main/offhand (simulated Backhand access, no Backhand class needed).
            neuralSlot.setWorn(owner, null);
            glassesSlot.clear();
            ItemStack heldGlasses = new ItemStack(ContentRegistry.glasses);
            HeldHands.setAccessForTest(new OffhandAccess(heldGlasses, neural));
            GameTestChecks.check(
                "N4 held glasses bind to held neural through simulated offhand",
                HeldBindings.tryPair(owner, world) && ComputerBinding.getComputerId(heldGlasses) == computerId
                    && TerminalId.get(heldGlasses) > 0L);
            HeldHands.resetForTest();
            neuralSlot.setWorn(owner, neural);

            // Worn neural + held glasses pairing through the real generic dispatcher.
            glassesSlot.clear();
            owner.inventory.currentItem = 0;
            owner.inventory.mainInventory[0] = glasses;
            GameTestChecks.check(
                "N4 held glasses bind to worn neural",
                HeldBindings.tryPair(owner, world) && ComputerBinding.getComputerId(glasses) == computerId
                    && TerminalId.get(glasses) > 0L);

            // Worn-to-worn pairing with empty hands and glasses worn.
            ItemStack wornGlasses = new ItemStack(ContentRegistry.glasses);
            glassesSlot.put(owner.getUniqueID(), wornGlasses);
            owner.inventory.mainInventory[0] = null;
            GameTestChecks.check(
                "N4 worn glasses and worn neural pair with empty hands",
                HeldBindings.tryPair(owner, world) && ComputerBinding.getComputerId(wornGlasses) == computerId
                    && TerminalId.get(wornGlasses) > 0L);

            // Real neural host + glasses API startup gives a linked HUD session.
            long terminalId = TerminalId.get(wornGlasses);
            StubComputerAccess access = new StubComputerAccess(computerId);
            api = new GlassesComputerApi(access);
            GameTestChecks
                .check("N4 glasses API chooses neural host", api.getHost() instanceof NeuralComputerGlassesHost);
            api.startup();
            GlassesServerEvents.drainTasksForTest();
            api.advance(0.05D);
            GlassesServerEvents.drainTasksForTest();
            GameTestChecks.check(
                "N4 glasses API session uses the bound terminal",
                api.getHost()
                    .isSessionActive()
                    && api.getHost()
                        .getTerminalId() == terminalId
                    && GlassesHostRegistry.get(terminalId) == api.getHost());
            GameTestChecks.check(
                "N4 glasses API lists the neural owner as wearer",
                api.getHost()
                    .getUsers()
                    .size() == 1
                    && api.getHost()
                        .getUsers()
                        .get(0) == owner);
            GameTestChecks.check(
                "N4 glasses API reports bound glasses from neural API",
                NeuralHostManager.getActiveHost(owner.getUniqueID())
                    .isBoundToGlasses()
                    && TerminalId.format(terminalId)
                        .equals(
                            NeuralHostManager.getActiveHost(owner.getUniqueID())
                                .getBoundGlassesTerminal()));
            GameTestChecks.check(
                "N4 HUD surface accepts text and state",
                invokeApi(api, "addText", 2.0D, 3.0D, "N4 HUD", 0xFFFFFF) != null
                    && invokeApi(api, "setHudBackground", 0x123456, 0.5D) != null
                    && invokeApi(api, "setHudVisible", true) != null);
            GameTestChecks.check(
                "N4 HUD surface and passive HUD state are host-visible",
                api.getHost()
                    .getGlobalSurface()
                    .snapshotTexts()
                    .size() == 1
                    && api.getHost()
                        .getHudBackground() == 0x123456
                    && api.getHost()
                        .isHudVisible());
            GameTestChecks
                .check("N4 linked glasses receive a typed HUD snapshot", snapshotCount(owner, terminalId) > 0);

            // Copied glasses worn by a stranger cannot become a user or steal the terminal.
            ItemStack copiedGlasses = wornGlasses.copy();
            glassesSlot.put(copier.getUniqueID(), copiedGlasses);
            api.getHost()
                .refresh();
            GameTestChecks.check(
                "N4 copied glasses are denied while owner remains linked",
                api.getHost()
                    .acceptsUser(owner)
                    && !api.getHost()
                        .acceptsUser(copier)
                    && api.getHost()
                        .getUsers()
                        .size() == 1);

            // Binding changes while running produce bounded events.
            access.clearEvents();
            ComputerBinding.clear(wornGlasses);
            api.advance(0.05D);
            GlassesServerEvents.drainTasksForTest();
            GameTestChecks.check(
                "N4 unlinking glasses emits neural_link_changed false",
                access.hasEvent("neural_link_changed")
                    && access.hasArgs("neural_link_changed", false, null, computerId));
            GameTestChecks.check(
                "N4 unlinking glasses clears the linked session",
                !api.getHost()
                    .isSessionActive() && GlassesHostRegistry.get(terminalId) == null);

            // Rebind for cleanup checks; then duplicate neural stack must deactivate everything.
            ComputerBinding.bind(wornGlasses, computerId);
            TerminalId.set(wornGlasses, terminalId);
            api.advance(0.05D);
            GlassesServerEvents.drainTasksForTest();
            GameTestChecks.check(
                "N4 relinking glasses restores the session",
                api.getHost()
                    .isSessionActive() && GlassesHostRegistry.get(terminalId) == api.getHost());
            ItemStack neuralCopy = neural.copy();
            owner.inventory.mainInventory[0] = neuralCopy;
            NeuralHostManager.scan(online);
            GameTestChecks.check(
                "N4 copied neural stack deactivates the host",
                !NeuralHostManager.hasActiveHost(owner.getUniqueID()) && NeuralHosts.size() == 0
                    && ComputerCraft.serverComputerRegistry.get(computer.getInstanceID()) == null);
            GameTestChecks.check(
                "N4 copied neural stack clears the glasses session",
                ((NeuralComputerGlassesHost) api.getHost()).hasLostNeuralHost() && !api.getHost()
                    .isSessionActive() && GlassesHostRegistry.get(terminalId) == null);
            owner.inventory.mainInventory[0] = null;

            // Re-activate and shut down the API for deterministic final cleanup.
            NeuralHostManager.scan(online);
            GlassesServerEvents.drainTasksForTest();
            api.shutdown();
            GlassesServerEvents.drainTasksForTest();
            GameTestChecks.check(
                "N4 API shutdown clears host and terminal registries",
                ComputerGlassesHosts.get(computerId) == null && GlassesHostRegistry.get(terminalId) == null);
            api = null;

            // A fixed / non-neural computer id keeps the standalone glasses host family.
            GlassesComputerApi standalone = new GlassesComputerApi(new StubComputerAccess(99123));
            GameTestChecks.check(
                "N4 non-neural id keeps fixed ComputerGlassesHost",
                standalone.getHost()
                    .getClass() == ComputerGlassesHost.class);
            standalone.shutdown();
            GlassesServerEvents.drainTasksForTest();
        } finally {
            if (api != null) {
                api.shutdown();
                GlassesServerEvents.drainTasksForTest();
            }
            NeuralSlots.resetForTest();
            GlassesSlots.setActive(null);
            GlassesWearers.reset();
            GlassesHostRegistry.clear();
            ComputerGlassesHosts.clear();
            GlassesResolutionCache.clearAll();
            GlassesServerEvents.reset();
            HeldHands.resetForTest();
            NeuralHostManager.resetForTest();
            owner.inventory.mainInventory[0] = oldOwnerMain;
            owner.inventory.armorInventory[3] = oldOwnerArmor;
            owner.inventory.currentItem = oldOwnerSlot;
            owner.setSneaking(oldOwnerSneakin);
            copier.inventory.mainInventory[0] = oldCopierMain;
            copier.setSneaking(oldCopierSneakin);
        }
    }

    private static int snapshotCount(FakePlayer owner, long terminalId) {
        try (GlassesNetworkProbe probe = new GlassesNetworkProbe()) {
            GlassesNetworkProbe.ensureSendable(owner);
            try {
                DisplayHost host = GlassesHostRegistry.get(terminalId);
                if (host != null) {
                    host.sendSnapshot(owner);
                }
                return probe.typedSnapshots(owner, terminalId)
                    .size();
            } finally {
                GlassesNetworkProbe.detach(owner);
            }
        }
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
            System.out.println(GameTestMod.PREFIX + " FAIL N4 API call " + method + " threw " + e);
            return null;
        }
    }

    private static final class TestNeuralSlot implements NeuralSlot {

        private final Map<UUID, ItemStack> stacks = new HashMap<>();

        void setWorn(EntityPlayer player, ItemStack stack) {
            if (player != null && stack != null) {
                stacks.put(player.getUniqueID(), stack);
            }
        }

        @Override
        public ItemStack get(EntityPlayer player) {
            return player == null ? null : stacks.get(player.getUniqueID());
        }

        @Override
        public void set(EntityPlayer player, ItemStack stack) {
            if (player != null) {
                if (stack == null) {
                    stacks.remove(player.getUniqueID());
                } else {
                    stacks.put(player.getUniqueID(), stack);
                }
            }
        }

        @Override
        public String getName() {
            return "brain";
        }

        @Override
        public boolean isAvailable() {
            return true;
        }
    }

    private static final class TestGlassesSlot implements GlassesSlot {

        private final Map<UUID, ItemStack> stacks = new HashMap<>();

        void put(UUID uuid, ItemStack stack) {
            if (stack == null) {
                stacks.remove(uuid);
            } else {
                stacks.put(uuid, stack);
            }
        }

        void clear(UUID uuid) {
            put(uuid, null);
        }

        void clear() {
            stacks.clear();
        }

        @Override
        public ItemStack get(EntityPlayer player) {
            return player == null ? null : stacks.get(player.getUniqueID());
        }

        @Override
        public void set(EntityPlayer player, ItemStack stack) {
            if (player != null) {
                put(player.getUniqueID(), stack);
            }
        }

        @Override
        public String getName() {
            return "neural-test-glasses";
        }
    }

    private static final class OffhandAccess implements HeldHands.Access {

        private final ItemStack main;
        private final ItemStack off;

        private OffhandAccess(ItemStack main, ItemStack off) {
            this.main = main;
            this.off = off;
        }

        @Override
        public HeldHand activeHand(EntityPlayer player) {
            return HeldHand.OFF_HAND;
        }

        @Override
        public ItemStack mainStack(EntityPlayer player) {
            return main;
        }

        @Override
        public ItemStack offStack(EntityPlayer player) {
            return off;
        }

        @Override
        public void registerOffhandPriority(Class<? extends net.minecraft.item.Item> itemClass) {}
    }

    private static final class StubComputerAccess implements IComputerAccess {

        private final int id;
        private final List<String> events = new ArrayList<>();
        private final List<Object[]> eventArgs = new ArrayList<>();

        private StubComputerAccess(int id) {
            this.id = id;
        }

        void clearEvents() {
            events.clear();
            eventArgs.clear();
        }

        boolean hasEvent(String name) {
            return events.contains(name);
        }

        boolean hasArgs(String name, Object... expected) {
            for (int i = 0; i < events.size(); i++) {
                if (name.equals(events.get(i)) && Arrays.deepEquals(eventArgs.get(i), expected)) {
                    return true;
                }
            }
            return false;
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
            return "n4-neural-glasses";
        }
    }
}
