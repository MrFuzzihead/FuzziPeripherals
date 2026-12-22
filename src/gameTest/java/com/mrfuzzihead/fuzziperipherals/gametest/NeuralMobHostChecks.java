package com.mrfuzzihead.fuzziperipherals.gametest;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityMinecartEmpty;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.living.LivingDropsEvent;

import com.mojang.authlib.GameProfile;
import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.neural.ContainerMobNeuralComputer;
import com.mrfuzzihead.fuzziperipherals.content.neural.MobNeuralHost;
import com.mrfuzzihead.fuzziperipherals.content.neural.MobNeuralHostEvents;
import com.mrfuzzihead.fuzziperipherals.content.neural.MobNeuralSlot;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralComputer;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralControlModuleAdapter;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralControlModuleDefinition;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralHostManager;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralMobTerminalService;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralModuleRegistry;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralModuleStorage;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralNbt;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.core.gui.FuzziGuiHandler;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.filesystem.IMount;
import dan200.computercraft.api.filesystem.IWritableMount;
import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.lua.ILuaTask;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.peripheral.IComputerAccess;

/**
 * K3 server-thread checks for mob neural hosts, real item/entity serialization, attach/eject/drop interactions,
 * kinetic actions and config gates on real mobs, runtime restoration, connector terminal authorization and cleanup.
 */
final class NeuralMobHostChecks {

    private static final ILuaContext SYNC_CONTEXT = new SyncLuaContext();
    private static final double PLATFORM_X = 200.5D;
    private static final double PLATFORM_Y = 101.0D;
    private static final double PLATFORM_Z = 200.5D;
    private static final int FLOOR_Y = 100;
    private static final int FLOOR_MIN = 196;
    private static final int FLOOR_MAX = 212;

    private NeuralMobHostChecks() {}

