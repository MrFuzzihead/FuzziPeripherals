package com.mrfuzzihead.fuzziperipherals.gametest;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.modules.PeripheralRackModule;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.neural.BaublesNeuralCompat;
import com.mrfuzzihead.fuzziperipherals.content.neural.ContainerNeuralModuleBay;
import com.mrfuzzihead.fuzziperipherals.content.neural.ItemNeuralModule;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralComputer;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralControlModuleAdapter;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralControlModuleDefinition;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralHostManager;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralModuleBayInventory;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralModuleBayService;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralModuleItems;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralModuleRegistry;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralModuleStorage;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralNbt;
import com.mrfuzzihead.fuzziperipherals.content.neural.PeripheralBayAdapter;
import com.mrfuzzihead.fuzziperipherals.content.neural.PeripheralBayModuleDefinition;
import com.mrfuzzihead.fuzziperipherals.content.neural.PeripheralBayStorage;
import com.mrfuzzihead.fuzziperipherals.content.neural.PlayerNeuralHost;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.core.gui.FuzziGuiHandler;

import dan200.computercraft.api.filesystem.IMount;
import dan200.computercraft.api.filesystem.IWritableMount;
import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.lua.ILuaTask;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.shared.computer.core.ComputerFamily;
import dan200.computercraft.shared.computer.items.ComputerItemFactory;
import dan200.computercraft.shared.peripheral.PeripheralType;
import dan200.computercraft.shared.peripheral.common.PeripheralItemFactory;

/**
 * K2 server-thread checks for physical neural module items, the owner-only Neural Module Bay container and the
 * Peripheral Bay module with real accepted block hardware. Uses real FakePlayer, worn neural item, NeuralComputer and
 * synchronous container/inventory calls; restores all config, inventory and registry state in finally.
 */
final class NeuralModuleBayChecks {

    private static final String CONTROL_ID = NeuralModuleItems.NEURAL_CONTROL_MODULE_ID;
    private static final String BAY_ID = NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID;
    private static final ILuaContext SYNC_CONTEXT = new SyncLuaContext();

    private NeuralModuleBayChecks() {}

