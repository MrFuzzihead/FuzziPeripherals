package com.mrfuzzihead.fuzziperipherals.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.neural.BaublesNeuralCompat;
import com.mrfuzzihead.fuzziperipherals.content.neural.ContainerMobNeuralComputer;
import com.mrfuzzihead.fuzziperipherals.content.neural.ContainerNeuralLinks;
import com.mrfuzzihead.fuzziperipherals.content.neural.ItemNeuralModule;
import com.mrfuzzihead.fuzziperipherals.content.neural.MobNeuralHost;
import com.mrfuzzihead.fuzziperipherals.content.neural.MobNeuralHostEvents;
import com.mrfuzzihead.fuzziperipherals.content.neural.MobNeuralSlot;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralComputer;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralHostManager;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralLinkModuleAdapter;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralLinkModuleDefinition;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralLinkService;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralLinkSnapshot;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralLinkStorage;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralMobTerminalService;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralModuleItems;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralModuleRegistry;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralModuleStorage;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralNbt;
import com.mrfuzzihead.fuzziperipherals.content.neural.PlayerNeuralHost;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.core.gui.FuzziGuiHandler;

/**
 * Server-thread checks for the owner-only remote Neural Link feature. Uses real FakePlayers, tracked EntityPigs,
 * real claimed neural interfaces with physical link modules, real host scanning and reciprocal storage, remote
 * terminal authorization, unpairing, opt-out invalidation and complete state restoration in finally.
 */
final class NeuralLinkChecks {

    private static final String MODULE_ID = NeuralLinkModuleDefinition.ID;
    private static final double NEAR_X = 400.5D;
    private static final double NEAR_Y = 120.0D;
    private static final double NEAR_Z = 400.5D;
    private static final double FAR_DISTANCE = 200.0D;

    private NeuralLinkChecks() {}