    static void run(WorldServer world) {
        if (world == null || ContentRegistry.neuralInterface == null
            || !Config.neuralEnabled
            || ContentRegistry.neuralControlChip == null
            || ContentRegistry.neuralDebugConnector == null) {
            return;
        }

        boolean oldCore = Config.coreEnabled;
        boolean oldAdapters = Config.adaptersEnabled;
        boolean oldNeural = Config.neuralEnabled;
        boolean oldDebugConnector = Config.neuralDebugConnectorEnabled;
        boolean oldDocs = Config.docsEnabled;
        boolean oldKineticEnabled = Config.neuralControlEnabled;
        int oldMaxActions = Config.neuralControlMaxActionsPerSecond;
        int oldCooldown = Config.neuralControlActionCooldownTicks;
        int oldLookPitch = Config.neuralControlLookMaxPitch;
        float oldLaunchPower = Config.neuralControlLaunchMaxPower;
        float oldWalkRange = Config.neuralControlWalkRange;
        float oldWalkSpeed = Config.neuralControlWalkMaxSpeed;
        int oldUseDuration = Config.neuralControlUseMaxDuration;
        boolean oldTeleportEnabled = Config.neuralControlTeleportEnabled;
        float oldTeleportRange = Config.neuralControlTeleportRange;
        boolean oldExplodeEnabled = Config.neuralControlExplodeEnabled;
        boolean oldShootEnabled = Config.neuralControlShootEnabled;
        float oldShootMax = Config.neuralControlShootMaxPotency;
        boolean oldPropelEnabled = Config.neuralControlPropelEnabled;
        float oldPropelMax = Config.neuralControlPropelMax;
        boolean oldTargetingEnabled = Config.neuralControlTargetingEnabled;
        float oldTargetRange = Config.neuralControlTargetRange;
        boolean oldSwingAttackEnabled = Config.neuralControlSwingAttackEnabled;
        boolean oldUseWorldInteractionEnabled = Config.neuralControlUseWorldInteractionEnabled;
        boolean oldDiggingEnabled = Config.neuralControlDiggingEnabled;
        int oldDigMaxDuration = Config.neuralControlDigMaxDuration;
        boolean oldMobUseEnabled = Config.neuralControlMobUseEnabled;
        boolean oldMovementEnabled = Config.neuralControlMovementControlEnabled;
        boolean oldCombatEnabled = Config.neuralControlCombatControlEnabled;
        boolean oldCapabilitiesEnabled = Config.neuralControlCapabilitiesEnabled;
        boolean oldVitalsEnabled = Config.neuralControlVitalsEnabled;
        float oldVitalsMax = Config.neuralControlVitalsMaxAmount;
        float oldFollowMax = Config.neuralControlFollowMaxDistance;
        float oldGuardMax = Config.neuralControlGuardMaxRadius;
        int oldMaxModules = Config.neuralMaxModules;
        int oldMaxDataBytes = Config.neuralMaxModuleDataBytes;
        String[] oldAllowlist = Config.neuralModuleAllowlist;
        String[] oldDenylist = Config.neuralModuleDenylist;

        EntityPlayerMP owner = FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), "K3MobHostOwner"));
        EntityPlayerMP foreign = FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), "K3MobHostForeign"));
        UUID ownerId = owner.getUniqueID();
        ItemStack[] previousOwnerMain = owner.inventory.mainInventory.clone();
        ItemStack[] previousForeignMain = foreign.inventory.mainInventory.clone();
        int previousOwnerCurrent = owner.inventory.currentItem;
        int previousForeignCurrent = foreign.inventory.currentItem;
        boolean previousOwnerCreative = owner.capabilities.isCreativeMode;
        boolean previousForeignCreative = foreign.capabilities.isCreativeMode;

        List<Entity> tracked = new ArrayList<>();
        boolean controlDefinitionAdded = false;
        boolean controlAdapterAdded = false;

        try {
            Config.coreEnabled = true;
            Config.adaptersEnabled = true;
            Config.neuralEnabled = true;
            Config.neuralDebugConnectorEnabled = true;
            Config.docsEnabled = false;
            Config.neuralModuleAllowlist = new String[0];
            Config.neuralModuleDenylist = new String[0];
            Config.neuralMaxModules = 5;
            Config.neuralMaxModuleDataBytes = 4096;
            Config.neuralControlEnabled = true;
            Config.neuralControlMaxActionsPerSecond = 100;
            Config.neuralControlActionCooldownTicks = 0;
            Config.neuralControlLookMaxPitch = 90;
            Config.neuralControlLaunchMaxPower = 1.0F;
            Config.neuralControlWalkRange = 8.0F;
            Config.neuralControlWalkMaxSpeed = 1.0F;
            Config.neuralControlUseMaxDuration = 200;
            Config.neuralControlTeleportEnabled = false;
            Config.neuralControlTeleportRange = 8.0F;
            Config.neuralControlExplodeEnabled = false;
            Config.neuralControlShootEnabled = false;
            Config.neuralControlShootMaxPotency = 1.0F;
            Config.neuralControlPropelEnabled = false;
            Config.neuralControlPropelMax = 2.0F;
            Config.neuralControlTargetingEnabled = false;
            Config.neuralControlTargetRange = 32.0F;
            Config.neuralControlSwingAttackEnabled = true;
            Config.neuralControlUseWorldInteractionEnabled = true;
            Config.neuralControlDiggingEnabled = true;
            Config.neuralControlDigMaxDuration = 200;
            Config.neuralControlMobUseEnabled = true;
            Config.neuralControlMovementControlEnabled = true;
            Config.neuralControlCombatControlEnabled = true;
            Config.neuralControlCapabilitiesEnabled = true;
            Config.neuralControlVitalsEnabled = true;
            Config.neuralControlVitalsMaxAmount = 20.0F;
            Config.neuralControlFollowMaxDistance = 16.0F;
            Config.neuralControlGuardMaxRadius = 32.0F;

            boolean controlDefinitionBefore = NeuralModuleRegistry.contains(NeuralControlModuleDefinition.ID);
            boolean controlAdapterBefore = AdapterRegistry.isRegistered(NeuralControlModuleAdapter.SOURCE_ID);
            NeuralControlModuleDefinition.register();
            controlDefinitionAdded = !controlDefinitionBefore
                && NeuralModuleRegistry.contains(NeuralControlModuleDefinition.ID);
            controlAdapterAdded = !controlAdapterBefore
                && AdapterRegistry.isRegistered(NeuralControlModuleAdapter.SOURCE_ID);

            clearInventory(owner);
            clearInventory(foreign);
            owner.inventory.currentItem = 0;
            foreign.inventory.currentItem = 0;
            owner.capabilities.isCreativeMode = false;
            foreign.capabilities.isCreativeMode = false;
            NeuralHostManager.resetForTest();
            NeuralMobTerminalService.reset();

            buildPlatform(world);

            GameTestChecks.check(
                "K3 mob slot eligibility allows non-player child/nonliving and excludes players",
                MobNeuralSlot.isEligible(new EntityPig(world)) && !MobNeuralSlot.isEligible(owner)
                    && MobNeuralSlot.isEligible(new net.minecraft.entity.item.EntityItem(world)));
            EntityPig child = new EntityPig(world);
            child.setGrowingAge(-24000);
            GameTestChecks.check(
                "K3 child mob is eligible for a neural interface",
                child.isChild() && MobNeuralSlot.isEligible(child));

            // Real custom-slot item serialization and entity NBT reload.
            ItemStack slotStack = neuralWithKinetic(ownerId, "k3-slot-marker");
            GameTestChecks.check(
                "K3 mob slot saves and reloads real neural interface with kinetic module NBT",
                MobNeuralSlot.save(child, slotStack) && MobNeuralSlot.has(child));
            ItemStack reloadedStack = MobNeuralSlot.get(child);
            GameTestChecks.check(
                "K3 reloaded mob slot preserves item, owner and physical module marker",
                reloadedStack != null && reloadedStack.getItem() == ContentRegistry.neuralInterface
                    && reloadedStack.stackSize == 1
                    && ownerId.equals(NeuralNbt.getOwner(reloadedStack))
                    && "k3-slot-marker".equals(
                        NeuralModuleStorage.getStack(reloadedStack, NeuralControlModuleDefinition.ID)
                            .getTagCompound()
                            .getString("marker")));
            NBTTagCompound childNbt = new NBTTagCompound();
            child.writeToNBT(childNbt);
            EntityPig reloadedChild = new EntityPig(world);
            reloadedChild.readFromNBT(childNbt);
            GameTestChecks.check(
                "K3 mob slot persists across entity NBT write/read",
                MobNeuralSlot.has(reloadedChild)
                    && ownerId.equals(NeuralNbt.getOwner(MobNeuralSlot.get(reloadedChild))));
            MobNeuralSlot.clear(child);
            GameTestChecks.check(
                "K3 mob slot clear removes custom entity data without touching equipment",
                !MobNeuralSlot.has(child) && MobNeuralSlot.get(child) == null);
            GameTestChecks.check(
                "K3 mob slot rejects players as hosts",
                !MobNeuralSlot.save(owner, slotStack) && MobNeuralSlot.get(owner) == null);

            // Real survival attach/eject and tamed owner restriction.
            EntityPig attachPig = track(world, tracked, new EntityPig(world), PLATFORM_X, PLATFORM_Y, PLATFORM_Z);
            ItemStack attachStack = neuralWithKinetic(ownerId, "k3-attach-marker");
            attachStack.stackSize = 1;
            boolean attached = MobNeuralHostEvents.tryAttach(owner, attachPig, attachStack);
            GameTestChecks.check(
                "K3 survival attach claims/consumes the interface and stores it in the custom slot",
                attached && attachStack.stackSize == 0
                    && MobNeuralSlot.has(attachPig)
                    && ownerId.equals(NeuralNbt.getOwner(MobNeuralSlot.get(attachPig))));
            boolean ejected = MobNeuralHostEvents.tryEject(owner, attachPig);
            ItemStack ejectedStack = findNeuralStack(owner);
            GameTestChecks.check(
                "K3 eject returns the exact interface and module NBT and clears the slot without duplication",
                ejected && !MobNeuralSlot.has(attachPig)
                    && ejectedStack != null
                    && ownerId.equals(NeuralNbt.getOwner(ejectedStack))
                    && "k3-attach-marker".equals(
                        NeuralModuleStorage.getStack(ejectedStack, NeuralControlModuleDefinition.ID)
                            .getTagCompound()
                            .getString("marker"))
                    && countNeuralStacks(owner) == 1);
            clearInventory(owner);

            EntityWolf wolf = track(world, tracked, new EntityWolf(world), PLATFORM_X + 4, PLATFORM_Y, PLATFORM_Z);
            wolf.setTamed(true);
            wolf.func_152115_b(
                foreign.getUniqueID()
                    .toString());
            ItemStack wolfDenied = neuralWithKinetic(ownerId, "k3-wolf-denied");
            boolean ownerDenied = !MobNeuralHostEvents.tryAttach(owner, wolf, wolfDenied) && !MobNeuralSlot.has(wolf)
                && wolfDenied.stackSize == 1;
            ItemStack wolfAllowed = neuralWithKinetic(foreign.getUniqueID(), "k3-wolf-allowed");
            boolean wolfOwnerAllowed = MobNeuralHostEvents.tryAttach(foreign, wolf, wolfAllowed)
                && MobNeuralSlot.has(wolf)
                && foreign.getUniqueID()
                    .equals(NeuralNbt.getOwner(MobNeuralSlot.get(wolf)));
            GameTestChecks.check(
                "K3 tamed wolf rejects a non-owner and allows its owner to attach",
                ownerDenied && wolfOwnerAllowed);
            MobNeuralSlot.clear(wolf);
            clearInventory(foreign);

            // Child attach/eject and death drops.
            EntityPig childMob = track(world, tracked, child, PLATFORM_X + 6, PLATFORM_Y, PLATFORM_Z);
            ItemStack childStack = neuralWithKinetic(ownerId, "k3-child-marker");
            boolean childAttached = MobNeuralHostEvents.tryAttach(owner, childMob, childStack)
                && MobNeuralSlot.has(childMob);
            boolean childEjected = MobNeuralHostEvents.tryEject(owner, childMob);
            GameTestChecks.check(
                "K3 child mob can attach and eject a neural interface without loss",
                childAttached && childEjected && !MobNeuralSlot.has(childMob) && findNeuralStack(owner) != null);
            clearInventory(owner);

            EntityPig dropPig = track(world, tracked, new EntityPig(world), PLATFORM_X + 8, PLATFORM_Y, PLATFORM_Z);
            ItemStack dropStack = neuralWithKinetic(ownerId, "k3-drop-marker");
            dropStack.stackSize = 1;
            boolean dropAttached = MobNeuralHostEvents.tryAttach(owner, dropPig, dropStack);
            clearInventory(owner);
            ArrayList<EntityItem> drops = new ArrayList<>();
            LivingDropsEvent dropsEvent = new LivingDropsEvent(dropPig, DamageSource.generic, drops, 0, false, 0);
            new MobNeuralHostEvents().onLivingDrops(dropsEvent);
            ItemStack droppedStack = drops.size() == 1 ? drops.get(0)
                .getEntityItem() : null;
            GameTestChecks.check(
                "K3 mob death drops the exact interface stack and clears the slot",
                dropAttached && drops.size() == 1
                    && !MobNeuralSlot.has(dropPig)
                    && droppedStack != null
                    && droppedStack.getItem() == ContentRegistry.neuralInterface
                    && "k3-drop-marker".equals(
                        NeuralModuleStorage.getStack(droppedStack, NeuralControlModuleDefinition.ID)
                            .getTagCompound()
                            .getString("marker")));
            if (!drops.isEmpty()) {
                Entity dropEntity = drops.get(0);
                dropEntity.setDead();
                world.removeEntity(dropEntity);
            }
            dropPig.setDead();
            world.removeEntity(dropPig);

            // Main mob host: activation, module list/kind, actions, terminal auth, config gates and restoration.
            EntityPig mainMob = track(world, tracked, new EntityPig(world), PLATFORM_X, PLATFORM_Y, PLATFORM_Z);
            HostFixture mainHost = activateMobHost(world, owner, mainMob, ownerId, "k3-main-marker");
            GameTestChecks.check(
                "K3 real mob activates a NeuralComputer host with mob capabilities and kinetic module",
                mainHost.host != null && mainHost.computer instanceof NeuralComputer
                    && mainHost.computer.getID() > 0
                    && mainHost.host.isActive()
                    && mainHost.host.getOwnerUuid()
                        .equals(ownerId)
                    && "mob".equals(
                        mainHost.host.getCapabilities()
                            .get("host"))
                    && mainHost.host.hasModule(NeuralControlModuleDefinition.ID)
                    && mainHost.host.listModules()
                        .contains(NeuralControlModuleDefinition.ID)
                    && ComputerCraft.serverComputerRegistry.get(mainHost.computer.getInstanceID())
                        == mainHost.computer);
            GameTestChecks.check(
                "K3 mob host kinetic handle exposes the fixed 19-method surface",
                mainHost.handle != null && mainHost.handle.getMethodNames().length == 54
                    && Arrays.asList(mainHost.handle.getMethodNames())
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
            GameTestChecks.check(
                "K5a mob host use with an empty hand returns false",
                mainHost.handle != null && Boolean.FALSE.equals(callModule(mainHost.handle, "use", 10.0D)));

            if (mainHost.handle != null) {
                ItemStack storedSlot = MobNeuralSlot.get(mainMob);
                String moduleMarkerBefore = NeuralModuleStorage.getStack(storedSlot, NeuralControlModuleDefinition.ID)
                    .getTagCompound()
                    .getString("marker");
                String entityDataBefore = mainMob.getEntityData()
                    .toString();

                mainMob.motionX = 0.0D;
                mainMob.motionY = 0.0D;
                mainMob.motionZ = 0.0D;
                mainMob.fallDistance = 4.0F;
                mainMob.rotationYaw = 0.0F;
                mainMob.rotationPitch = 0.0F;
                mainMob.velocityChanged = false;
                boolean lookOk = Boolean.TRUE.equals(callModule(mainHost.handle, "look", 370.0D, 15.0D));
                GameTestChecks.check(
                    "K3 mob look rotates body/head safely",
                    lookOk && close(mainMob.rotationYaw, 10.0F)
                        && close(mainMob.rotationPitch, 15.0F)
                        && close(mainMob.rotationYawHead, 10.0F));

                boolean launchOk = Boolean.TRUE.equals(callModule(mainHost.handle, "launch", 0.0D, -90.0D, 1.0D));
                GameTestChecks.check(
                    "K3 mob launch applies bounded velocity and clears fall distance",
                    launchOk && close(mainMob.motionY, 0.5D)
                        && mainMob.fallDistance == 0.0F
                        && mainMob.velocityChanged);

                mainMob.motionX = 0.0D;
                mainMob.motionY = 0.25D;
                mainMob.motionZ = 0.0D;
                boolean walkOk = Boolean.TRUE.equals(callModule(mainHost.handle, "walk", 3.0D, 0.0D, 4.0D, 0.5D));
                GameTestChecks.check(
                    "K3 mob walk applies normalized horizontal motion",
                    walkOk && close(mainMob.motionX, 0.3D)
                        && close(mainMob.motionY, 0.25D)
                        && close(mainMob.motionZ, 0.4D));
                boolean swingOk = Boolean.TRUE.equals(callModule(mainHost.handle, "swing"));
                GameTestChecks.check("K3 mob swing succeeds", swingOk);

                // K4: real mob swing attacks the living entity in the look direction; opt-out is animation only.
                mainMob.rotationYaw = 0.0F;
                mainMob.rotationPitch = 0.0F;
                mainMob.setPosition(PLATFORM_X, PLATFORM_Y, PLATFORM_Z);
                EntityPig swingPig = track(
                    world,
                    tracked,
                    new EntityPig(world),
                    PLATFORM_X,
                    PLATFORM_Y,
                    PLATFORM_Z + 2.0D);
                boolean swingHit = Boolean.TRUE.equals(callModule(mainHost.handle, "swing"));
                GameTestChecks.check(
                    "K4 mob swing attacks a living target in the look direction",
                    swingHit && swingPig.getHealth() < 10.0F);
                Config.neuralControlSwingAttackEnabled = false;
                EntityPig swingPigOptOut = track(
                    world,
                    tracked,
                    new EntityPig(world),
                    PLATFORM_X,
                    PLATFORM_Y,
                    PLATFORM_Z + 2.0D);
                boolean swingOptOut = Boolean.TRUE.equals(callModule(mainHost.handle, "swing"));
                GameTestChecks.check(
                    "K4 mob swing opt-out is animation only",
                    swingOptOut && swingPigOptOut.getHealth() == 10.0F);
                Config.neuralControlSwingAttackEnabled = true;

                // K5a: capability-based mob use (food consumption and bow release) plus unsupported/opt-out errors.
                mainMob.setCurrentItemOrArmor(0, new ItemStack(Items.cooked_beef, 2));
                mainMob.setHealth(4.0F);
                boolean mobFoodUse = Boolean.TRUE.equals(callModule(mainHost.handle, "use", 40.0D));
                ItemStack foodAfter = mainMob.getHeldItem();
                GameTestChecks.check(
                    "K5a mob food use consumes one item and heals",
                    mobFoodUse && mainMob.getHealth() > 4.0F && foodAfter != null && foodAfter.stackSize == 1);
                mainMob.setCurrentItemOrArmor(0, new ItemStack(Items.bow));
                int mobArrowsBefore = countEntities(world, EntityArrow.class);
                boolean mobBowUse = Boolean.TRUE.equals(callModule(mainHost.handle, "use", 20.0D));
                int mobArrowsAfter = countEntities(world, EntityArrow.class);
                GameTestChecks
                    .check("K5a mob bow use fires a real arrow", mobBowUse && mobArrowsAfter > mobArrowsBefore);
                mainMob.setCurrentItemOrArmor(0, new ItemStack(Items.stick));
                GameTestChecks.check(
                    "K5a mob use rejects an unsupported held item",
                    luaErrorContains(mainHost.handle, "not supported", "use", 10.0D));
                Config.neuralControlMobUseEnabled = false;
                mainMob.setCurrentItemOrArmor(0, new ItemStack(Items.cooked_beef, 1));
                GameTestChecks.check(
                    "K5a mob use opt-out rejects with a clear disabled error",
                    luaErrorContains(mainHost.handle, "disabled", "use", 10.0D));
                Config.neuralControlMobUseEnabled = true;
                mainMob.setCurrentItemOrArmor(0, null);

                mainMob.setPosition(PLATFORM_X, PLATFORM_Y, PLATFORM_Z);
                mainMob.rotationYaw = 0.0F;
                mainMob.rotationPitch = 0.0F;
                int mobDigX = (int) Math.floor(PLATFORM_X);
                int mobDigY = (int) Math.floor(PLATFORM_Y);
                int mobDigZ = (int) Math.floor(PLATFORM_Z) + 2;
                world.setBlock(mobDigX, mobDigY, mobDigZ, Blocks.tnt, 0, 3);
                mainMob.isSwingInProgress = false;
                boolean mobDig = Boolean.TRUE.equals(callModule(mainHost.handle, "dig", 10.0D));
                GameTestChecks.check(
                    "K5a mob dig breaks a hardness-zero block and starts swing animation",
                    mobDig && world.getBlock(mobDigX, mobDigY, mobDigZ) == Blocks.air && mainMob.isSwingInProgress);
                world.setBlockToAir(mobDigX, mobDigY, mobDigZ);

                // K5b: real-server queries, movement/steering, combat, vitals and capability actions.
                mainMob.setPosition(PLATFORM_X, PLATFORM_Y, PLATFORM_Z);
                mainMob.rotationYaw = 0.0F;
                mainMob.rotationPitch = 0.0F;
                mainMob.motionX = 0.0D;
                mainMob.motionY = 0.0D;
                mainMob.motionZ = 0.0D;
                mainMob.onGround = true;
                Object[] mobHealth = callModuleValues(mainHost.handle, "getHealth");
                Object[] mobPosition = callModuleValues(mainHost.handle, "getPosition");
                Object[] mobLook = callModuleValues(mainHost.handle, "getLook");
                Object[] mobVelocity = callModuleValues(mainHost.handle, "getVelocity");
                GameTestChecks.check(
                    "K5b mob queries return real health, position, look and velocity",
                    Boolean.TRUE.equals(callModule(mainHost.handle, "isAlive")) && mobHealth != null
                        && mobHealth.length == 2
                        && mobPosition != null
                        && mobPosition.length == 3
                        && mobLook != null
                        && mobLook.length == 2
                        && mobVelocity != null
                        && mobVelocity.length == 3
                        && close(((Number) mobPosition[0]).doubleValue(), mainMob.posX)
                        && close(((Number) mobPosition[1]).doubleValue(), mainMob.posY)
                        && close(((Number) mobPosition[2]).doubleValue(), mainMob.posZ));

                boolean mobJumpOk = Boolean.TRUE.equals(callModule(mainHost.handle, "jump"))
                    && mainMob.motionY >= 0.42D;
                mainMob.motionX = 1.0D;
                mainMob.motionZ = 1.0D;
                boolean mobStopOk = Boolean.TRUE.equals(callModule(mainHost.handle, "stop"))
                    && close(mainMob.motionX, 0.0D)
                    && close(mainMob.motionZ, 0.0D);
                boolean mobLookAtOk = Boolean.TRUE.equals(
                    callModule(
                        mainHost.handle,
                        "lookAt",
                        mainMob.posX + 2.0D,
                        mainMob.posY + mainMob.getEyeHeight(),
                        mainMob.posZ))
                    && close(mainMob.rotationYaw, -90.0F);
                boolean mobSneakOk = Boolean.TRUE.equals(callModule(mainHost.handle, "sneak", true))
                    && mainMob.isSneaking();
                boolean mobSprintOk = Boolean.TRUE.equals(callModule(mainHost.handle, "sprint", true))
                    && mainMob.isSprinting();
                boolean restoreMovement = Boolean.TRUE.equals(callModule(mainHost.handle, "enableAI"))
                    && !mainMob.isSneaking()
                    && !mainMob.isSprinting();
                GameTestChecks.check(
                    "K5b mob movement jump/stop/lookAt/sneak/sprint work and enableAI restores states",
                    mobJumpOk && mobStopOk && mobLookAtOk && mobSneakOk && mobSprintOk && restoreMovement);

                EntityPig followPig = track(
                    world,
                    tracked,
                    new EntityPig(world),
                    PLATFORM_X + 3.0D,
                    PLATFORM_Y,
                    PLATFORM_Z);
                boolean mobFollowOk = Boolean.TRUE
                    .equals(callModule(mainHost.handle, "follow", followPig.getEntityId(), 2.0D));
                boolean mobGuardOk = Boolean.TRUE.equals(callModule(mainHost.handle, "guard", 8.0D));
                boolean mobStopFollow = Boolean.TRUE.equals(callModule(mainHost.handle, "stop"));
                GameTestChecks.check(
                    "K5b mob follow/guard/stop actions work on a real mob",
                    mobFollowOk && mobGuardOk && mobStopFollow);

                mainMob.setPosition(PLATFORM_X, PLATFORM_Y, PLATFORM_Z);
                mainMob.rotationYaw = 0.0F;
                mainMob.rotationPitch = 0.0F;
                EntityPig attackPig = track(
                    world,
                    tracked,
                    new EntityPig(world),
                    PLATFORM_X,
                    PLATFORM_Y,
                    PLATFORM_Z + 2.0D);
                boolean mobAttackOk = Boolean.TRUE.equals(
                    callModule(mainHost.handle, "attack", attackPig.getEntityId())) && attackPig.getHealth() < 10.0F;
                Config.neuralControlCombatControlEnabled = false;
                boolean mobCombatDisabled = luaErrorContains(
                    mainHost.handle,
                    "disabled",
                    "attack",
                    attackPig.getEntityId());
                Config.neuralControlCombatControlEnabled = true;
                boolean mobIgniteOk = Boolean.TRUE.equals(callModule(mainHost.handle, "ignite", 2))
                    && mainMob.isBurning();
                boolean mobExtinguishOk = Boolean.TRUE.equals(callModule(mainHost.handle, "extinguish"))
                    && !mainMob.isBurning();
                GameTestChecks.check(
                    "K5b mob attack/ignite/extinguish and combat opt-out work",
                    mobAttackOk && mobCombatDisabled && mobIgniteOk && mobExtinguishOk);

                float vitalsBefore = mainMob.getHealth();
                boolean mobDamageOk = Boolean.TRUE.equals(callModule(mainHost.handle, "damage", 2.0D))
                    && mainMob.getHealth() < vitalsBefore;
                boolean mobHealOk = Boolean.TRUE.equals(callModule(mainHost.handle, "heal", 2.0D))
                    && close(mainMob.getHealth(), vitalsBefore);
                Config.neuralControlVitalsEnabled = false;
                boolean mobVitalsDisabled = luaErrorContains(mainHost.handle, "disabled", "damage", 1.0D);
                Config.neuralControlVitalsEnabled = true;
                GameTestChecks.check(
                    "K5b mob vitals damage/heal and opt-out work",
                    mobDamageOk && mobHealOk && mobVitalsDisabled);

                boolean mobBabyOk = Boolean.TRUE.equals(callModule(mainHost.handle, "setBaby", true))
                    && mainMob.isChild();
                boolean mobGrowOk = Boolean.TRUE.equals(callModule(mainHost.handle, "grow")) && !mainMob.isChild();
                boolean mobLoveOk = Boolean.TRUE.equals(callModule(mainHost.handle, "love"))
                    && ((EntityAnimal) mainMob).isInLove();
                boolean mobEndLoveOk = Boolean.TRUE.equals(callModule(mainHost.handle, "endLove"))
                    && !((EntityAnimal) mainMob).isInLove();
                boolean mobPersistentOk = Boolean.TRUE.equals(callModule(mainHost.handle, "setPersistent", true))
                    && mainMob.isNoDespawnRequired();
                boolean mobNonPersistentOk = Boolean.TRUE.equals(callModule(mainHost.handle, "setPersistent", false))
                    && !mainMob.isNoDespawnRequired();
                Config.neuralControlCapabilitiesEnabled = false;
                boolean mobCapabilitiesDisabled = luaErrorContains(mainHost.handle, "disabled", "setPersistent", true);
                Config.neuralControlCapabilitiesEnabled = true;
                Config.neuralControlMovementControlEnabled = false;
                boolean mobMovementDisabled = luaErrorContains(mainHost.handle, "disabled", "stop");
                Config.neuralControlMovementControlEnabled = true;
                GameTestChecks.check(
                    "K5b mob capabilities and opt-out gates work on a real mob",
                    mobBabyOk && mobGrowOk
                        && mobLoveOk
                        && mobEndLoveOk
                        && mobPersistentOk
                        && mobNonPersistentOk
                        && mobCapabilitiesDisabled
                        && mobMovementDisabled);

                EntityLookHelperRef lookRef = captureLookHelper(mainMob);
                int tasksBefore = mainMob.tasks.taskEntries.size();
                boolean aiBefore = Boolean.TRUE.equals(callModule(mainHost.handle, "isAIEnabled"));
                boolean disabled = Boolean.TRUE.equals(callModule(mainHost.handle, "disableAI"));
                boolean disableState = disabled && mainMob.tasks.taskEntries.size() == tasksBefore + 1
                    && lookRef.changed(mainMob);
                boolean aiWhileDisabled = Boolean.TRUE.equals(callModule(mainHost.handle, "isAIEnabled"));
                boolean enabled = Boolean.TRUE.equals(callModule(mainHost.handle, "enableAI"));
                boolean aiAfter = Boolean.TRUE.equals(callModule(mainHost.handle, "isAIEnabled"));
                GameTestChecks.check(
                    "K3 mob disableAI/enableAI transiently suspend and restore tasks and look helper",
                    disableState && enabled
                        && mainMob.tasks.taskEntries.size() == tasksBefore
                        && lookRef.restored(mainMob));
                GameTestChecks.check(
                    "K5b isAIEnabled reflects real disableAI/enableAI state",
                    aiBefore && !aiWhileDisabled && aiAfter);

                boolean walkingBefore = Boolean.FALSE.equals(callModule(mainHost.handle, "isWalking"));

                // Default-off config gates reject without state changes.
                boolean gatesOff = expectsLua(mainHost.handle, "teleport", 1.0D, 0.0D, 1.0D)
                    && expectsLua(mainHost.handle, "setTurnAngle", 30.0D)
                    && expectsLua(mainHost.handle, "toggleJumping")
                    && expectsLua(mainHost.handle, "setTarget", 2.0D, 0.0D, 0.0D)
                    && expectsLua(mainHost.handle, "setAttackTarget", 2.0D, 0.0D, 0.0D)
                    && expectsLua(mainHost.handle, "setMovementTarget", 2.0D, 0.0D, 0.0D);
                GameTestChecks.check("K3 advanced kinetic actions default off and reject via config gates", gatesOff);

                Config.neuralControlTeleportEnabled = true;
                mainMob.setPosition(PLATFORM_X, PLATFORM_Y, PLATFORM_Z);
                boolean teleportOk = Boolean.TRUE.equals(callModule(mainHost.handle, "teleport", 1.0D, 0.0D, 1.0D));
                GameTestChecks.check(
                    "K3 config-gated mob teleport moves by bounded offsets",
                    teleportOk && close(mainMob.posX, PLATFORM_X + 1.0D)
                        && close(mainMob.posY, PLATFORM_Y)
                        && close(mainMob.posZ, PLATFORM_Z + 1.0D));

                EntityPig targetPig = track(
                    world,
                    tracked,
                    new EntityPig(world),
                    mainMob.posX + 2.0D,
                    PLATFORM_Y,
                    mainMob.posZ);
                Config.neuralControlTargetingEnabled = true;
                boolean turnOk = Boolean.TRUE.equals(callModule(mainHost.handle, "setTurnAngle", 90.0D));
                boolean jumpOn = Boolean.TRUE.equals(callModule(mainHost.handle, "toggleJumping"))
                    && isJumping(mainMob);
                boolean targetOk = Boolean.TRUE.equals(callModule(mainHost.handle, "setTarget", 2.0D, 0.0D, 0.0D))
                    && mainMob.getAttackTarget() == targetPig;
                boolean attackOk = Boolean.TRUE.equals(callModule(mainHost.handle, "setAttackTarget", 2.0D, 0.0D, 0.0D))
                    && mainMob.getAttackTarget() == targetPig;
                mainMob.onGround = true;
                boolean moveOk = Boolean.TRUE
                    .equals(callModule(mainHost.handle, "setMovementTarget", 0.0D, 0.0D, 2.0D));
                boolean walkingAfter = Boolean.TRUE.equals(callModule(mainHost.handle, "isWalking"));
                GameTestChecks.check(
                    "K3 config-gated setTurnAngle/toggleJumping/target/attack/movement work on a mob",
                    turnOk && close(mainMob.rotationYaw, 90.0F)
                        && jumpOn
                        && targetOk
                        && attackOk
                        && moveOk
                        && walkingBefore
                        && walkingAfter);

                boolean enableRestores = Boolean.TRUE.equals(callModule(mainHost.handle, "enableAI"));
                GameTestChecks.check(
                    "K3 enableAI restores target, navigation and jumping overrides",
                    enableRestores && mainMob.getAttackTarget() == null
                        && !isJumping(mainMob)
                        && mainMob.getNavigator()
                            .noPath());

                GameTestChecks.check(
                    "K3 mob kinetic actions preserve item module NBT and entity custom data",
                    moduleMarkerBefore.equals(
                        NeuralModuleStorage.getStack(MobNeuralSlot.get(mainMob), NeuralControlModuleDefinition.ID)
                            .getTagCompound()
                            .getString("marker"))
                        && entityDataBefore.equals(
                            mainMob.getEntityData()
                                .toString()));

                // Connector terminal open/container/packet auth with real host.
                owner.setPosition(PLATFORM_X, PLATFORM_Y, PLATFORM_Z);
                foreign.setPosition(PLATFORM_X, PLATFORM_Y, PLATFORM_Z);
                ItemStack connector = new ItemStack(ContentRegistry.neuralDebugConnector);
                owner.inventory.mainInventory[0] = connector;
                owner.inventory.currentItem = 0;
                boolean opened = NeuralMobTerminalService.openTerminal(owner, mainMob);
                ContainerMobNeuralComputer container = NeuralMobTerminalService.createServerContainer(
                    owner,
                    mainHost.computer.getInstanceID(),
                    mainHost.computer.getID(),
                    mainMob.getEntityId());
                FuzziGuiHandler handler = new FuzziGuiHandler();
                Object gui = handler.getServerGuiElement(
                    NeuralMobTerminalService.GUI_ID,
                    owner,
                    world,
                    mainHost.computer.getInstanceID(),
                    mainHost.computer.getID(),
                    mainMob.getEntityId());
                boolean packetAuth = NeuralMobTerminalService.isAuthorizedPacketSender(owner, mainHost.computer)
                    && NeuralHostManager.isAuthorizedPacketSender(mainHost.computer, owner)
                    && !NeuralHostManager.isAuthorizedPacketSender(mainHost.computer, foreign);
                GameTestChecks.check(
                    "K3 held debug connector opens owner terminal and routes GUI 53 container with session auth",
                    opened && container != null
                        && container.canInteractWith(owner)
                        && gui instanceof ContainerMobNeuralComputer
                        && NeuralMobTerminalService.GUI_ID == 53
                        && packetAuth);
                owner.inventory.mainInventory[0] = null;
                GameTestChecks.check(
                    "K3 removing the held connector closes the terminal container session",
                    container != null && !container.canInteractWith(owner)
                        && !NeuralMobTerminalService.isAuthorizedPacketSender(owner, mainHost.computer));

                // The debug connector is an opt-in debugging feature; disabling it denies opening and closes live
                // sessions.
                owner.inventory.mainInventory[0] = connector;
                owner.inventory.currentItem = 0;
                boolean reopenedForGate = NeuralMobTerminalService.openTerminal(owner, mainMob);
                ContainerMobNeuralComputer gatedContainer = NeuralMobTerminalService.createServerContainer(
                    owner,
                    mainHost.computer.getInstanceID(),
                    mainHost.computer.getID(),
                    mainMob.getEntityId());
                boolean gateLive = reopenedForGate && gatedContainer != null
                    && gatedContainer.canInteractWith(owner)
                    && NeuralMobTerminalService.isConnectorEnabled()
                    && NeuralMobTerminalService.isConnectorHeld(owner);
                Config.neuralDebugConnectorEnabled = false;
                boolean gateDenied = !NeuralMobTerminalService.isConnectorEnabled()
                    && !NeuralMobTerminalService.isConnectorHeld(owner)
                    && !NeuralMobTerminalService.openTerminal(owner, mainMob)
                    && !NeuralMobTerminalService.isViewing(owner, mainHost.computer)
                    && gatedContainer != null
                    && !gatedContainer.canInteractWith(owner)
                    && !NeuralMobTerminalService.isAuthorizedPacketSender(owner, mainHost.computer);
                Config.neuralDebugConnectorEnabled = true;
                owner.inventory.mainInventory[0] = null;
                GameTestChecks.check(
                    "K3 debug connector opt-in gate denies opening and closes live connector sessions",
                    gateLive && gateDenied);

                // Config disable invalidates module and restores transient runtime state.
                boolean disableAgain = Boolean.TRUE.equals(callModule(mainHost.handle, "disableAI"));
                boolean jumpOverride = Boolean.TRUE.equals(callModule(mainHost.handle, "toggleJumping"));
                Config.neuralControlEnabled = false;
                NeuralHostManager.scanMobs(Collections.singletonList(mainMob), Collections.singletonList(owner));
                GameTestChecks.check(
                    "K3 kinetic config disable invalidates mob handle and restores AI/jump state",
                    disableAgain && jumpOverride
                        && mainHost.host != null
                        && !mainHost.host.hasModule(NeuralControlModuleDefinition.ID)
                        && throwsLua(mainHost.handle, "look", 0.0D, 0.0D)
                        && mainMob.tasks.taskEntries.size() == tasksBefore
                        && lookRef.restored(mainMob)
                        && !isJumping(mainMob));

                // Re-enable and test source removal restoration on a fresh handle.
                Config.neuralControlEnabled = true;
                Config.neuralControlTargetingEnabled = true;
                NeuralHostManager.scanMobs(Collections.singletonList(mainMob), Collections.singletonList(owner));
                ILuaObject freshHandle = mainHost.host == null ? null
                    : mainHost.host.getModule(NeuralControlModuleDefinition.ID, computerAccess(mainHost.computer));
                boolean freshDisable = freshHandle != null && Boolean.TRUE.equals(callModule(freshHandle, "disableAI"));
                boolean freshJump = freshHandle != null
                    && Boolean.TRUE.equals(callModule(freshHandle, "toggleJumping"));
                NeuralHostManager.setPlayerSourceForTest(Collections::emptyList);
                NeuralHostManager.scanMobs(Collections.singletonList(mainMob), Collections.<EntityPlayerMP>emptyList());
                GameTestChecks.check(
                    "K3 owner source removal deactivates mob host and restores transient overrides",
                    freshDisable && freshJump
                        && !NeuralHostManager.hasActiveMobHost(mainMob.getUniqueID())
                        && lookRef.restored(mainMob)
                        && !isJumping(mainMob));
                NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(owner));
                NeuralHostManager.scanMobs(Collections.singletonList(mainMob), Collections.singletonList(owner));
                GameTestChecks.check(
                    "K3 mob host reactivates after owner source returns",
                    NeuralHostManager.hasActiveMobHost(mainMob.getUniqueID())
                        && NeuralModuleStorage.hasModule(MobNeuralSlot.get(mainMob), NeuralControlModuleDefinition.ID));
            }

            // K5b lethal self-damage follows normal death and interface drop lifecycle.
            EntityPig lethalPig = track(
                world,
                tracked,
                new EntityPig(world),
                PLATFORM_X + 10.0D,
                PLATFORM_Y,
                PLATFORM_Z + 10.0D);
            HostFixture lethalHost = activateMobHost(world, owner, lethalPig, ownerId, "k5b-lethal-marker");
            boolean lethalDamage = lethalHost.handle != null
                && Boolean.TRUE.equals(callModule(lethalHost.handle, "damage", 20.0D));
            GameTestChecks.check(
                "K5b lethal mob damage follows normal death and interface drop lifecycle",
                lethalDamage && !lethalPig.isEntityAlive()
                    && !MobNeuralSlot.has(lethalPig)
                    && findDroppedNeuralStack(world, lethalPig) != null);

            // K5b sheep shear capability sets sheared state and drops wool once.
            EntitySheep sheep = new EntitySheep(world);
            sheep.setPosition(PLATFORM_X - 10.0D, PLATFORM_Y, PLATFORM_Z + 10.0D);
            world.spawnEntityInWorld(sheep);
            tracked.add(sheep);
            HostFixture sheepHost = activateMobHost(world, owner, sheep, ownerId, "k5b-sheep-marker");
            boolean sheepSheared = sheepHost.handle != null
                && Boolean.TRUE.equals(callModule(sheepHost.handle, "shear"))
                && sheep.getSheared();
            boolean sheepSecond = sheepHost.handle != null
                && Boolean.FALSE.equals(callModule(sheepHost.handle, "shear"));
            GameTestChecks.check(
                "K5b sheep shear capability sets sheared state and drops wool",
                sheepSheared && sheepSecond && findWoolDrop(world, sheep));

            // Config-gated creeper explode detaches and drops the interface.
            MobNeuralSlot.clear(mainMob);
            mainMob.setDead();
            world.removeEntity(mainMob);
            Config.neuralControlTargetingEnabled = false;
            Config.neuralControlTeleportEnabled = false;
            Config.neuralControlExplodeEnabled = false;
            EntityCreeper creeper = track(
                world,
                tracked,
                new EntityCreeper(world),
                PLATFORM_X + 4,
                PLATFORM_Y,
                PLATFORM_Z + 4);
            HostFixture creeperHost = activateMobHost(world, owner, creeper, ownerId, "k3-creeper-marker");
            boolean creeperPowered = creeperHost.handle != null
                && Boolean.TRUE.equals(callModule(creeperHost.handle, "setPowered", true))
                && creeper.getPowered();
            boolean creeperUnpowered = creeperHost.handle != null
                && Boolean.TRUE.equals(callModule(creeperHost.handle, "setPowered", false))
                && !creeper.getPowered();
            GameTestChecks.check(
                "K5b creeper setPowered capability toggles real powered state",
                creeperPowered && creeperUnpowered);
            boolean explodeDisabled = creeperHost.handle != null && expectsLua(creeperHost.handle, "explode");
            Config.neuralControlExplodeEnabled = true;
            String oldMobGriefing = world.getGameRules()
                .getGameRuleStringValue("mobGriefing");
            boolean explodeOk = false;
            if (creeperHost.handle != null) {
                try {
                    world.getGameRules()
                        .setOrCreateGameRule("mobGriefing", "false");
                    explodeOk = Boolean.TRUE.equals(callModule(creeperHost.handle, "explode"));
                } finally {
                    world.getGameRules()
                        .setOrCreateGameRule("mobGriefing", oldMobGriefing);
                }
            }
            ItemStack explodeDrop = findDroppedNeuralStack(world, creeper);
            GameTestChecks.check(
                "K3 config-gated creeper explode detaches and drops the exact interface stack",
                explodeDisabled && explodeOk
                    && creeper.isDead
                    && !MobNeuralSlot.has(creeper)
                    && !NeuralHostManager.hasActiveMobHost(creeper.getUniqueID())
                    && explodeDrop != null
                    && ownerId.equals(NeuralNbt.getOwner(explodeDrop))
                    && "k3-creeper-marker".equals(
                        NeuralModuleStorage.getStack(explodeDrop, NeuralControlModuleDefinition.ID)
                            .getTagCompound()
                            .getString("marker"))
                    && !NeuralNbt.hasInstanceId(explodeDrop)
                    && !NeuralNbt.hasSessionId(explodeDrop));
            clearInventory(owner);

            // Config-gated skeleton shoot.
            Config.neuralControlExplodeEnabled = false;
            Config.neuralControlShootEnabled = false;
            EntitySkeleton skeleton = track(
                world,
                tracked,
                new EntitySkeleton(world),
                PLATFORM_X - 4,
                PLATFORM_Y,
                PLATFORM_Z + 2);
            HostFixture skeletonHost = activateMobHost(world, owner, skeleton, ownerId, "k3-skeleton-marker");
            boolean shootDisabled = skeletonHost.handle != null && expectsLua(skeletonHost.handle, "shoot", 0.5D);
            Config.neuralControlShootEnabled = true;
            int arrowsBefore = countEntities(world, EntityArrow.class);
            boolean shootOk = skeletonHost.handle != null
                && Boolean.TRUE.equals(callModule(skeletonHost.handle, "shoot", 0.5D));
            int arrowsAfter = countEntities(world, EntityArrow.class);
            GameTestChecks.check(
                "K3 config-gated skeleton shoot spawns a projectile only when enabled",
                shootDisabled && shootOk && arrowsAfter > arrowsBefore);

            // Config-gated minecart propel.
            Config.neuralControlShootEnabled = false;
            Config.neuralControlPropelEnabled = false;
            EntityMinecartEmpty cart = track(
                world,
                tracked,
                new EntityMinecartEmpty(world),
                PLATFORM_X + 2,
                PLATFORM_Y,
                PLATFORM_Z - 4);
            cart.rotationYaw = 0.0F;
            HostFixture cartHost = activateMobHost(world, owner, cart, ownerId, "k3-cart-marker");
            boolean propelDisabled = cartHost.handle != null && expectsLua(cartHost.handle, "propel", 1.0D);
            Config.neuralControlPropelEnabled = true;
            cart.motionX = 0.0D;
            cart.motionY = 0.0D;
            cart.motionZ = 0.0D;
            boolean propelOk = cartHost.handle != null
                && Boolean.TRUE.equals(callModule(cartHost.handle, "propel", 2.0D));
            GameTestChecks.check(
                "K3 config-gated minecart propel applies scaled motion only when enabled",
                propelDisabled && propelOk && close(cart.motionZ, 0.2D) && cart.velocityChanged);

            // Duplicate identity protection on real attached mobs.
            EntityPig dupPig = track(world, tracked, new EntityPig(world), PLATFORM_X - 6, PLATFORM_Y, PLATFORM_Z - 4);
            HostFixture dupHost = activateMobHost(world, owner, dupPig, ownerId, "k3-dup-marker");
            ItemStack dupLive = MobNeuralSlot.get(dupPig);
            if (dupLive != null && dupHost.host != null) {
                owner.inventory.mainInventory[0] = dupLive.copy();
                owner.inventory.mainInventory[1] = dupLive.copy();
                NeuralHostManager.scanMobs(Collections.singletonList(dupPig), Collections.singletonList(owner));
                GameTestChecks.check(
                    "K3 duplicate interface copies deactivate the live mob host",
                    !NeuralHostManager.hasActiveMobHost(dupPig.getUniqueID()) && !dupHost.host.isActive());
                clearInventory(owner);
                NeuralHostManager.scanMobs(Collections.singletonList(dupPig), Collections.singletonList(owner));
                GameTestChecks.check(
                    "K3 removing duplicate copies reactivates the mob host without item loss",
                    NeuralHostManager.hasActiveMobHost(dupPig.getUniqueID()) && MobNeuralSlot.has(dupPig));
            }
        } catch (Exception e) {
            System.out.println(GameTestMod.PREFIX + " FAIL K3 mob host checks threw " + e);
            GameTestChecks.check("K3 mob host checks complete without exception", false);
        } finally {
            NeuralHostManager.resetForTest();
            NeuralMobTerminalService.reset();
            clearInventory(owner);
            clearInventory(foreign);
            owner.capabilities.isCreativeMode = previousOwnerCreative;
            foreign.capabilities.isCreativeMode = previousForeignCreative;
            restoreInventory(owner, previousOwnerMain, previousOwnerCurrent);
            restoreInventory(foreign, previousForeignMain, previousForeignCurrent);
            for (Entity entity : tracked) {
                if (entity != null) {
                    MobNeuralSlot.clear(entity);
                    if (!entity.isDead) {
                        entity.setDead();
                    }
                    world.removeEntity(entity);
                }
            }
            removeLocalEntities(world, tracked);
            clearPlatform(world);
            if (controlDefinitionAdded && NeuralModuleRegistry.contains(NeuralControlModuleDefinition.ID)) {
                NeuralModuleRegistry.unregister(NeuralControlModuleDefinition.ID);
            }
            if (controlAdapterAdded && AdapterRegistry.isRegistered(NeuralControlModuleAdapter.SOURCE_ID)) {
                AdapterRegistry.unregister(NeuralControlModuleAdapter.SOURCE_ID);
            }
            Config.coreEnabled = oldCore;
            Config.adaptersEnabled = oldAdapters;
            Config.neuralEnabled = oldNeural;
            Config.neuralDebugConnectorEnabled = oldDebugConnector;
            Config.docsEnabled = oldDocs;
            Config.neuralControlEnabled = oldKineticEnabled;
            Config.neuralControlMaxActionsPerSecond = oldMaxActions;
            Config.neuralControlActionCooldownTicks = oldCooldown;
            Config.neuralControlLookMaxPitch = oldLookPitch;
            Config.neuralControlLaunchMaxPower = oldLaunchPower;
            Config.neuralControlWalkRange = oldWalkRange;
            Config.neuralControlWalkMaxSpeed = oldWalkSpeed;
            Config.neuralControlUseMaxDuration = oldUseDuration;
            Config.neuralControlTeleportEnabled = oldTeleportEnabled;
            Config.neuralControlTeleportRange = oldTeleportRange;
            Config.neuralControlExplodeEnabled = oldExplodeEnabled;
            Config.neuralControlShootEnabled = oldShootEnabled;
            Config.neuralControlShootMaxPotency = oldShootMax;
            Config.neuralControlPropelEnabled = oldPropelEnabled;
            Config.neuralControlPropelMax = oldPropelMax;
            Config.neuralControlTargetingEnabled = oldTargetingEnabled;
            Config.neuralControlTargetRange = oldTargetRange;
            Config.neuralControlSwingAttackEnabled = oldSwingAttackEnabled;
            Config.neuralControlUseWorldInteractionEnabled = oldUseWorldInteractionEnabled;
            Config.neuralControlDiggingEnabled = oldDiggingEnabled;
            Config.neuralControlDigMaxDuration = oldDigMaxDuration;
            Config.neuralControlMobUseEnabled = oldMobUseEnabled;
            Config.neuralControlMovementControlEnabled = oldMovementEnabled;
            Config.neuralControlCombatControlEnabled = oldCombatEnabled;
            Config.neuralControlCapabilitiesEnabled = oldCapabilitiesEnabled;
            Config.neuralControlVitalsEnabled = oldVitalsEnabled;
            Config.neuralControlVitalsMaxAmount = oldVitalsMax;
            Config.neuralControlFollowMaxDistance = oldFollowMax;
            Config.neuralControlGuardMaxRadius = oldGuardMax;
            Config.neuralMaxModules = oldMaxModules;
            Config.neuralMaxModuleDataBytes = oldMaxDataBytes;
            Config.neuralModuleAllowlist = oldAllowlist;
            Config.neuralModuleDenylist = oldDenylist;
        }
    }

    private static HostFixture activateMobHost(WorldServer world, EntityPlayerMP owner, Entity mob, UUID ownerId,
        String marker) {
        NeuralHostManager.resetForTest();
        NeuralMobTerminalService.reset();
        ItemStack stack = neuralWithKinetic(ownerId, marker);
        if (!MobNeuralSlot.save(mob, stack)) {
            return new HostFixture(null, null, null);
        }
        NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(owner));
        NeuralHostManager.setMobSourceForTest(() -> Collections.singletonList(mob));
        NeuralHostManager.scanMobs(Collections.singletonList(mob), Collections.singletonList(owner));
        MobNeuralHost host = NeuralHostManager.getActiveMobHost(mob);
        NeuralComputer computer = NeuralHostManager.getActiveMobComputer(mob);
        ILuaObject handle = host == null || computer == null ? null
            : host.getModule(NeuralControlModuleDefinition.ID, computerAccess(computer));
        return new HostFixture(host, computer, handle);
    }

    private static ItemStack neuralWithKinetic(UUID ownerId, String marker) {
        ItemStack stack = new ItemStack(ContentRegistry.neuralInterface);
        NeuralNbt.setOwner(stack, ownerId);
        NeuralNbt.setOwnerName(stack, "K3MobHostOwner");
        ItemStack augment = new ItemStack(ContentRegistry.neuralControlChip);
        if (marker != null) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setString("marker", marker);
            augment.setTagCompound(tag);
        }
        if (!NeuralModuleStorage.install(stack, NeuralControlModuleDefinition.ID, augment, null)) {
            return stack;
        }
        return stack;
    }

    private static EntityPig track(WorldServer world, List<Entity> tracked, EntityPig entity, double x, double y,
        double z) {
        entity.setPosition(x, y, z);
        world.spawnEntityInWorld(entity);
        tracked.add(entity);
        return entity;
    }

    private static EntityMinecartEmpty track(WorldServer world, List<Entity> tracked, EntityMinecartEmpty entity,
        double x, double y, double z) {
        entity.setPosition(x, y, z);
        world.spawnEntityInWorld(entity);
        tracked.add(entity);
        return entity;
    }

    private static EntitySkeleton track(WorldServer world, List<Entity> tracked, EntitySkeleton entity, double x,
        double y, double z) {
        entity.setPosition(x, y, z);
        world.spawnEntityInWorld(entity);
        tracked.add(entity);
        return entity;
    }

    private static EntityCreeper track(WorldServer world, List<Entity> tracked, EntityCreeper entity, double x,
        double y, double z) {
        entity.setPosition(x, y, z);
        world.spawnEntityInWorld(entity);
        tracked.add(entity);
        return entity;
    }

    private static EntityWolf track(WorldServer world, List<Entity> tracked, EntityWolf entity, double x, double y,
        double z) {
        entity.setPosition(x, y, z);
        world.spawnEntityInWorld(entity);
        tracked.add(entity);
        return entity;
    }

    private static void buildPlatform(WorldServer world) {
        // Hodgepodge's pathfinding mixin returns no path unless every chunk in the search box around the
        // pathing entity (path search range + 8 blocks) is loaded. Preload a margin around the platform so
        // mob navigation checks do not depend on whether worldgen or an earlier test loaded those chunks.
        int chunkMargin = 32;
        for (int x = FLOOR_MIN - chunkMargin; x <= FLOOR_MAX + chunkMargin; x += 16) {
            for (int z = FLOOR_MIN - chunkMargin; z <= FLOOR_MAX + chunkMargin; z += 16) {
                world.getChunkFromBlockCoords(x, z);
            }
        }
        for (int x = FLOOR_MIN; x <= FLOOR_MAX; x++) {
            for (int z = FLOOR_MIN; z <= FLOOR_MAX; z++) {
                world.getChunkFromBlockCoords(x, z);
                world.setBlock(x, FLOOR_Y, z, Blocks.stone);
                for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 3; y++) {
                    world.setBlockToAir(x, y, z);
                }
            }
        }
    }

    private static void clearPlatform(WorldServer world) {
        for (int x = FLOOR_MIN; x <= FLOOR_MAX; x++) {
            for (int z = FLOOR_MIN; z <= FLOOR_MAX; z++) {
                world.setBlockToAir(x, FLOOR_Y, z);
            }
        }
    }

    private static void removeLocalEntities(WorldServer world, List<Entity> tracked) {
        AxisAlignedBB box = AxisAlignedBB
            .getBoundingBox(FLOOR_MIN, FLOOR_Y, FLOOR_MIN, FLOOR_MAX + 1, FLOOR_Y + 6, FLOOR_MAX + 1);
        List<?> entities = world.getEntitiesWithinAABB(Entity.class, box);
        for (Object object : entities) {
            if (!(object instanceof Entity)) {
                continue;
            }
            Entity entity = (Entity) object;
            if (entity instanceof EntityPlayerMP) {
                continue;
            }
            MobNeuralSlot.clear(entity);
            if (!entity.isDead) {
                entity.setDead();
            }
            world.removeEntity(entity);
        }
    }

    private static ItemStack findNeuralStack(EntityPlayerMP player) {
        if (player == null || player.inventory == null || player.inventory.mainInventory == null) {
            return null;
        }
        for (ItemStack stack : player.inventory.mainInventory) {
            if (stack != null && stack.getItem() == ContentRegistry.neuralInterface) {
                return stack;
            }
        }
        return null;
    }

    private static int countNeuralStacks(EntityPlayerMP player) {
        int count = 0;
        if (player == null || player.inventory == null || player.inventory.mainInventory == null) {
            return 0;
        }
        for (ItemStack stack : player.inventory.mainInventory) {
            if (stack != null && stack.getItem() == ContentRegistry.neuralInterface) {
                count += stack.stackSize;
            }
        }
        return count;
    }

    private static boolean findWoolDrop(WorldServer world, Entity center) {
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(
            center.posX - 4.0D,
            center.posY - 4.0D,
            center.posZ - 4.0D,
            center.posX + 4.0D,
            center.posY + 4.0D,
            center.posZ + 4.0D);
        List<?> entities = world.getEntitiesWithinAABB(EntityItem.class, box);
        int woolId = Blocks.wool == null ? -1 : Item.getIdFromItem(Item.getItemFromBlock(Blocks.wool));
        for (Object object : entities) {
            EntityItem item = (EntityItem) object;
            ItemStack stack = item.getEntityItem();
            if (stack != null && stack.getItem() != null && Item.getIdFromItem(stack.getItem()) == woolId) {
                return true;
            }
        }
        return false;
    }

    private static ItemStack findDroppedNeuralStack(WorldServer world, Entity center) {
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(
            center.posX - 4.0D,
            center.posY - 4.0D,
            center.posZ - 4.0D,
            center.posX + 4.0D,
            center.posY + 4.0D,
            center.posZ + 4.0D);
        List<?> entities = world.getEntitiesWithinAABB(EntityItem.class, box);
        for (Object object : entities) {
            EntityItem item = (EntityItem) object;
            ItemStack stack = item.getEntityItem();
            if (stack != null && stack.getItem() == ContentRegistry.neuralInterface) {
                return stack;
            }
        }
        return null;
    }

    private static int countEntities(WorldServer world, Class<?> type) {
        int count = 0;
        for (Object object : world.loadedEntityList) {
            if (type.isInstance(object)) {
                count++;
            }
        }
        return count;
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

    private static IComputerAccess computerAccess(NeuralComputer computer) {
        return new StubComputerAccess(computer == null ? 2026 : computer.getID());
    }

    private static EntityLookHelperRef captureLookHelper(EntityLiving entity) {
        return new EntityLookHelperRef(entity.getLookHelper());
    }

    private static boolean isJumping(EntityLivingBase entity) {
        try {
            Field field = EntityLivingBase.class.getDeclaredField("isJumping");
            field.setAccessible(true);
            return field.getBoolean(entity);
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    private static void setJumping(EntityLivingBase entity, boolean jumping) {
        entity.setJumping(jumping);
    }

    private static boolean close(double actual, double expected) {
        return Math.abs(actual - expected) < 0.0001D;
    }

    private static Object[] callModuleValues(ILuaObject object, String method, Object... args) throws Exception {
        int index = Arrays.asList(object.getMethodNames())
            .indexOf(method);
        if (index < 0) {
            throw new IllegalArgumentException("Missing method " + method);
        }
        Object result = object.callMethodResult(SYNC_CONTEXT, index, args);
        if (result instanceof MethodResult) {
            MethodResult methodResult = (MethodResult) result;
            if (!methodResult.isImmediate()) {
                throw new IllegalStateException("Expected an immediate MethodResult in a synchronous check");
            }
            return methodResult.getResults();
        }
        if (result instanceof Object[]) {
            return (Object[]) result;
        }
        return new Object[] { result };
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

    private static boolean expectsLua(ILuaObject object, String method, Object... args) {
        return throwsLua(object, method, args);
    }

    private static String luaError(ILuaObject object, String method, Object... args) {
        try {
            callModule(object, method, args);
            return null;
        } catch (LuaException e) {
            return e.getMessage() == null ? "" : e.getMessage();
        } catch (Exception e) {
            return "unexpected: " + e;
        }
    }

    private static boolean luaErrorContains(ILuaObject object, String fragment, String method, Object... args) {
        String error = luaError(object, method, args);
        return error != null && error.contains(fragment);
    }

    private static final class HostFixture {

        private final MobNeuralHost host;
        private final NeuralComputer computer;
        private final ILuaObject handle;

        private HostFixture(MobNeuralHost host, NeuralComputer computer, ILuaObject handle) {
            this.host = host;
            this.computer = computer;
            this.handle = handle;
        }
    }

    private static final class EntityLookHelperRef {

        private final net.minecraft.entity.ai.EntityLookHelper original;

        private EntityLookHelperRef(net.minecraft.entity.ai.EntityLookHelper original) {
            this.original = original;
        }

        private boolean changed(EntityLiving entity) {
            return entity.getLookHelper() != original;
        }

        private boolean restored(EntityLiving entity) {
            return entity.getLookHelper() == original;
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
            return "k3-mob-host-test";
        }
    }
}