    static void run(WorldServer world) {
        if (world == null || ContentRegistry.neuralInterface == null || !Config.neuralEnabled) {
            return;
        }

        boolean oldCore = Config.coreEnabled;
        boolean oldAdapters = Config.adaptersEnabled;
        boolean oldNeural = Config.neuralEnabled;
        boolean oldDocs = Config.docsEnabled;
        boolean oldKineticEnabled = Config.neuralControlEnabled;
        int oldMaxActions = Config.neuralControlMaxActionsPerSecond;
        int oldCooldown = Config.neuralControlActionCooldownTicks;
        int oldLookPitch = Config.neuralControlLookMaxPitch;
        float oldLaunchPower = Config.neuralControlLaunchMaxPower;
        float oldWalkRange = Config.neuralControlWalkRange;
        float oldWalkSpeed = Config.neuralControlWalkMaxSpeed;
        int oldUseDuration = Config.neuralControlUseMaxDuration;
        int oldMaxModules = Config.neuralMaxModules;
        int oldMaxDataBytes = Config.neuralMaxModuleDataBytes;
        int oldRackSlots = Config.neuralRackSlots;
        String[] oldAllowlist = Config.neuralModuleAllowlist;
        String[] oldDenylist = Config.neuralModuleDenylist;

        EntityPlayerMP owner = FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), "K2BayOwner"));
        EntityPlayerMP foreign = FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), "K2BayForeign"));
        UUID ownerId = owner.getUniqueID();
        ItemStack[] previousOwnerMain = owner.inventory.mainInventory.clone();
        ItemStack[] previousForeignMain = foreign.inventory.mainInventory.clone();
        int previousOwnerCurrent = owner.inventory.currentItem;
        int previousForeignCurrent = foreign.inventory.currentItem;
        ItemStack previousOwnerWorn = BaublesNeuralCompat.getNeural(owner);
        ItemStack previousForeignWorn = BaublesNeuralCompat.getNeural(foreign);
        float previousYaw = owner.rotationYaw;
        float previousPitch = owner.rotationPitch;

        boolean controlDefinitionAdded = false;
        boolean controlAdapterAdded = false;
        boolean bayDefinitionAdded = false;
        boolean bayAdapterAdded = false;

        try {
            Config.coreEnabled = true;
            Config.adaptersEnabled = true;
            Config.neuralEnabled = true;
            Config.docsEnabled = false;
            Config.neuralModuleAllowlist = new String[0];
            Config.neuralModuleDenylist = new String[0];
            Config.neuralMaxModules = 5;
            Config.neuralMaxModuleDataBytes = 4096;
            Config.neuralRackSlots = 3;
            Config.neuralControlEnabled = true;
            Config.neuralControlMaxActionsPerSecond = 20;
            Config.neuralControlActionCooldownTicks = 0;
            Config.neuralControlLookMaxPitch = 90;
            Config.neuralControlLaunchMaxPower = 1.0F;
            Config.neuralControlWalkRange = 8.0F;
            Config.neuralControlWalkMaxSpeed = 1.0F;
            Config.neuralControlUseMaxDuration = 200;

            boolean controlDefinitionBefore = NeuralModuleRegistry.contains(NeuralControlModuleDefinition.ID);
            boolean controlAdapterBefore = AdapterRegistry.isRegistered(NeuralControlModuleAdapter.SOURCE_ID);
            boolean bayDefinitionBefore = NeuralModuleRegistry.contains(PeripheralBayModuleDefinition.ID);
            boolean bayAdapterBefore = AdapterRegistry.isRegistered(PeripheralBayAdapter.SOURCE_ID);
            NeuralControlModuleDefinition.register();
            PeripheralBayModuleDefinition.register();
            controlDefinitionAdded = !controlDefinitionBefore
                && NeuralModuleRegistry.contains(NeuralControlModuleDefinition.ID);
            controlAdapterAdded = !controlAdapterBefore
                && AdapterRegistry.isRegistered(NeuralControlModuleAdapter.SOURCE_ID);
            bayDefinitionAdded = !bayDefinitionBefore
                && NeuralModuleRegistry.contains(PeripheralBayModuleDefinition.ID);
            bayAdapterAdded = !bayAdapterBefore && AdapterRegistry.isRegistered(PeripheralBayAdapter.SOURCE_ID);
            PeripheralRackModule.registerModules();

            GameTestChecks.check(
                "K2 physical module items and definitions are registered",
                ContentRegistry.neuralControlChip instanceof ItemNeuralModule
                    && ContentRegistry.peripheralBay instanceof ItemNeuralModule
                    && NeuralModuleRegistry.contains(NeuralControlModuleDefinition.ID)
                    && NeuralModuleRegistry.contains(PeripheralBayModuleDefinition.ID)
                    && AdapterRegistry.isRegistered(NeuralControlModuleAdapter.SOURCE_ID)
                    && AdapterRegistry.isRegistered(PeripheralBayAdapter.SOURCE_ID));

            ItemNeuralModule controlItem = (ItemNeuralModule) ContentRegistry.neuralControlChip;
            ItemNeuralModule bayItem = (ItemNeuralModule) ContentRegistry.peripheralBay;
            GameTestChecks.check(
                "K2 item to module ID mapping validates both directions",
                CONTROL_ID.equals(controlItem.getModuleId())
                    && NeuralModuleItems.NEURAL_CONTROL_ITEM_NAME.equals(controlItem.getRegistryItemName())
                    && BAY_ID.equals(bayItem.getModuleId())
                    && NeuralModuleItems.PERIPHERAL_BAY_ITEM_NAME.equals(bayItem.getRegistryItemName())
                    && CONTROL_ID.equals(NeuralModuleItems.moduleId(new ItemStack(ContentRegistry.neuralControlChip)))
                    && BAY_ID.equals(NeuralModuleItems.moduleId(new ItemStack(ContentRegistry.peripheralBay)))
                    && NeuralModuleItems.matchesModule(new ItemStack(ContentRegistry.neuralControlChip), CONTROL_ID)
                    && !NeuralModuleItems.matchesModule(new ItemStack(ContentRegistry.neuralControlChip), BAY_ID)
                    && NeuralModuleItems.moduleId(new ItemStack(Items.stick)) == null);

            ItemStack oversized = new ItemStack(ContentRegistry.neuralControlChip);
            oversized.stackSize = 2;
            GameTestChecks.check(
                "K2 oversized physical module stack is not a valid module item",
                !NeuralModuleItems.isModuleItem(oversized) && !NeuralModuleItems.matchesModule(oversized, CONTROL_ID));

            NeuralHostManager.resetForTest();
            NeuralHostManager.setPlayerSourceForTest(() -> Arrays.asList(owner, foreign));

            ItemStack neural = new ItemStack(ContentRegistry.neuralInterface);
            NeuralNbt.setOwner(neural, ownerId);
            owner.inventory.mainInventory[0] = neural;
            owner.inventory.currentItem = 0;
            foreign.inventory.mainInventory[0] = null;

            FuzziGuiHandler handler = new FuzziGuiHandler();
            GameTestChecks.check(
                "K2 claimed owner-held neural interface can modify and open the module bay",
                NeuralModuleBayService.canModify(owner, neural) && NeuralModuleBayService.tryOpen(owner, neural)
                    && NeuralModuleBayService.resolveClientStack(owner, 0) == neural);
            Object serverGui = handler.getServerGuiElement(NeuralModuleBayService.GUI_ID, owner, world, 0, 0, 0);
            ContainerNeuralModuleBay container = serverGui instanceof ContainerNeuralModuleBay
                ? (ContainerNeuralModuleBay) serverGui
                : null;
            GameTestChecks.check(
                "K2 GUI id routes owner to server ContainerNeuralModuleBay",
                container != null && container.canInteractWith(owner) && container.getTargetStack() == neural);

            foreign.inventory.mainInventory[0] = neural;
            GameTestChecks.check(
                "K2 foreign player cannot modify or open owner module bay",
                !NeuralModuleBayService.canModify(foreign, neural) && !NeuralModuleBayService.tryOpen(foreign, neural)
                    && handler.getServerGuiElement(NeuralModuleBayService.GUI_ID, foreign, world, 0, 0, 0) == null);
            foreign.inventory.mainInventory[0] = null;

            ItemStack unowned = new ItemStack(ContentRegistry.neuralInterface);
            owner.inventory.mainInventory[0] = unowned;
            GameTestChecks.check(
                "K2 unowned neural interface right-click claims and opens module bay",
                !NeuralModuleBayService.canModify(owner, unowned) && NeuralModuleBayService.tryOpen(owner, unowned)
                    && ownerId.equals(NeuralNbt.getOwner(unowned))
                    && handler.getServerGuiElement(NeuralModuleBayService.GUI_ID, owner, world, 0, 0, 0) != null);
            owner.inventory.mainInventory[0] = neural;

            if (container == null) {
                return;
            }
            NeuralModuleBayInventory inventory = container.getBayInventory();
            GameTestChecks.check(
                "K2 container exposes bounded module and bay slots",
                inventory.getModuleSlotCount() == 5 && inventory.getBaySlotCount() == 3
                    && inventory.getSizeInventory() == 8
                    && container.getSlot(0)
                        .getSlotStackLimit() == 1);

            ItemStack controlModuleItem = new ItemStack(ContentRegistry.neuralControlChip);
            controlModuleItem.setTagCompound(marker("k2-kinetic"));
            ItemStack bayModuleItem = new ItemStack(ContentRegistry.peripheralBay);
            bayModuleItem.setTagCompound(marker("k2-bay"));
            GameTestChecks.check(
                "K2 module slots accept physical module items and reject non-module items",
                inventory.isItemValidForSlot(0, controlModuleItem) && inventory.isItemValidForSlot(1, bayModuleItem)
                    && !inventory.isItemValidForSlot(0, new ItemStack(Items.stick)));
            inventory.setInventorySlotContents(0, controlModuleItem);
            inventory.setInventorySlotContents(1, bayModuleItem);
            GameTestChecks.check(
                "K2 module slots install kinetic and bay items with exact NBT and order",
                Arrays.asList(CONTROL_ID, BAY_ID)
                    .equals(NeuralModuleStorage.listModules(neural))
                    && "k2-kinetic".equals(
                        NeuralModuleStorage.getStack(neural, CONTROL_ID)
                            .getTagCompound()
                            .getString("marker"))
                    && "k2-bay".equals(
                        NeuralModuleStorage.getStack(neural, BAY_ID)
                            .getTagCompound()
                            .getString("marker"))
                    && inventory.getStackInSlot(0)
                        .getItem() == ContentRegistry.neuralControlChip
                    && inventory.getStackInSlot(1)
                        .getItem() == ContentRegistry.peripheralBay);

            String rejectionBaseline = neural.getTagCompound()
                .toString();
            inventory.setInventorySlotContents(2, new ItemStack(ContentRegistry.neuralControlChip));
            inventory.setInventorySlotContents(2, new ItemStack(Items.stick));
            ItemStack oversizedKinetic = new ItemStack(ContentRegistry.neuralControlChip);
            oversizedKinetic.stackSize = 2;
            inventory.setInventorySlotContents(2, oversizedKinetic);
            inventory.setInventorySlotContents(0, new ItemStack(ContentRegistry.peripheralBay));
            inventory.setInventorySlotContents(0, new ItemStack(Items.stick));
            GameTestChecks.check(
                "K2 duplicate mismatch foreign and oversized module inserts reject without mutation",
                rejectionBaseline.equals(
                    neural.getTagCompound()
                        .toString())
                    && inventory.getStackInSlot(2) == null
                    && inventory.getStackInSlot(0)
                        .getItem() == ContentRegistry.neuralControlChip
                    && "k2-kinetic".equals(
                        inventory.getStackInSlot(0)
                            .getTagCompound()
                            .getString("marker"))
                    && Arrays.asList(CONTROL_ID, BAY_ID)
                        .equals(NeuralModuleStorage.listModules(neural)));

            Config.neuralMaxModules = 2;
            ItemStack capacityNeural = new ItemStack(ContentRegistry.neuralInterface);
            NeuralModuleBayInventory capacityInventory = new NeuralModuleBayInventory(capacityNeural, world, null);
            capacityInventory.setInventorySlotContents(0, new ItemStack(ContentRegistry.neuralControlChip));
            Config.neuralMaxModules = 1;
            String capacityBaseline = capacityNeural.getTagCompound()
                .toString();
            capacityInventory.setInventorySlotContents(1, new ItemStack(ContentRegistry.peripheralBay));
            Config.neuralMaxModules = 5;
            GameTestChecks.check(
                "K2 module capacity overflow rejects without mutating existing entries",
                capacityBaseline.equals(
                    capacityNeural.getTagCompound()
                        .toString())
                    && capacityInventory.getStackInSlot(1) == null
                    && Collections.singletonList(CONTROL_ID)
                        .equals(NeuralModuleStorage.listModules(capacityNeural)));

            ItemStack removedKinetic = inventory.decrStackSize(0, 1);
            GameTestChecks.check(
                "K2 removing kinetic module returns exact stack with NBT",
                removedKinetic != null && removedKinetic.getItem() == ContentRegistry.neuralControlChip
                    && removedKinetic.stackSize == 1
                    && "k2-kinetic".equals(
                        removedKinetic.getTagCompound()
                            .getString("marker"))
                    && Collections.singletonList(BAY_ID)
                        .equals(NeuralModuleStorage.listModules(neural))
                    && !NeuralModuleStorage.hasModule(neural, CONTROL_ID));
            ItemStack removedBay = inventory.decrStackSize(0, 1);
            GameTestChecks.check(
                "K2 removing bay module returns exact stack with NBT and no loss",
                removedBay != null && removedBay.getItem() == ContentRegistry.peripheralBay
                    && removedBay.stackSize == 1
                    && "k2-bay".equals(
                        removedBay.getTagCompound()
                            .getString("marker"))
                    && NeuralModuleStorage.listModules(neural)
                        .isEmpty());
            inventory.setInventorySlotContents(0, removedKinetic);
            inventory.setInventorySlotContents(1, removedBay);
            GameTestChecks.check(
                "K2 reinserted module items preserve order and exact NBT",
                Arrays.asList(CONTROL_ID, BAY_ID)
                    .equals(NeuralModuleStorage.listModules(neural))
                    && "k2-kinetic".equals(
                        NeuralModuleStorage.getStack(neural, CONTROL_ID)
                            .getTagCompound()
                            .getString("marker"))
                    && "k2-bay".equals(
                        NeuralModuleStorage.getStack(neural, BAY_ID)
                            .getTagCompound()
                            .getString("marker")));

            ItemStack copiedNeural = neural.copy();
            GameTestChecks.check(
                "K2 module item NBT persists across item copy and reuse",
                Arrays.asList(CONTROL_ID, BAY_ID)
                    .equals(NeuralModuleStorage.listModules(copiedNeural))
                    && "k2-kinetic".equals(
                        NeuralModuleStorage.getStack(copiedNeural, CONTROL_ID)
                            .getTagCompound()
                            .getString("marker"))
                    && "k2-bay".equals(
                        NeuralModuleStorage.getStack(copiedNeural, BAY_ID)
                            .getTagCompound()
                            .getString("marker")));

            BaublesNeuralCompat.setNeural(owner, neural);
            owner.inventory.mainInventory[0] = null;
            owner.inventory.currentItem = 0;
            owner.clearItemInUse();
            NeuralHostManager.scan(Collections.singletonList(owner));
            PlayerNeuralHost host = NeuralHostManager.getActiveHost(ownerId);
            NeuralComputer computer = NeuralHostManager.getActiveComputer(ownerId);
            GameTestChecks.check(
                "K2 worn neural activates host with physical kinetic and peripheral bay",
                host != null && computer instanceof NeuralComputer
                    && computer.getID() > 0
                    && host.hasModule(CONTROL_ID)
                    && host.hasModule(BAY_ID));
            if (host == null || computer == null) {
                return;
            }
            StubComputerAccess access = new StubComputerAccess(computer.getID());
            GameTestChecks.check(
                "K2 host module order matches stored physical entries",
                Arrays.asList(CONTROL_ID, BAY_ID)
                    .equals(host.listModules()));
            ILuaObject controlHandle = host.getModule(CONTROL_ID, access);
            GameTestChecks.check(
                "K2 physical kinetic handle exposes all nineteen K5a fixed methods",
                controlHandle != null && controlHandle.getMethodNames().length == 54
                    && Arrays.asList(controlHandle.getMethodNames())
                        .containsAll(
                            Arrays.asList(
                                "attack",
                                "damage",
                                "dig",
                                "disableAI",
                                "dismount",
                                "enableAI",
                                "endLove",
                                "explode",
                                "extinguish",
                                "follow",
                                "getAttackTarget",
                                "getEquipment",
                                "getHealth",
                                "getLook",
                                "getPosition",
                                "getVehicle",
                                "getVelocity",
                                "grow",
                                "guard",
                                "heal",
                                "ignite",
                                "isAIEnabled",
                                "isAlive",
                                "isBurning",
                                "isInWater",
                                "isOnGround",
                                "isWalking",
                                "jump",
                                "launch",
                                "look",
                                "lookAt",
                                "love",
                                "mount",
                                "propel",
                                "setAngry",
                                "setAttackTarget",
                                "setBaby",
                                "setMovementTarget",
                                "setPersistent",
                                "setPowered",
                                "setTarget",
                                "setTurnAngle",
                                "shear",
                                "shoot",
                                "sit",
                                "sneak",
                                "sprint",
                                "stop",
                                "stopDigging",
                                "swing",
                                "teleport",
                                "toggleJumping",
                                "use",
                                "walk")));
            if (controlHandle == null) {
                return;
            }
            owner.rotationYaw = 0.0F;
            owner.rotationPitch = 0.0F;
            boolean lookOk = Boolean.TRUE.equals(callModule(controlHandle, "look", 35.0D, 8.0D));
            GameTestChecks.check(
                "K2 physical kinetic action works through real neural module handle",
                lookOk && close(owner.rotationYaw, 35.0F) && close(owner.rotationPitch, 8.0F));

            NeuralModuleBayInventory hostInventory = new NeuralModuleBayInventory(neural, world, null);
            int controlSlot = indexOfModule(neural, CONTROL_ID);
            ItemStack removedKineticFromHost = hostInventory.decrStackSize(controlSlot, 1);
            GameTestChecks.check(
                "K2 removing kinetic item from worn neural returns physical stack",
                removedKineticFromHost != null && removedKineticFromHost.getItem() == ContentRegistry.neuralControlChip
                    && "k2-kinetic".equals(
                        removedKineticFromHost.getTagCompound()
                            .getString("marker")));
            NeuralHostManager.scan(Collections.singletonList(owner));
            GameTestChecks.check(
                "K2 kinetic removal invalidates handle and hides module without disturbing bay",
                !host.hasModule(CONTROL_ID) && host.getModule(CONTROL_ID, access) == null
                    && throwsLua(controlHandle, "swing")
                    && host.hasModule(BAY_ID));
            int controlReinsertSlot = NeuralModuleStorage.listModules(neural)
                .size();
            hostInventory.setInventorySlotContents(controlReinsertSlot, removedKineticFromHost);
            NeuralHostManager.scan(Collections.singletonList(owner));
            ILuaObject controlHandle2 = host.getModule(CONTROL_ID, access);
            GameTestChecks.check(
                "K2 kinetic reinsertion activates fresh working physical handle",
                controlHandle2 != null && controlHandle2 != controlHandle
                    && host.hasModule(CONTROL_ID)
                    && Boolean.TRUE.equals(callModule(controlHandle2, "swing")));

            Config.neuralControlEnabled = false;
            NeuralHostManager.scan(Collections.singletonList(owner));
            GameTestChecks.check(
                "K2 master gate disable hides physical kinetic and invalidates handle",
                !host.hasModule(CONTROL_ID) && host.getModule(CONTROL_ID, access) == null
                    && throwsLua(controlHandle2, "swing")
                    && host.hasModule(BAY_ID));
            Config.neuralControlEnabled = true;
            NeuralHostManager.scan(Collections.singletonList(owner));
            ILuaObject controlHandle3 = host.getModule(CONTROL_ID, access);
            GameTestChecks.check(
                "K2 master gate re-enable with physical item activates fresh kinetic handle",
                controlHandle3 != null && controlHandle3 != controlHandle2
                    && host.hasModule(CONTROL_ID)
                    && Boolean.TRUE.equals(callModule(controlHandle3, "swing")));

            int bayModuleSlot = indexOfModule(neural, BAY_ID);
            GameTestChecks.check("K2 bay module slot is tracked after kinetic reinsertion", bayModuleSlot >= 0);
            NeuralModuleBayInventory bayInventory = new NeuralModuleBayInventory(neural, world, null);
            int baySlotBase = bayInventory.getModuleSlotCount();
            ItemStack sensorItem = new ItemStack(ContentRegistry.sensor);
            sensorItem.setTagCompound(marker("k2-sensor"));
            GameTestChecks.check(
                "K2 bay hardware slot accepts real sensor block item",
                bayInventory.isBayInstalled() && bayInventory.isItemValidForSlot(baySlotBase, sensorItem));

            ItemStack wiredModem = PeripheralItemFactory.create(PeripheralType.WiredModem, null, 1);
            ItemStack monitor = PeripheralItemFactory.create(PeripheralType.Monitor, null, 1);
            ItemStack printer = PeripheralItemFactory.create(PeripheralType.Printer, null, 1);
            ItemStack computerItem = ComputerItemFactory.create(777, "k2-rejected", ComputerFamily.Normal);
            boolean anyExcludedValid = bayInventory.isItemValidForSlot(baySlotBase, wiredModem)
                || bayInventory.isItemValidForSlot(baySlotBase, monitor)
                || bayInventory.isItemValidForSlot(baySlotBase, printer)
                || bayInventory.isItemValidForSlot(baySlotBase, computerItem);
            String excludedBaseline = neural.getTagCompound()
                .toString();
            bayInventory.setInventorySlotContents(baySlotBase + 1, wiredModem);
            bayInventory.setInventorySlotContents(baySlotBase + 1, monitor);
            bayInventory.setInventorySlotContents(baySlotBase + 1, printer);
            bayInventory.setInventorySlotContents(baySlotBase + 1, computerItem);
            ItemStack bayBeforeHardware = NeuralModuleStorage.getStack(neural, BAY_ID);
            GameTestChecks.check(
                "K2 excluded monitor/printer/computer/wired modem hardware rejected without mutation",
                !anyExcludedValid && excludedBaseline.equals(
                    neural.getTagCompound()
                        .toString())
                    && bayInventory.getStackInSlot(baySlotBase + 1) == null
                    && bayBeforeHardware != null
                    && PeripheralBayStorage.size(bayBeforeHardware) == 0);

            bayInventory.setInventorySlotContents(baySlotBase, sensorItem);
            ItemStack storedBay = NeuralModuleStorage.getStack(neural, BAY_ID);
            GameTestChecks.check(
                "K2 bay hardware slot stores exact hardware item and marker in bay item NBT",
                storedBay != null && PeripheralBayStorage.size(storedBay) == 1
                    && PeripheralBayStorage.getHardware(storedBay, 0) != null
                    && PeripheralBayStorage.getHardware(storedBay, 0)
                        .getItem() == sensorItem.getItem()
                    && "k2-sensor".equals(
                        PeripheralBayStorage.getHardware(storedBay, 0)
                            .getTagCompound()
                            .getString("marker"))
                    && "k2-bay".equals(
                        storedBay.getTagCompound()
                            .getString("marker")));

            NeuralHostManager.scan(Collections.singletonList(owner));
            storedBay = NeuralModuleStorage.getStack(neural, BAY_ID);
            NBTTagCompound tileNbt = storedBay == null ? null : PeripheralBayStorage.getTileNbt(storedBay, 0);
            GameTestChecks.check(
                "K2 bay tick persists hardware tile NBT into bay item",
                tileNbt != null && tileNbt.hasKey("fuzziperipherals:sensor_range", 3));
            GameTestChecks.check(
                "K2 bay hardware marker and module marker survive tile persistence",
                storedBay != null && "k2-bay".equals(
                    storedBay.getTagCompound()
                        .getString("marker"))
                    && PeripheralBayStorage.getHardware(storedBay, 0) != null
                    && "k2-sensor".equals(
                        PeripheralBayStorage.getHardware(storedBay, 0)
                            .getTagCompound()
                            .getString("marker")));

            ILuaObject bayHandle = host.getModule(BAY_ID, access);
            GameTestChecks.check("K2 physical bay handle exposes fixed list/wrap methods", fixedBayMethods(bayHandle));
            if (bayHandle == null) {
                return;
            }
            Map<?, ?> listed = bayListMap(bayHandle);
            Map<?, ?> firstEntry = listed != null && listed.get(1) instanceof Map ? (Map<?, ?>) listed.get(1) : null;
            GameTestChecks.check(
                "K2 bay.list returns hardware index, type and name",
                listed != null && listed.size() == 1
                    && firstEntry != null
                    && firstEntry.get("index") instanceof Number
                    && ((Number) firstEntry.get("index")).intValue() == 1
                    && "sensor".equals(firstEntry.get("type"))
                    && firstEntry.get("name") instanceof String
                    && !((String) firstEntry.get("name")).trim()
                        .isEmpty());

            Object wrappedObj = callModule(bayHandle, "wrap", 1.0D);
            ILuaObject wrapper = wrappedObj instanceof ILuaObject ? (ILuaObject) wrappedObj : null;
            GameTestChecks.check(
                "K2 bay.wrap returns typed sensor wrapper",
                wrapper != null && Arrays.asList(wrapper.getMethodNames())
                    .contains("getRange"));
            if (wrapper == null) {
                return;
            }
            int expectedRange = Math
                .max(1, world.isRaining() && world.isThundering() ? Config.sensorStormRange : Config.sensorRange);
            Object rangeValue = callModule(wrapper, "getRange");
            GameTestChecks.check(
                "K2 wrapped sensor getRange returns expected numeric range",
                rangeValue instanceof Number && ((Number) rangeValue).intValue() == expectedRange);
            Object wrappedByTypeObj = callModule(bayHandle, "wrap", "sensor");
            ILuaObject wrapperByType = wrappedByTypeObj instanceof ILuaObject ? (ILuaObject) wrappedByTypeObj : null;
            GameTestChecks.check(
                "K2 bay.wrap by type returns sensor wrapper",
                wrapperByType != null && Arrays.asList(wrapperByType.getMethodNames())
                    .contains("getRange"));

            ItemStack removedHardware = bayInventory.decrStackSize(baySlotBase, 1);
            GameTestChecks.check(
                "K2 removing bay hardware returns exact hardware item with NBT",
                removedHardware != null && removedHardware.getItem() == sensorItem.getItem()
                    && "k2-sensor".equals(
                        removedHardware.getTagCompound()
                            .getString("marker"))
                    && PeripheralBayStorage.size(NeuralModuleStorage.getStack(neural, BAY_ID)) == 0);
            GameTestChecks.check(
                "K2 wrappers are stale after hardware removal",
                throwsLua(wrapper, "getRange") && (wrapperByType == null || throwsLua(wrapperByType, "getRange")));

            bayInventory.setInventorySlotContents(baySlotBase, removedHardware);
            GameTestChecks.check(
                "K2 hardware reinsert restores exact marker",
                PeripheralBayStorage.getHardware(NeuralModuleStorage.getStack(neural, BAY_ID), 0) != null
                    && "k2-sensor".equals(
                        PeripheralBayStorage.getHardware(NeuralModuleStorage.getStack(neural, BAY_ID), 0)
                            .getTagCompound()
                            .getString("marker")));
            NeuralHostManager.scan(Collections.singletonList(owner));
            storedBay = NeuralModuleStorage.getStack(neural, BAY_ID);
            GameTestChecks.check(
                "K2 reloaded bay persists hardware tile NBT again",
                storedBay != null && PeripheralBayStorage.getTileNbt(storedBay, 0) != null);
            Object freshWrappedObj = callModule(bayHandle, "wrap", 1.0D);
            ILuaObject freshWrapper = freshWrappedObj instanceof ILuaObject ? (ILuaObject) freshWrappedObj : null;
            GameTestChecks.check(
                "K2 fresh wrapper after hardware reinsert works",
                freshWrapper != null && freshWrapper != wrapper
                    && callModule(freshWrapper, "getRange") instanceof Number);

            bayModuleSlot = indexOfModule(neural, BAY_ID);
            ItemStack removedBayWithHardware = bayInventory.decrStackSize(bayModuleSlot, 1);
            GameTestChecks.check(
                "K2 removing bay module preserves hardware and tile NBT in returned bay item",
                removedBayWithHardware != null && removedBayWithHardware.getItem() == ContentRegistry.peripheralBay
                    && "k2-bay".equals(
                        removedBayWithHardware.getTagCompound()
                            .getString("marker"))
                    && PeripheralBayStorage.size(removedBayWithHardware) == 1
                    && "k2-sensor".equals(
                        PeripheralBayStorage.getHardware(removedBayWithHardware, 0)
                            .getTagCompound()
                            .getString("marker"))
                    && PeripheralBayStorage.getTileNbt(removedBayWithHardware, 0) != null);
            GameTestChecks.check(
                "K2 wrapper is stale immediately after bay module removal",
                freshWrapper != null && throwsLua(freshWrapper, "getRange"));
            NeuralHostManager.scan(Collections.singletonList(owner));
            GameTestChecks.check(
                "K2 bay module removal invalidates bay handle and hides module",
                !host.hasModule(BAY_ID) && host.getModule(BAY_ID, access) == null
                    && throwsLua(bayHandle, "list")
                    && !NeuralModuleStorage.hasModule(neural, BAY_ID));
            int bayReinsertSlot = NeuralModuleStorage.listModules(neural)
                .size();
            bayInventory.setInventorySlotContents(bayReinsertSlot, removedBayWithHardware);
            NeuralHostManager.scan(Collections.singletonList(owner));
            ILuaObject bayHandle2 = host.getModule(BAY_ID, access);
            Map<?, ?> restoredList = bayHandle2 == null ? null : bayListMap(bayHandle2);
            GameTestChecks.check(
                "K2 bay reinsertion restores module, hardware and fresh handle",
                bayHandle2 != null && bayHandle2 != bayHandle
                    && host.hasModule(BAY_ID)
                    && restoredList != null
                    && restoredList.size() == 1
                    && restoredList.get(1) instanceof Map
                    && "sensor".equals(((Map<?, ?>) restoredList.get(1)).get("type")));
            Object restoredWrappedObj = bayHandle2 == null ? null : callModule(bayHandle2, "wrap", 1.0D);
            ILuaObject restoredWrapper = restoredWrappedObj instanceof ILuaObject ? (ILuaObject) restoredWrappedObj
                : null;
            Object restoredRange = restoredWrapper == null ? null : callModule(restoredWrapper, "getRange");
            GameTestChecks.check(
                "K2 restored bay wrapper works with preserved hardware",
                restoredWrapper != null && restoredRange instanceof Number
                    && ((Number) restoredRange).intValue() == expectedRange);

            BaublesNeuralCompat.setNeural(owner, null);
            owner.inventory.mainInventory[0] = neural;
            NeuralHostManager.scan(Collections.singletonList(owner));
            GameTestChecks.check(
                "K2 unwear invalidates bay handle and wrapper",
                throwsLua(restoredWrapper, "getRange") && throwsLua(bayHandle2, "list")
                    && !NeuralHostManager.hasActiveHost(ownerId));
            GameTestChecks.check(
                "K2 unwear preserves module and bay hardware NBT",
                NeuralModuleStorage.hasModule(neural, CONTROL_ID) && NeuralModuleStorage.hasModule(neural, BAY_ID)
                    && peripheralBayHardwareIntact(neural));

            owner.inventory.mainInventory[0] = null;
            BaublesNeuralCompat.setNeural(owner, neural);
            NeuralHostManager.scan(Collections.singletonList(owner));
            PlayerNeuralHost rewearHost = NeuralHostManager.getActiveHost(ownerId);
            ILuaObject rewearHandle = rewearHost == null ? null : rewearHost.getModule(BAY_ID, access);
            Object rewearWrappedObj = rewearHandle == null ? null : callModule(rewearHandle, "wrap", 1.0D);
            ILuaObject rewearWrapper = rewearWrappedObj instanceof ILuaObject ? (ILuaObject) rewearWrappedObj : null;
            GameTestChecks.check(
                "K2 rewear reactivates physical modules with preserved hardware",
                rewearHost != null && rewearHost.hasModule(CONTROL_ID)
                    && rewearHost.hasModule(BAY_ID)
                    && rewearHandle != null
                    && rewearHandle != bayHandle2
                    && rewearWrapper != null
                    && callModule(rewearWrapper, "getRange") instanceof Number);

            Config.neuralModuleDenylist = new String[] { BAY_ID };
            NeuralHostManager.scan(Collections.singletonList(owner));
            GameTestChecks.check(
                "K2 config denylist disables bay and invalidates wrapper and handle",
                rewearHost != null && !rewearHost.hasModule(BAY_ID)
                    && rewearHost.getModule(BAY_ID, access) == null
                    && rewearHandle != null
                    && throwsLua(rewearHandle, "list")
                    && rewearWrapper != null
                    && throwsLua(rewearWrapper, "getRange"));
            Config.neuralModuleDenylist = new String[0];
            NeuralHostManager.scan(Collections.singletonList(owner));
            ILuaObject reenabledHandle = rewearHost == null ? null : rewearHost.getModule(BAY_ID, access);
            Object reenabledWrappedObj = reenabledHandle == null ? null : callModule(reenabledHandle, "wrap", 1.0D);
            ILuaObject reenabledWrapper = reenabledWrappedObj instanceof ILuaObject ? (ILuaObject) reenabledWrappedObj
                : null;
            GameTestChecks.check(
                "K2 clearing config denylist reactivates bay with preserved hardware",
                reenabledHandle != null && reenabledHandle != rewearHandle
                    && reenabledWrapper != null
                    && bayListMap(reenabledHandle) != null
                    && bayListMap(reenabledHandle).size() == 1);

            NeuralHostManager.resetForTest();
            GameTestChecks.check(
                "K2 reset invalidates bay handle and wrapper",
                reenabledWrapper != null && throwsLua(reenabledWrapper, "getRange")
                    && reenabledHandle != null
                    && throwsLua(reenabledHandle, "list")
                    && !NeuralHostManager.hasActiveHost(ownerId));
            GameTestChecks.check(
                "K2 reset preserves module and bay hardware NBT on item",
                NeuralModuleStorage.hasModule(neural, CONTROL_ID) && NeuralModuleStorage.hasModule(neural, BAY_ID)
                    && peripheralBayHardwareIntact(neural));
            NeuralHostManager.setPlayerSourceForTest(() -> Arrays.asList(owner, foreign));
            NeuralHostManager.scan(Collections.singletonList(owner));
            PlayerNeuralHost postResetHost = NeuralHostManager.getActiveHost(ownerId);
            ILuaObject postResetBay = postResetHost == null ? null : postResetHost.getModule(BAY_ID, access);
            GameTestChecks.check(
                "K2 rescan after reset reuses physical modules and hardware",
                postResetHost != null && postResetHost.hasModule(CONTROL_ID)
                    && postResetBay != null
                    && postResetBay != reenabledHandle
                    && bayListMap(postResetBay) != null
                    && bayListMap(postResetBay).size() == 1);
        } catch (Exception e) {
            System.out.println(GameTestMod.PREFIX + " FAIL K2 neural module bay checks threw " + e);
            GameTestChecks.check("K2 neural module bay checks complete without exception", false);
        } finally {
            NeuralHostManager.resetForTest();
            try {
                if (owner.isUsingItem()) {
                    owner.clearItemInUse();
                }
                if (foreign.isUsingItem()) {
                    foreign.clearItemInUse();
                }
            } catch (RuntimeException e) {
                System.out.println(GameTestMod.PREFIX + " FAIL K2 item-use restore threw " + e);
            }
            restoreInventory(owner, previousOwnerMain, previousOwnerCurrent);
            restoreInventory(foreign, previousForeignMain, previousForeignCurrent);
            owner.rotationYaw = previousYaw;
            owner.rotationPitch = previousPitch;
            BaublesNeuralCompat.setNeural(owner, previousOwnerWorn);
            BaublesNeuralCompat.setNeural(foreign, previousForeignWorn);
            if (controlDefinitionAdded && NeuralModuleRegistry.contains(NeuralControlModuleDefinition.ID)) {
                NeuralModuleRegistry.unregister(NeuralControlModuleDefinition.ID);
            }
            if (controlAdapterAdded && AdapterRegistry.isRegistered(NeuralControlModuleAdapter.SOURCE_ID)) {
                AdapterRegistry.unregister(NeuralControlModuleAdapter.SOURCE_ID);
            }
            if (bayDefinitionAdded && NeuralModuleRegistry.contains(PeripheralBayModuleDefinition.ID)) {
                NeuralModuleRegistry.unregister(PeripheralBayModuleDefinition.ID);
            }
            if (bayAdapterAdded && AdapterRegistry.isRegistered(PeripheralBayAdapter.SOURCE_ID)) {
                AdapterRegistry.unregister(PeripheralBayAdapter.SOURCE_ID);
            }
            Config.coreEnabled = oldCore;
            Config.adaptersEnabled = oldAdapters;
            Config.neuralEnabled = oldNeural;
            Config.docsEnabled = oldDocs;
            Config.neuralControlEnabled = oldKineticEnabled;
            Config.neuralControlMaxActionsPerSecond = oldMaxActions;
            Config.neuralControlActionCooldownTicks = oldCooldown;
            Config.neuralControlLookMaxPitch = oldLookPitch;
            Config.neuralControlLaunchMaxPower = oldLaunchPower;
            Config.neuralControlWalkRange = oldWalkRange;
            Config.neuralControlWalkMaxSpeed = oldWalkSpeed;
            Config.neuralControlUseMaxDuration = oldUseDuration;
            Config.neuralMaxModules = oldMaxModules;
            Config.neuralMaxModuleDataBytes = oldMaxDataBytes;
            Config.neuralRackSlots = oldRackSlots;
            Config.neuralModuleAllowlist = oldAllowlist;
            Config.neuralModuleDenylist = oldDenylist;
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

    private static boolean peripheralBayHardwareIntact(ItemStack neural) {
        ItemStack bay = NeuralModuleStorage.getStack(neural, BAY_ID);
        if (bay == null || PeripheralBayStorage.size(bay) != 1) {
            return false;
        }
        ItemStack hardware = PeripheralBayStorage.getHardware(bay, 0);
        return hardware != null && hardware.getItem() == Item.getItemFromBlock(ContentRegistry.sensor)
            && hardware.getTagCompound() != null
            && "k2-sensor".equals(
                hardware.getTagCompound()
                    .getString("marker"))
            && PeripheralBayStorage.getTileNbt(bay, 0) != null;
    }

    private static int indexOfModule(ItemStack neural, String moduleId) {
        return NeuralModuleStorage.listModules(neural)
            .indexOf(moduleId);
    }

    private static NBTTagCompound marker(String value) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("marker", value);
        return tag;
    }

    private static boolean fixedBayMethods(ILuaObject handle) {
        if (handle == null) {
            return false;
        }
        boolean hasList = false;
        boolean hasWrap = false;
        for (String name : handle.getMethodNames()) {
            if ("list".equals(name)) {
                hasList = true;
            } else if ("wrap".equals(name)) {
                hasWrap = true;
            } else if (!"getAdvancedMethodsData".equals(name)) {
                return false;
            }
        }
        return hasList && hasWrap;
    }

    private static Map<?, ?> bayListMap(ILuaObject bayHandle) throws Exception {
        Object listed = callModule(bayHandle, "list");
        return listed instanceof Map ? (Map<?, ?>) listed : null;
    }

    private static boolean close(double actual, double expected) {
        return Math.abs(actual - expected) < 0.0001D;
    }

    private static Object callModule(ILuaObject object, String method, Object... args) throws Exception {
        int index = Arrays.asList(object.getMethodNames())
            .indexOf(method);
        if (index < 0) {
            throw new IllegalArgumentException("Missing method " + method);
        }
        return unwrapSingle(object.callMethodResult(SYNC_CONTEXT, index, args));
    }

    private static Object unwrapSingle(Object result) throws Exception {
        Object current = result;
        for (int depth = 0; depth < 8; depth++) {
            if (current instanceof MethodResult) {
                MethodResult methodResult = (MethodResult) current;
                if (!methodResult.isImmediate()) {
                    throw new IllegalStateException("Expected an immediate MethodResult in a synchronous check");
                }
                Object[] values = methodResult.getResults();
                if (values == null || values.length == 0) {
                    return null;
                }
                if (values.length == 1) {
                    current = values[0];
                    continue;
                }
                return values;
            }
            if (current instanceof Object[]) {
                Object[] values = (Object[]) current;
                if (values.length == 0) {
                    return null;
                }
                if (values.length == 1) {
                    current = values[0];
                    continue;
                }
                return values;
            }
            return current;
        }
        return current;
    }

    private static boolean throwsLua(ILuaObject object, String method, Object... args) {
        try {
            callModule(object, method, args);
            return false;
        } catch (LuaException e) {
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static final class SyncLuaContext implements ILuaContext {

        @Override
        public MethodResult executeMainThreadTask(ILuaTask task) throws LuaException {
            return MethodResult.of(task.execute());
        }

        @Override
        public long issueMainThreadTask(ILuaTask task) throws LuaException {
            task.execute();
            return 1L;
        }
    }

    private static final class StubComputerAccess implements IComputerAccess {

        private final int id;

        private StubComputerAccess(int id) {
            this.id = id;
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
        public void queueEvent(String event, Object[] args) {}

        @Override
        public String getAttachmentName() {
            return "k2-neural-bay-test";
        }
    }
}