    static void run(WorldServer world) {
        if (world == null || !Config.neuralEnabled
            || ContentRegistry.neuralInterface == null
            || ContentRegistry.neuralLink == null) {
            return;
        }

        boolean defaultLinkEnabled = Config.neuralLinkEnabled;
        int defaultLinkMaxEndpoints = Config.neuralLinkMaxEndpoints;
        float defaultLinkPairRange = Config.neuralLinkPairRange;

        boolean oldCore = Config.coreEnabled;
        boolean oldAdapters = Config.adaptersEnabled;
        boolean oldNeural = Config.neuralEnabled;
        boolean oldDocs = Config.docsEnabled;
        boolean oldAudit = Config.neuralAuditLog;
        boolean oldLinkEnabled = Config.neuralLinkEnabled;
        int oldLinkMaxEndpoints = Config.neuralLinkMaxEndpoints;
        float oldLinkPairRange = Config.neuralLinkPairRange;
        int oldMaxModules = Config.neuralMaxModules;
        int oldMaxDataBytes = Config.neuralMaxModuleDataBytes;
        String[] oldAllowlist = Config.neuralModuleAllowlist;
        String[] oldDenylist = Config.neuralModuleDenylist;

        EntityPlayerMP owner = FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), "RLLinkOwner"));
        EntityPlayerMP foreign = FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), "RLLinkForeign"));
        UUID ownerId = owner.getUniqueID();
        UUID foreignId = foreign.getUniqueID();
        ItemStack[] previousOwnerMain = owner.inventory.mainInventory.clone();
        ItemStack[] previousForeignMain = foreign.inventory.mainInventory.clone();
        int previousOwnerCurrent = owner.inventory.currentItem;
        int previousForeignCurrent = foreign.inventory.currentItem;
        ItemStack previousOwnerWorn = BaublesNeuralCompat.getNeural(owner);
        ItemStack previousForeignWorn = BaublesNeuralCompat.getNeural(foreign);
        double previousOwnerX = owner.posX;
        double previousOwnerY = owner.posY;
        double previousOwnerZ = owner.posZ;
        double previousForeignX = foreign.posX;
        double previousForeignY = foreign.posY;
        double previousForeignZ = foreign.posZ;

        List<Entity> tracked = new ArrayList<>();
        boolean linkDefinitionAdded = false;
        boolean linkAdapterAdded = false;

        try {
            Config.coreEnabled = true;
            Config.adaptersEnabled = true;
            Config.neuralEnabled = true;
            Config.docsEnabled = false;
            Config.neuralAuditLog = false;
            Config.neuralLinkEnabled = true;
            Config.neuralLinkMaxEndpoints = 8;
            Config.neuralLinkPairRange = 8.0F;
            Config.neuralMaxModules = 5;
            Config.neuralMaxModuleDataBytes = 4096;
            Config.neuralModuleAllowlist = new String[0];
            Config.neuralModuleDenylist = new String[0];

            boolean linkDefinitionBefore = NeuralModuleRegistry.contains(NeuralLinkModuleDefinition.ID);
            boolean linkAdapterBefore = AdapterRegistry.isRegistered(NeuralLinkModuleAdapter.SOURCE_ID);
            NeuralLinkModuleDefinition.register();
            linkDefinitionAdded = !linkDefinitionBefore && NeuralModuleRegistry.contains(NeuralLinkModuleDefinition.ID);
            linkAdapterAdded = !linkAdapterBefore && AdapterRegistry.isRegistered(NeuralLinkModuleAdapter.SOURCE_ID);

            GameTestChecks.check(
                "RL neural link config defaults are enabled with eight endpoints and eight block range",
                defaultLinkEnabled && defaultLinkMaxEndpoints == 8 && Math.abs(defaultLinkPairRange - 8.0F) < 0.0001F);
            GameTestChecks.check(
                "RL neural link item is a physical neural module with the expected module id",
                ContentRegistry.neuralLink instanceof ItemNeuralModule
                    && MODULE_ID.equals(NeuralModuleItems.moduleId(new ItemStack(ContentRegistry.neuralLink)))
                    && NeuralModuleItems.matchesModule(new ItemStack(ContentRegistry.neuralLink), MODULE_ID));
            GameTestChecks.check(
                "RL neural link module definition and adapter are registered",
                NeuralModuleRegistry.contains(NeuralLinkModuleDefinition.ID)
                    && AdapterRegistry.isRegistered(NeuralLinkModuleAdapter.SOURCE_ID));
            ItemStack claimedInstall = linkInterface(ownerId, "RLLinkOwner");
            GameTestChecks.check(
                "RL physical neural link module installs into a claimed neural interface NBT",
                NeuralModuleStorage.hasModule(claimedInstall, MODULE_ID)
                    && NeuralLinkStorage.hasPhysicalModule(claimedInstall));

            owner.setPosition(NEAR_X, NEAR_Y, NEAR_Z);
            foreign.setPosition(NEAR_X, NEAR_Y, NEAR_Z);
            clearInventory(owner);
            clearInventory(foreign);
            owner.inventory.currentItem = 0;
            foreign.inventory.currentItem = 0;

            ItemStack controllerStack = linkInterface(ownerId, "RLLinkOwner");
            BaublesNeuralCompat.setNeural(owner, controllerStack);
            ItemStack foreignStack = new ItemStack(ContentRegistry.neuralInterface);
            NeuralNbt.setOwner(foreignStack, foreignId);
            NeuralNbt.setOwnerName(foreignStack, "RLLinkForeign");
            BaublesNeuralCompat.setNeural(foreign, foreignStack);

            EntityPig pigOne = spawnTracked(world, tracked, NEAR_X + 2.0D, NEAR_Y, NEAR_Z);
            EntityPig pigTwo = spawnTracked(world, tracked, NEAR_X + 4.0D, NEAR_Y, NEAR_Z);
            MobNeuralSlot.save(pigOne, linkInterface(ownerId, "RLLinkOwner"));
            MobNeuralSlot.save(pigTwo, linkInterface(ownerId, "RLLinkOwner"));

            NeuralHostManager.resetForTest();
            NeuralMobTerminalService.reset();
            NeuralLinkService.resetForTest();
            List<EntityPlayer> players = Arrays.<EntityPlayer>asList(owner, foreign);
            List<Entity> mobs = Arrays.<Entity>asList(pigOne, pigTwo);
            NeuralHostManager.setPlayerSourceForTest(() -> players);
            NeuralHostManager.setMobSourceForTest(() -> mobs);
            NeuralHostManager.scanMobs(mobs, players);

            PlayerNeuralHost controllerHost = NeuralHostManager.getActiveHost(ownerId);
            PlayerNeuralHost foreignHost = NeuralHostManager.getActiveHost(foreignId);
            MobNeuralHost pigOneHost = NeuralHostManager.getActiveMobHost(pigOne);
            MobNeuralHost pigTwoHost = NeuralHostManager.getActiveMobHost(pigTwo);
            GameTestChecks.check(
                "RL owner and tracked pig hosts activate with physical link modules",
                controllerHost != null && controllerHost.isActive()
                    && controllerHost.hasModule(MODULE_ID)
                    && pigOneHost != null
                    && pigOneHost.isActive()
                    && pigOneHost.hasModule(MODULE_ID)
                    && pigTwoHost != null
                    && pigTwoHost.isActive()
                    && pigTwoHost.hasModule(MODULE_ID));
            GameTestChecks.check("RL owner with worn link module can use links", NeuralLinkService.canUseLinks(owner));
            GameTestChecks.check(
                "RL foreign worn interface without link module has no link access",
                foreignHost != null && foreignHost.isActive()
                    && !foreignHost.hasModule(MODULE_ID)
                    && !NeuralLinkService.canUseLinks(foreign));

            if (controllerHost == null || pigOneHost == null || pigTwoHost == null) {
                return;
            }

            int pigOneId = pigOne.getEntityId();
            int pigTwoId = pigTwo.getEntityId();
            boolean pairedOne = NeuralLinkService.pair(owner, pigOneId);
            ItemStack worn = BaublesNeuralCompat.getNeural(owner);
            List<NeuralLinkStorage.LinkRecord> oneLinkList = NeuralLinkStorage.readLinks(worn);
            NeuralLinkStorage.LinkRecord linkOne = oneLinkList.size() == 1 ? oneLinkList.get(0) : null;
            GameTestChecks.check(
                "RL owner pairs nearby tracked pig and stores controller link record",
                pairedOne && linkOne != null
                    && pigOne.getUniqueID()
                        .equals(linkOne.getEndpointUuid())
                    && pigOneHost.getHostUuid()
                        .equals(linkOne.getEndpointHostId())
                    && linkOne.getEndpointComputerId() == pigOneHost.getComputerId()
                    && linkOne.getName() != null
                    && !linkOne.getName()
                        .trim()
                        .isEmpty());
            NeuralLinkStorage.EndpointRecord pigOneEndpoint = NeuralLinkStorage.readEndpoint(MobNeuralSlot.get(pigOne));
            GameTestChecks.check(
                "RL mob slot stores reciprocal endpoint record with controller identity",
                linkOne != null && pigOneEndpoint != null
                    && linkOne.getLinkId()
                        .equals(pigOneEndpoint.getLinkId())
                    && pigOneHost.getHostUuid()
                        .equals(pigOneEndpoint.getEndpointHostId())
                    && ownerId.equals(pigOneEndpoint.getControllerOwner())
                    && controllerHost.getHostUuid()
                        .equals(pigOneEndpoint.getControllerHostId())
                    && controllerHost.getComputerId() == pigOneEndpoint.getControllerComputerId());

            NeuralLinkSnapshot snapshotOne = NeuralLinkService.buildSnapshot(owner);
            NeuralLinkSnapshot.LinkedHost linkedOne = snapshotOne.getLinkedHosts()
                .size() == 1 ? snapshotOne.getLinkedHosts()
                    .get(0) : null;
            GameTestChecks.check(
                "RL snapshot reports paired host READY with link name",
                linkOne != null && linkedOne != null
                    && linkOne.getLinkId()
                        .equals(linkedOne.getLinkId())
                    && pigOne.getUniqueID()
                        .equals(linkedOne.getEndpointUuid())
                    && linkedOne.getEntityId() == pigOneId
                    && linkedOne.getStatus() == NeuralLinkSnapshot.STATUS_READY
                    && linkOne.getName()
                        .equals(linkedOne.getName()));
            GameTestChecks.check(
                "RL nearby candidates exclude fully paired host and list unpaired host",
                !containsNearby(snapshotOne, pigOneId) && containsNearby(snapshotOne, pigTwoId));

            boolean pairedTwo = NeuralLinkService.pair(owner, pigTwoId);
            List<NeuralLinkStorage.LinkRecord> twoLinkList = NeuralLinkStorage
                .readLinks(BaublesNeuralCompat.getNeural(owner));
            NeuralLinkStorage.LinkRecord linkTwo = findLink(twoLinkList, pigTwo.getUniqueID());
            NeuralLinkStorage.EndpointRecord pigTwoEndpoint = NeuralLinkStorage.readEndpoint(MobNeuralSlot.get(pigTwo));
            NeuralLinkSnapshot snapshotTwo = NeuralLinkService.buildSnapshot(owner);
            NeuralLinkSnapshot.LinkedHost linkedOneAfterTwo = findLinked(snapshotTwo, pigOneId);
            NeuralLinkSnapshot.LinkedHost linkedTwo = findLinked(snapshotTwo, pigTwoId);
            GameTestChecks.check(
                "RL owner pairs second pig and snapshot lists both links up to config max",
                pairedTwo && twoLinkList.size() == 2
                    && twoLinkList.size() <= NeuralLinkStorage.maxEndpoints()
                    && linkTwo != null
                    && pigTwoEndpoint != null
                    && linkTwo.getLinkId()
                        .equals(pigTwoEndpoint.getLinkId())
                    && pigTwoHost.getHostUuid()
                        .equals(pigTwoEndpoint.getEndpointHostId())
                    && ownerId.equals(pigTwoEndpoint.getControllerOwner())
                    && linkedOneAfterTwo != null
                    && linkedOneAfterTwo.getStatus() == NeuralLinkSnapshot.STATUS_READY
                    && linkedTwo != null
                    && linkedTwo.getStatus() == NeuralLinkSnapshot.STATUS_READY
                    && !linkedTwo.getName()
                        .trim()
                        .isEmpty()
                    && !containsNearby(snapshotTwo, pigOneId)
                    && !containsNearby(snapshotTwo, pigTwoId));

            NeuralComputer pigOneComputer = NeuralHostManager.getActiveMobComputer(pigOne);
            boolean foreignPaired = NeuralLinkService.pair(foreign, pigOneId);
            List<NeuralLinkStorage.LinkRecord> afterForeignPair = NeuralLinkStorage
                .readLinks(BaublesNeuralCompat.getNeural(owner));
            NeuralLinkStorage.EndpointRecord pigOneEndpointAfterForeign = NeuralLinkStorage
                .readEndpoint(MobNeuralSlot.get(pigOne));
            GameTestChecks.check(
                "RL foreign cannot pair owner's pig or mutate controller links",
                !foreignPaired && afterForeignPair.size() == 2
                    && linkOne != null
                    && pigOneEndpointAfterForeign != null
                    && linkOne.getLinkId()
                        .equals(pigOneEndpointAfterForeign.getLinkId()));
            boolean foreignOpened = linkOne != null
                && NeuralMobTerminalService.openRemoteTerminal(foreign, linkOne.getLinkId());
            GameTestChecks.check(
                "RL foreign cannot open owner's link or send mob computer packets",
                !foreignOpened && pigOneComputer != null
                    && !NeuralMobTerminalService.isViewing(foreign, pigOneComputer)
                    && !NeuralMobTerminalService.isAuthorizedPacketSender(foreign, pigOneComputer)
                    && !NeuralHostManager.isAuthorizedPacketSender(pigOneComputer, foreign));

            FuzziGuiHandler handler = new FuzziGuiHandler();
            Object ownerLinksGui = handler.getServerGuiElement(NeuralLinkService.GUI_ID, owner, world, 0, 0, 0);
            Object foreignLinksGui = handler.getServerGuiElement(NeuralLinkService.GUI_ID, foreign, world, 0, 0, 0);
            GameTestChecks.check(
                "RL GUI 54 returns links container for owner and null for non-owner",
                ownerLinksGui instanceof ContainerNeuralLinks
                    && ((ContainerNeuralLinks) ownerLinksGui).canInteractWith(owner)
                    && foreignLinksGui == null);

            owner.setPosition(NEAR_X + FAR_DISTANCE, NEAR_Y, NEAR_Z);
            owner.inventory.currentItem = 0;
            owner.inventory.mainInventory[0] = null;
            boolean pigOneLoaded = world.loadedEntityList.contains(pigOne);
            boolean openedRemoteOne = linkOne != null
                && NeuralMobTerminalService.openRemoteTerminal(owner, linkOne.getLinkId());
            GameTestChecks.check(
                "RL remote terminal opens far away without connector or range check",
                pigOneLoaded && owner.getCurrentEquippedItem() == null
                    && !NeuralMobTerminalService.isConnectorHeld(owner)
                    && openedRemoteOne);

            NeuralComputer pigOneComp = NeuralHostManager.getActiveMobComputer(pigOne);
            Object gui53One = pigOneComp == null ? null
                : handler.getServerGuiElement(
                    NeuralMobTerminalService.GUI_ID,
                    owner,
                    world,
                    pigOneComp.getInstanceID(),
                    pigOneComp.getID(),
                    pigOneId);
            ContainerMobNeuralComputer containerOne = gui53One instanceof ContainerMobNeuralComputer
                ? (ContainerMobNeuralComputer) gui53One
                : null;
            GameTestChecks.check(
                "RL GUI 53 returns authorized mob terminal container and packets while far away",
                pigOneComp != null && containerOne != null
                    && containerOne.canInteractWith(owner)
                    && NeuralMobTerminalService.isViewing(owner, pigOneComp)
                    && NeuralMobTerminalService.isAuthorizedPacketSender(owner, pigOneComp)
                    && NeuralHostManager.isAuthorizedPacketSender(pigOneComp, owner)
                    && NeuralHostManager.activeOwnerFor(pigOneComp) == owner);
            Object farLinksGui = handler.getServerGuiElement(NeuralLinkService.GUI_ID, owner, world, 0, 0, 0);
            GameTestChecks.check(
                "RL GUI 54 links container opens for owner while far away",
                farLinksGui instanceof ContainerNeuralLinks
                    && ((ContainerNeuralLinks) farLinksGui).canInteractWith(owner));

            owner.setPosition(NEAR_X, NEAR_Y, NEAR_Z);
            UUID linkOneId = linkOne == null ? null : linkOne.getLinkId();
            boolean unpairedOne = linkOneId != null && NeuralLinkService.unpair(owner, linkOneId);
            List<NeuralLinkStorage.LinkRecord> afterUnpairOne = NeuralLinkStorage
                .readLinks(BaublesNeuralCompat.getNeural(owner));
            NeuralLinkStorage.LinkRecord remainingLink = afterUnpairOne.size() == 1 ? afterUnpairOne.get(0) : null;
            ItemStack pigOneSlotAfterUnpair = MobNeuralSlot.get(pigOne);
            GameTestChecks.check(
                "RL unpair removes controller link and clears loaded reciprocal endpoint",
                unpairedOne && remainingLink != null
                    && pigTwo.getUniqueID()
                        .equals(remainingLink.getEndpointUuid())
                    && NeuralLinkStorage.readEndpoint(pigOneSlotAfterUnpair) == null
                    && NeuralLinkStorage.hasPhysicalModule(pigOneSlotAfterUnpair));
            NeuralLinkSnapshot snapshotAfterUnpair = NeuralLinkService.buildSnapshot(owner);
            NeuralLinkSnapshot.LinkedHost remainingLinked = snapshotAfterUnpair.getLinkedHosts()
                .size() == 1 ? snapshotAfterUnpair.getLinkedHosts()
                    .get(0) : null;
            GameTestChecks.check(
                "RL snapshot after unpair lists remaining link and unpair target candidate",
                remainingLink != null && remainingLinked != null
                    && remainingLink.getLinkId()
                        .equals(remainingLinked.getLinkId())
                    && pigTwo.getUniqueID()
                        .equals(remainingLinked.getEndpointUuid())
                    && containsNearby(snapshotAfterUnpair, pigOneId)
                    && !containsNearby(snapshotAfterUnpair, pigTwoId));
            GameTestChecks.check(
                "RL unpair closes remote session and container for target",
                pigOneComp != null && !NeuralMobTerminalService.isViewing(owner, pigOneComp)
                    && containerOne != null
                    && !containerOne.canInteractWith(owner));
            if (containerOne != null) {
                containerOne.onContainerClosed(owner);
            }
            GameTestChecks.check(
                "RL closed remote container remains non-viewable",
                pigOneComp != null && !NeuralMobTerminalService.isViewing(owner, pigOneComp)
                    && (containerOne == null || !containerOne.canInteractWith(owner)));

            NeuralLinkStorage.LinkRecord linkTwoCurrent = findLink(afterUnpairOne, pigTwo.getUniqueID());
            NeuralComputer pigTwoComp = NeuralHostManager.getActiveMobComputer(pigTwo);
            boolean openedRemoteTwo = linkTwoCurrent != null
                && NeuralMobTerminalService.openRemoteTerminal(owner, linkTwoCurrent.getLinkId());
            Object gui53Two = pigTwoComp == null ? null
                : handler.getServerGuiElement(
                    NeuralMobTerminalService.GUI_ID,
                    owner,
                    world,
                    pigTwoComp.getInstanceID(),
                    pigTwoComp.getID(),
                    pigTwoId);
            ContainerMobNeuralComputer containerTwo = gui53Two instanceof ContainerMobNeuralComputer
                ? (ContainerMobNeuralComputer) gui53Two
                : null;
            GameTestChecks.check(
                "RL second link opens remote terminal session",
                openedRemoteTwo && pigTwoComp != null
                    && containerTwo != null
                    && containerTwo.canInteractWith(owner)
                    && NeuralMobTerminalService.isViewing(owner, pigTwoComp));
            if (containerTwo != null) {
                containerTwo.onContainerClosed(owner);
            }
            GameTestChecks.check(
                "RL closing remote container closes its session",
                pigTwoComp != null && !NeuralMobTerminalService.isViewing(owner, pigTwoComp)
                    && (containerTwo == null || !containerTwo.canInteractWith(owner))
                    && !NeuralMobTerminalService.isAuthorizedPacketSender(owner, pigTwoComp));

            boolean reopenedTwo = linkTwoCurrent != null
                && NeuralMobTerminalService.openRemoteTerminal(owner, linkTwoCurrent.getLinkId());
            Object gui53TwoB = pigTwoComp == null ? null
                : handler.getServerGuiElement(
                    NeuralMobTerminalService.GUI_ID,
                    owner,
                    world,
                    pigTwoComp.getInstanceID(),
                    pigTwoComp.getID(),
                    pigTwoId);
            ContainerMobNeuralComputer containerTwoB = gui53TwoB instanceof ContainerMobNeuralComputer
                ? (ContainerMobNeuralComputer) gui53TwoB
                : null;
            boolean unpairedTwo = linkTwoCurrent != null && NeuralLinkService.unpair(owner, linkTwoCurrent.getLinkId());
            List<NeuralLinkStorage.LinkRecord> allUnpairedLinks = NeuralLinkStorage
                .readLinks(BaublesNeuralCompat.getNeural(owner));
            NeuralLinkSnapshot snapshotAllUnpaired = NeuralLinkService.buildSnapshot(owner);
            GameTestChecks.check(
                "RL unpair final link cleans controller and both reciprocal endpoints",
                reopenedTwo && containerTwoB != null
                    && unpairedTwo
                    && allUnpairedLinks.isEmpty()
                    && NeuralLinkStorage.readEndpoint(MobNeuralSlot.get(pigOne)) == null
                    && NeuralLinkStorage.readEndpoint(MobNeuralSlot.get(pigTwo)) == null
                    && snapshotAllUnpaired.getLinkedHosts()
                        .isEmpty()
                    && containsNearby(snapshotAllUnpaired, pigOneId)
                    && containsNearby(snapshotAllUnpaired, pigTwoId));
            GameTestChecks.check(
                "RL final unpair closes the live remote session",
                pigTwoComp != null && !NeuralMobTerminalService.isViewing(owner, pigTwoComp)
                    && containerTwoB != null
                    && !containerTwoB.canInteractWith(owner));
            if (containerTwoB != null) {
                containerTwoB.onContainerClosed(owner);
            }

            boolean repairedOne = NeuralLinkService.pair(owner, pigOneId);
            NeuralLinkStorage.LinkRecord repairedLink = findLink(
                NeuralLinkStorage.readLinks(BaublesNeuralCompat.getNeural(owner)),
                pigOne.getUniqueID());
            NeuralComputer pigOneCompOptOut = NeuralHostManager.getActiveMobComputer(pigOne);
            boolean openedOptOut = repairedLink != null
                && NeuralMobTerminalService.openRemoteTerminal(owner, repairedLink.getLinkId());
            Object gui53OptOut = pigOneCompOptOut == null ? null
                : handler.getServerGuiElement(
                    NeuralMobTerminalService.GUI_ID,
                    owner,
                    world,
                    pigOneCompOptOut.getInstanceID(),
                    pigOneCompOptOut.getID(),
                    pigOneId);
            ContainerMobNeuralComputer containerOptOut = gui53OptOut instanceof ContainerMobNeuralComputer
                ? (ContainerMobNeuralComputer) gui53OptOut
                : null;
            GameTestChecks.check(
                "RL re-pair after unpair opens remote session before opt-out",
                repairedOne && repairedLink != null
                    && openedOptOut
                    && pigOneCompOptOut != null
                    && containerOptOut != null
                    && containerOptOut.canInteractWith(owner)
                    && NeuralMobTerminalService.isViewing(owner, pigOneCompOptOut));

            Config.neuralLinkEnabled = false;
            NeuralHostManager.tick();
            GameTestChecks.check(
                "RL config opt-out tick closes remote session and denies link access",
                pigOneCompOptOut != null && !NeuralMobTerminalService.isViewing(owner, pigOneCompOptOut)
                    && containerOptOut != null
                    && !containerOptOut.canInteractWith(owner)
                    && !NeuralLinkService.canUseLinks(owner)
                    && repairedLink != null
                    && !NeuralMobTerminalService.openRemoteTerminal(owner, repairedLink.getLinkId())
                    && !NeuralLinkService.pair(owner, pigOneId)
                    && handler.getServerGuiElement(NeuralLinkService.GUI_ID, owner, world, 0, 0, 0) == null);

            Config.neuralLinkEnabled = true;
            NeuralHostManager.scanMobs(mobs, players);
            boolean rePaired = NeuralLinkService.pair(owner, pigOneId);
            NeuralLinkStorage.LinkRecord rePairedLink = findLink(
                NeuralLinkStorage.readLinks(BaublesNeuralCompat.getNeural(owner)),
                pigOne.getUniqueID());
            PlayerNeuralHost rescannedController = NeuralHostManager.getActiveHost(ownerId);
            MobNeuralHost rescannedPig = NeuralHostManager.getActiveMobHost(pigOne);
            GameTestChecks.check(
                "RL re-enable rescan restores link module and allows re-pair",
                rescannedController != null && rescannedController.isActive()
                    && rescannedController.hasModule(MODULE_ID)
                    && rescannedPig != null
                    && rescannedPig.isActive()
                    && rescannedPig.hasModule(MODULE_ID)
                    && NeuralLinkService.canUseLinks(owner)
                    && rePaired
                    && rePairedLink != null);

            NeuralComputer pigOneCompAfterOptOut = NeuralHostManager.getActiveMobComputer(pigOne);
            boolean openedAfterOptOut = rePairedLink != null
                && NeuralMobTerminalService.openRemoteTerminal(owner, rePairedLink.getLinkId());
            Object gui53AfterOptOut = pigOneCompAfterOptOut == null ? null
                : handler.getServerGuiElement(
                    NeuralMobTerminalService.GUI_ID,
                    owner,
                    world,
                    pigOneCompAfterOptOut.getInstanceID(),
                    pigOneCompAfterOptOut.getID(),
                    pigOneId);
            ContainerMobNeuralComputer containerAfterOptOut = gui53AfterOptOut instanceof ContainerMobNeuralComputer
                ? (ContainerMobNeuralComputer) gui53AfterOptOut
                : null;
            boolean containerValidBeforeEject = openedAfterOptOut && containerAfterOptOut != null
                && containerAfterOptOut.canInteractWith(owner)
                && pigOneCompAfterOptOut != null
                && NeuralMobTerminalService.isViewing(owner, pigOneCompAfterOptOut);
            boolean ejected = MobNeuralHostEvents.tryEject(owner, pigOne);
            GameTestChecks.check(
                "RL endpoint interface ejection closes remote session and container",
                containerValidBeforeEject && ejected
                    && !MobNeuralSlot.has(pigOne)
                    && !NeuralHostManager.hasActiveMobHost(pigOne.getUniqueID())
                    && !NeuralMobTerminalService.isViewing(owner, pigOneCompAfterOptOut)
                    && !containerAfterOptOut.canInteractWith(owner));
            if (containerAfterOptOut != null) {
                containerAfterOptOut.onContainerClosed(owner);
            }
            clearInventory(owner);
            owner.inventory.currentItem = 0;

            boolean pairedPigTwoForUnwear = NeuralLinkService.pair(owner, pigTwoId);
            NeuralLinkStorage.LinkRecord pigTwoLink = findLink(
                NeuralLinkStorage.readLinks(BaublesNeuralCompat.getNeural(owner)),
                pigTwo.getUniqueID());
            NeuralComputer pigTwoCompAfterOptOut = NeuralHostManager.getActiveMobComputer(pigTwo);
            boolean openedForUnwear = pigTwoLink != null
                && NeuralMobTerminalService.openRemoteTerminal(owner, pigTwoLink.getLinkId());
            Object gui53Unwear = pigTwoCompAfterOptOut == null ? null
                : handler.getServerGuiElement(
                    NeuralMobTerminalService.GUI_ID,
                    owner,
                    world,
                    pigTwoCompAfterOptOut.getInstanceID(),
                    pigTwoCompAfterOptOut.getID(),
                    pigTwoId);
            ContainerMobNeuralComputer containerUnwear = gui53Unwear instanceof ContainerMobNeuralComputer
                ? (ContainerMobNeuralComputer) gui53Unwear
                : null;
            GameTestChecks.check(
                "RL second host opens remote session before owner unwear",
                pairedPigTwoForUnwear && pigTwoLink != null
                    && openedForUnwear
                    && pigTwoCompAfterOptOut != null
                    && containerUnwear != null
                    && containerUnwear.canInteractWith(owner)
                    && NeuralMobTerminalService.isViewing(owner, pigTwoCompAfterOptOut));

            BaublesNeuralCompat.setNeural(owner, null);
            NeuralHostManager.scanMobs(mobs, players);
            GameTestChecks.check(
                "RL owner unwear deactivates controller and closes remote session",
                !NeuralHostManager.hasActiveHost(ownerId) && !NeuralLinkService.canUseLinks(owner)
                    && pigTwoCompAfterOptOut != null
                    && !NeuralMobTerminalService.isViewing(owner, pigTwoCompAfterOptOut)
                    && containerUnwear != null
                    && !containerUnwear.canInteractWith(owner)
                    && handler.getServerGuiElement(NeuralLinkService.GUI_ID, owner, world, 0, 0, 0) == null);
            if (containerUnwear != null) {
                containerUnwear.onContainerClosed(owner);
            }
        } catch (Exception e) {
            System.out.println(GameTestMod.PREFIX + " FAIL RL link checks threw " + e);
            GameTestChecks.check("RL link checks complete without exception", false);
        } finally {
            try {
                NeuralHostManager.resetForTest();
                NeuralMobTerminalService.reset();
                NeuralLinkService.resetForTest();
                clearInventory(owner);
                clearInventory(foreign);
                restoreInventory(owner, previousOwnerMain, previousOwnerCurrent);
                restoreInventory(foreign, previousForeignMain, previousForeignCurrent);
                BaublesNeuralCompat.setNeural(owner, previousOwnerWorn);
                BaublesNeuralCompat.setNeural(foreign, previousForeignWorn);
                owner.setPosition(previousOwnerX, previousOwnerY, previousOwnerZ);
                foreign.setPosition(previousForeignX, previousForeignY, previousForeignZ);
                for (Entity entity : tracked) {
                    removeTrackedEntity(world, entity);
                }
                if (linkDefinitionAdded && NeuralModuleRegistry.contains(NeuralLinkModuleDefinition.ID)) {
                    NeuralModuleRegistry.unregister(NeuralLinkModuleDefinition.ID);
                }
                if (linkAdapterAdded && AdapterRegistry.isRegistered(NeuralLinkModuleAdapter.SOURCE_ID)) {
                    AdapterRegistry.unregister(NeuralLinkModuleAdapter.SOURCE_ID);
                }
            } catch (RuntimeException e) {
                System.out.println(GameTestMod.PREFIX + " FAIL RL link cleanup threw " + e);
            } finally {
                Config.coreEnabled = oldCore;
                Config.adaptersEnabled = oldAdapters;
                Config.neuralEnabled = oldNeural;
                Config.docsEnabled = oldDocs;
                Config.neuralAuditLog = oldAudit;
                Config.neuralLinkEnabled = oldLinkEnabled;
                Config.neuralLinkMaxEndpoints = oldLinkMaxEndpoints;
                Config.neuralLinkPairRange = oldLinkPairRange;
                Config.neuralMaxModules = oldMaxModules;
                Config.neuralMaxModuleDataBytes = oldMaxDataBytes;
                Config.neuralModuleAllowlist = oldAllowlist;
                Config.neuralModuleDenylist = oldDenylist;
            }
        }
    }

    private static ItemStack linkInterface(UUID ownerId, String ownerName) {
        ItemStack stack = new ItemStack(ContentRegistry.neuralInterface);
        NeuralNbt.setOwner(stack, ownerId);
        NeuralNbt.setOwnerName(stack, ownerName);
        NeuralModuleStorage.install(stack, MODULE_ID, new ItemStack(ContentRegistry.neuralLink), null);
        return stack;
    }

    private static EntityPig spawnTracked(WorldServer world, List<Entity> tracked, double x, double y, double z) {
        world.getChunkFromBlockCoords((int) Math.floor(x), (int) Math.floor(z));
        EntityPig pig = new EntityPig(world);
        pig.setPosition(x, y, z);
        world.spawnEntityInWorld(pig);
        tracked.add(pig);
        return pig;
    }

    private static NeuralLinkStorage.LinkRecord findLink(List<NeuralLinkStorage.LinkRecord> links, UUID endpointUuid) {
        if (links == null || endpointUuid == null) {
            return null;
        }
        for (NeuralLinkStorage.LinkRecord record : links) {
            if (record != null && endpointUuid.equals(record.getEndpointUuid())) {
                return record;
            }
        }
        return null;
    }

    private static NeuralLinkSnapshot.LinkedHost findLinked(NeuralLinkSnapshot snapshot, int entityId) {
        if (snapshot == null) {
            return null;
        }
        for (NeuralLinkSnapshot.LinkedHost linked : snapshot.getLinkedHosts()) {
            if (linked != null && linked.getEntityId() == entityId) {
                return linked;
            }
        }
        return null;
    }

    private static boolean containsNearby(NeuralLinkSnapshot snapshot, int entityId) {
        if (snapshot == null) {
            return false;
        }
        for (NeuralLinkSnapshot.NearbyHost nearby : snapshot.getNearbyHosts()) {
            if (nearby != null && nearby.getEntityId() == entityId) {
                return true;
            }
        }
        return false;
    }

    private static void clearInventory(EntityPlayerMP player) {
        if (player == null || player.inventory == null || player.inventory.mainInventory == null) {
            return;
        }
        for (int i = 0; i < player.inventory.mainInventory.length; i++) {
            player.inventory.mainInventory[i] = null;
        }
    }

    private static void restoreInventory(EntityPlayerMP player, ItemStack[] previous, int previousCurrent) {
        if (player == null || player.inventory == null || player.inventory.mainInventory == null) {
            return;
        }
        for (int i = 0; i < player.inventory.mainInventory.length && i < previous.length; i++) {
            player.inventory.mainInventory[i] = previous[i];
        }
        player.inventory.currentItem = previousCurrent;
    }

    private static void removeTrackedEntity(WorldServer world, Entity entity) {
        if (entity == null) {
            return;
        }
        MobNeuralSlot.clear(entity);
        if (!entity.isDead) {
            entity.setDead();
        }
        world.removeEntity(entity);
        if (world.loadedEntityList != null) {
            world.loadedEntityList.remove(entity);
        }
    }
}
