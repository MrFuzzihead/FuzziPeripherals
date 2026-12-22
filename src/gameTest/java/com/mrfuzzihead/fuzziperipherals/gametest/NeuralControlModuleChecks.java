package com.mrfuzzihead.fuzziperipherals.gametest;

import java.util.Arrays;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.neural.BaublesNeuralCompat;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralComputer;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralComputerApi;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralControlModuleAdapter;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralControlModuleDefinition;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralHostManager;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralModuleContext;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralModuleDefinition;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralModuleItems;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralModuleRegistry;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralModuleStorage;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralNbt;
import com.mrfuzzihead.fuzziperipherals.content.neural.PlayerNeuralHost;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.filesystem.IMount;
import dan200.computercraft.api.filesystem.IWritableMount;
import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.lua.ILuaTask;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.permissions.ITurtlePermissionProvider;

/**
 * K1 server-thread checks for the built-in player-host kinetic neural module. Exercises a real worn Baubles neural
 * item, real NeuralComputer and FakePlayer, production NeuralControlModuleDefinition/Adapter registration, typed Lua
 * handle discovery and actions through synchronous main-thread stubs, authorization/config/lifecycle cleanup,
 * invalid argument rejection and bounded action budget/cooldown behavior.
 */
final class NeuralControlModuleChecks {

    private static final String STORED_ID = "fuzziperipherals:k1_gametest_stored";
    private static final String STORED_ADAPTER_ID = "fuzziperipherals_k1_gametest_stored";
    private static final String MISSING_ID = "fuzziperipherals:k1_missing";
    private static final ILuaContext SYNC_CONTEXT = new SyncLuaContext();

    private NeuralControlModuleChecks() {}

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
        int oldRackSlots = Config.neuralRackSlots;
        String[] oldAllowlist = Config.neuralModuleAllowlist;
        String[] oldDenylist = Config.neuralModuleDenylist;

        EntityPlayerMP owner = FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), "K1KineticOwner"));
        UUID ownerId = owner.getUniqueID();
        ItemStack previousWorn = BaublesNeuralCompat.getNeural(owner);
        ItemStack previousHeld = owner.inventory.mainInventory[0];
        int previousCurrentItem = owner.inventory.currentItem;
        boolean previousOwnerCreative = owner.capabilities.isCreativeMode;
        boolean previousOwnerAllowEdit = owner.capabilities.allowEdit;

        boolean controlDefinitionAdded = false;
        boolean controlAdapterAdded = false;
        boolean storedDefinitionAdded = false;
        boolean storedAdapterAdded = false;
        NeuralComputerApi api = null;

        try {
            Config.coreEnabled = true;
            Config.adaptersEnabled = true;
            Config.neuralEnabled = true;
            Config.docsEnabled = false;
            Config.neuralModuleAllowlist = new String[0];
            Config.neuralModuleDenylist = new String[0];
            Config.neuralControlEnabled = true;
            Config.neuralControlMaxActionsPerSecond = 80;
            Config.neuralControlActionCooldownTicks = 0;
            Config.neuralControlLookMaxPitch = 90;
            Config.neuralControlLaunchMaxPower = 1.0F;
            Config.neuralControlWalkRange = 8.0F;
            Config.neuralControlWalkMaxSpeed = 1.0F;
            Config.neuralControlUseMaxDuration = 200;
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
            if (!NeuralModuleRegistry.contains(STORED_ID)) {
                NeuralModuleRegistry.register(new K1StoredModuleDefinition(STORED_ID));
                storedDefinitionAdded = true;
            }
            if (!AdapterRegistry.isRegistered(STORED_ADAPTER_ID)) {
                AdapterRegistry.register(new K1StoredAdapter());
                storedAdapterAdded = true;
            }

            GameTestChecks.check(
                "K1 production kinetic definition and adapter are registered",
                NeuralModuleRegistry.contains(NeuralControlModuleDefinition.ID)
                    && AdapterRegistry.isRegistered(NeuralControlModuleAdapter.SOURCE_ID));

            NeuralHostManager.resetForTest();
            ItemStack stack = new ItemStack(ContentRegistry.neuralInterface);
            GameTestChecks.check(
                "K1 installs a stored K0-style module entry on a worn neural item",
                NeuralModuleStorage.install(stack, STORED_ID, null, dataValue("k1-stored")));
            BaublesNeuralCompat.setNeural(owner, stack);
            owner.inventory.mainInventory[0] = null;
            owner.inventory.currentItem = 0;
            owner.clearItemInUse();
            NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(owner));
            NeuralHostManager.scan(Collections.singletonList(owner));

            PlayerNeuralHost host = NeuralHostManager.getActiveHost(ownerId);
            NeuralComputer computer = NeuralHostManager.getActiveComputer(ownerId);
            GameTestChecks.check(
                "K1 worn neural activates a real player host and NeuralComputer",
                host != null && computer instanceof NeuralComputer && computer.getID() > 0);
            if (host == null || computer == null) {
                return;
            }
            GameTestChecks.check(
                "K1 active computer is in the CC registry",
                ComputerCraft.serverComputerRegistry.get(computer.getInstanceID()) == computer);
            StubComputerAccess access = new StubComputerAccess(computer.getID());
            GameTestChecks.check(
                "K1 kinetic is a physical non-built-in module and Neural Control Chip item exists",
                ContentRegistry.neuralControlChip != null && !new NeuralControlModuleDefinition().isBuiltIn());
            GameTestChecks.check(
                "K1 missing Neural Control Chip stack leaves kinetic absent",
                !host.hasModule(NeuralControlModuleDefinition.ID)
                    && host.getModule(NeuralControlModuleDefinition.ID, access) == null
                    && Collections.singletonList(STORED_ID)
                        .equals(host.listModules()));
            GameTestChecks.check(
                "K1 wrong stored stack for kinetic stays inert",
                NeuralModuleStorage.install(
                    stack,
                    NeuralControlModuleDefinition.ID,
                    new ItemStack(ContentRegistry.peripheralBay),
                    null));
            NeuralHostManager.scan(Collections.singletonList(owner));
            GameTestChecks.check(
                "K1 wrong physical kinetic stack does not activate",
                !host.hasModule(NeuralControlModuleDefinition.ID)
                    && host.getModule(NeuralControlModuleDefinition.ID, access) == null
                    && NeuralModuleStorage.hasModule(stack, NeuralControlModuleDefinition.ID));
            GameTestChecks.check(
                "K1 removes wrong kinetic stack before installing valid item",
                NeuralModuleStorage.remove(stack, NeuralControlModuleDefinition.ID));
            GameTestChecks.check(
                "K1 installs physical Neural Control Chip item entry",
                NeuralModuleStorage.install(
                    stack,
                    NeuralControlModuleDefinition.ID,
                    new ItemStack(ContentRegistry.neuralControlChip),
                    null));
            NeuralHostManager.scan(Collections.singletonList(owner));
            String nbtBaseline = stack.getTagCompound() == null ? ""
                : stack.getTagCompound()
                    .toString();

            GameTestChecks.check(
                "K1 stored module order precedes physical kinetic",
                Arrays.asList(STORED_ID, NeuralControlModuleDefinition.ID)
                    .equals(host.listModules()));
            GameTestChecks.check(
                "K1 physical kinetic is stored in item NBT slot",
                Arrays.asList(STORED_ID, NeuralControlModuleDefinition.ID)
                    .equals(NeuralModuleStorage.listModules(stack))
                    && NeuralModuleStorage.hasModule(stack, NeuralControlModuleDefinition.ID)
                    && NeuralModuleItems.matchesModule(
                        NeuralModuleStorage.getStack(stack, NeuralControlModuleDefinition.ID),
                        NeuralControlModuleDefinition.ID));

            api = new NeuralComputerApi(access);
            api.startup();
            Map<?, ?> listed = (Map<?, ?>) callApi(api, "listModules");
            GameTestChecks.check(
                "K1 neural.listModules discovers stored then kinetic",
                listed != null && listed.size() == 2
                    && STORED_ID.equals(listed.get(1))
                    && NeuralControlModuleDefinition.ID.equals(listed.get(2)));
            GameTestChecks.check(
                "K1 neural.hasModule recognizes kinetic",
                Boolean.TRUE.equals(callApi(api, "hasModule", NeuralControlModuleDefinition.ID)));
            ILuaObject kinetic = (ILuaObject) callApi(api, "getModule", NeuralControlModuleDefinition.ID);
            GameTestChecks.check("K1 neural.getModule returns a typed handle", kinetic != null);
            if (kinetic == null) {
                return;
            }
            GameTestChecks.check(
                "K1 typed handle exposes all nineteen K5a kinetic methods",
                kinetic.getMethodNames().length == 54 && Arrays.asList(kinetic.getMethodNames())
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
                "K1 physical kinetic activation leaves item NBT unchanged",
                nbtBaseline.equals(
                    stack.getTagCompound()
                        .toString()));
            NeuralHostManager.scan(Collections.singletonList(owner));
            GameTestChecks.check(
                "K1 rescan keeps the kinetic handle and item NBT stable",
                host.getModule(NeuralControlModuleDefinition.ID, access) == kinetic && nbtBaseline.equals(
                    stack.getTagCompound()
                        .toString()));
            GameTestChecks.check(
                "K1 unknown module remains absent",
                !host.hasModule(MISSING_ID) && host.getModule(MISSING_ID, access) == null
                    && Boolean.FALSE.equals(callApi(api, "hasModule", MISSING_ID))
                    && callApi(api, "getModule", MISSING_ID) == null);

            owner.motionX = 0.0D;
            owner.motionY = 0.0D;
            owner.motionZ = 0.0D;
            owner.rotationYaw = 0.0F;
            owner.rotationPitch = 0.0F;
            owner.fallDistance = 0.0F;
            owner.velocityChanged = false;
            boolean lookOk = Boolean.TRUE.equals(callModule(kinetic, "look", 370.0D, 15.0D));
            GameTestChecks.check(
                "K1 FakePlayer has a null network handler for safe look fallback",
                owner.playerNetServerHandler == null);
            GameTestChecks.check(
                "K1 typed look updates rotation fields safely",
                lookOk && close(owner.rotationYaw, 10.0F) && close(owner.rotationPitch, 15.0F));

            owner.motionX = 0.0D;
            owner.motionY = 0.0D;
            owner.motionZ = 0.0D;
            owner.fallDistance = 5.0F;
            owner.velocityChanged = false;
            boolean launchUp = Boolean.TRUE.equals(callModule(kinetic, "launch", 0.0D, -90.0D, 1.0D));
            GameTestChecks.check(
                "K1 typed launch applies a bounded upward impulse and clears fall distance",
                launchUp && close(owner.motionX, 0.0D)
                    && close(owner.motionY, 0.5D)
                    && close(owner.motionZ, 0.0D)
                    && owner.velocityChanged
                    && owner.fallDistance == 0.0F);

            owner.motionX = 0.0D;
            owner.motionY = 0.0D;
            owner.motionZ = 0.0D;
            owner.velocityChanged = false;
            boolean launchHorizontal = Boolean.TRUE.equals(callModule(kinetic, "launch", 0.0D, 0.0D, 1.0D));
            GameTestChecks.check(
                "K1 typed launch applies a bounded horizontal impulse",
                launchHorizontal && close(owner.motionX, 0.0D)
                    && close(owner.motionY, 0.0D)
                    && close(owner.motionZ, 1.0D)
                    && owner.velocityChanged);

            owner.isSwingInProgress = false;
            boolean swingOk = Boolean.TRUE.equals(callModule(kinetic, "swing"));
            GameTestChecks.check("K1 typed swing succeeds", swingOk && owner.isSwingInProgress);

            owner.inventory.mainInventory[0] = null;
            boolean emptyUse = Boolean.FALSE.equals(callModule(kinetic, "use", 20.0D));
            GameTestChecks.check("K1 typed use returns false with an empty hand", emptyUse && !owner.isUsingItem());

            ItemStack held = new ItemStack(Items.apple);
            owner.inventory.mainInventory[0] = held;
            owner.inventory.currentItem = 0;
            boolean heldUse = Boolean.TRUE.equals(callModule(kinetic, "use", 40.0D));
            GameTestChecks.check(
                "K4 typed use finishes a real held item when duration covers the item maximum",
                heldUse && !owner.isUsingItem());

            // K4: bow use fires a real arrow through the item stop/finish path.
            owner.inventory.mainInventory[0] = new ItemStack(Items.bow);
            owner.inventory.mainInventory[1] = new ItemStack(Items.arrow, 4);
            owner.inventory.currentItem = 0;
            int arrowsBefore = countEntityArrows(world);
            boolean bowUse = Boolean.TRUE.equals(callModule(kinetic, "use", 20.0D));
            GameTestChecks
                .check("K4 typed bow use fires a real arrow", bowUse && countEntityArrows(world) > arrowsBefore);

            // K4: opt-out restores the K3 animation-only use behavior.
            Config.neuralControlUseWorldInteractionEnabled = false;
            owner.inventory.mainInventory[0] = new ItemStack(Items.apple);
            owner.inventory.currentItem = 0;
            boolean optOutUse = Boolean.TRUE.equals(callModule(kinetic, "use", 40.0D));
            GameTestChecks.check("K4 typed use opt-out is animation only", optOutUse && owner.isUsingItem());
            if (owner.isUsingItem()) {
                owner.clearItemInUse();
            }
            Config.neuralControlUseWorldInteractionEnabled = true;

            // Prepare a deterministic air arena near spawn so the player combat/dig checks do not depend on
            // worldgen, water or stale blocks from an earlier test run.
            clearTestAir(world, -1, 64, -1, 5, 68, 7);
            for (int x = -1; x <= 5; x++) {
                for (int z = -1; z <= 7; z++) {
                    world.setBlock(x, 63, z, Blocks.stone);
                }
            }
            owner.capabilities.isCreativeMode = false;
            owner.capabilities.allowEdit = true;

            // K4: real player swing attacks the living entity in the look direction; opt-out is animation only.
            owner.setPosition(0.5D, 64.0D, 0.5D);
            owner.rotationYaw = 0.0F;
            owner.rotationPitch = 0.0F;
            net.minecraft.entity.monster.EntityZombie swingTarget = new net.minecraft.entity.monster.EntityZombie(
                world);
            swingTarget.setPosition(0.5D, 64.0D, 2.5D);
            world.spawnEntityInWorld(swingTarget);
            boolean swingHit = Boolean.TRUE.equals(callModule(kinetic, "swing"));
            GameTestChecks.check(
                "K4 player swing attacks a living target in the look direction",
                swingHit && swingTarget.getHealth() < 20.0F);
            swingTarget.setDead();
            world.removeEntity(swingTarget);
            Config.neuralControlSwingAttackEnabled = false;
            net.minecraft.entity.monster.EntityZombie swingTargetOptOut = new net.minecraft.entity.monster.EntityZombie(
                world);
            swingTargetOptOut.setPosition(0.5D, 64.0D, 2.5D);
            world.spawnEntityInWorld(swingTargetOptOut);
            boolean swingOptOut = Boolean.TRUE.equals(callModule(kinetic, "swing"));
            GameTestChecks.check(
                "K4 player swing opt-out is animation only",
                swingOptOut && swingTargetOptOut.getHealth() == 20.0F);
            swingTargetOptOut.setDead();
            world.removeEntity(swingTargetOptOut);
            Config.neuralControlSwingAttackEnabled = true;

            // K5a: real player block digging (hardness-zero TNT block) with vanilla drops and protection denial.
            int digX = 100;
            int digY = 80;
            int digZ = 100;
            clearTestAir(world, digX - 2, digY - 2, digZ - 2, digX + 5, digY + 4, digZ + 5);
            world.setBlock(digX, digY, digZ, Blocks.tnt, 0, 3);
            int tntItemId = Item.getIdFromItem(Item.getItemFromBlock(Blocks.tnt));
            int tntDropsBefore = countTntDrops(world, tntItemId);
            owner.setPosition(digX + 2.5D, digY, digZ + 0.5D);
            owner.rotationYaw = 90.0F;
            owner.rotationPitch = 28.0F;
            owner.isSwingInProgress = false;
            boolean digOk = Boolean.TRUE.equals(callModule(kinetic, "dig", 10.0D));
            boolean digBroken = digOk && world.getBlock(digX, digY, digZ) == Blocks.air;
            int tntDropsAfter = countTntDrops(world, tntItemId);
            boolean digPassed = digBroken && tntDropsAfter > tntDropsBefore;
            if (!digPassed) {
                System.out.println(
                    GameTestMod.PREFIX + " detail K5a player dig digOk="
                        + digOk
                        + " block="
                        + world.getBlock(digX, digY, digZ)
                        + " dropsBefore="
                        + tntDropsBefore
                        + " dropsAfter="
                        + tntDropsAfter
                        + " creative="
                        + owner.capabilities.isCreativeMode
                        + " allowEdit="
                        + owner.capabilities.allowEdit);
            }
            GameTestChecks.check("K5a player dig breaks a hardness-zero block and spawns drops", digPassed);
            GameTestChecks.check("K5a player dig broadcast starts the swing animation state", owner.isSwingInProgress);
            boolean digStopOk = Boolean.TRUE.equals(callModule(kinetic, "stopDigging"));
            GameTestChecks.check("K5a stopDigging succeeds after an instant dig", digStopOk);

            world.setBlock(digX, digY, digZ, Blocks.tnt, 0, 3);
            int tntDropsBeforeProtected = countTntDrops(world, tntItemId);
            boolean oldTurtleProtection = ComputerCraft.turtlesObeyBlockProtection;
            ComputerCraft.turtlesObeyBlockProtection = true;
            ComputerCraft.registerPermissionProvider(new ITurtlePermissionProvider() {

                @Override
                public boolean isBlockEditable(World testWorld, int testX, int testY, int testZ) {
                    return !(testX == digX && testY == digY && testZ == digZ);
                }

                @Override
                public boolean isBlockEnterable(World testWorld, int testX, int testY, int testZ) {
                    return true;
                }
            });
            String digProtectedError = luaError(kinetic, "dig", 10.0D);
            int tntDropsAfterProtected = countTntDrops(world, tntItemId);
            boolean protectedDenied = digProtectedError != null && digProtectedError.toLowerCase(Locale.ENGLISH)
                .contains("protected");
            boolean protectedPassed = protectedDenied && world.getBlock(digX, digY, digZ) == Blocks.tnt
                && tntDropsAfterProtected == tntDropsBeforeProtected;
            if (!protectedPassed) {
                System.out.println(
                    GameTestMod.PREFIX + " detail K5a protected dig error="
                        + digProtectedError
                        + " block="
                        + world.getBlock(digX, digY, digZ)
                        + " dropsBefore="
                        + tntDropsBeforeProtected
                        + " dropsAfter="
                        + tntDropsAfterProtected);
            }
            GameTestChecks.check("K5a protected block dig is denied without world mutation", protectedPassed);
            ComputerCraft.turtlesObeyBlockProtection = oldTurtleProtection;
            world.setBlockToAir(digX, digY, digZ);
            owner.setPosition(0.5D, 64.0D, 0.5D);
            owner.rotationYaw = 0.0F;
            owner.rotationPitch = 0.0F;

            // K5b: real player queries, movement, combat, vitals and capability gates.
            ItemStack previousQueryItem = owner.inventory.mainInventory[0];
            owner.inventory.mainInventory[0] = new ItemStack(Items.apple);
            owner.inventory.currentItem = 0;
            Object[] pHealth = callModuleValues(kinetic, "getHealth");
            Object[] pPos = callModuleValues(kinetic, "getPosition");
            Object[] pLook = callModuleValues(kinetic, "getLook");
            Object[] pVel = callModuleValues(kinetic, "getVelocity");
            Object pEquipment = callModule(kinetic, "getEquipment", "held");
            GameTestChecks.check(
                "K5b player queries return real health, position, look, velocity and equipment",
                pHealth != null && pHealth.length == 2
                    && pPos != null
                    && pPos.length == 3
                    && pLook != null
                    && pLook.length == 2
                    && pVel != null
                    && pVel.length == 3
                    && close(((Number) pPos[0]).doubleValue(), owner.posX)
                    && close(((Number) pPos[1]).doubleValue(), owner.posY)
                    && close(((Number) pPos[2]).doubleValue(), owner.posZ)
                    && pEquipment instanceof Map
                    && ((Map<?, ?>) pEquipment).get("id") instanceof Number
                    && ((Number) ((Map<?, ?>) pEquipment).get("count")).intValue() == 1
                    && Boolean.TRUE.equals(callModule(kinetic, "isAlive"))
                    && Boolean.FALSE.equals(callModule(kinetic, "isInWater"))
                    && Boolean.FALSE.equals(callModule(kinetic, "isBurning"))
                    && callModule(kinetic, "getAttackTarget") == null
                    && callModule(kinetic, "getVehicle") == null);
            owner.inventory.mainInventory[0] = previousQueryItem;

            owner.motionX = 0.0D;
            owner.motionY = 0.0D;
            owner.motionZ = 0.0D;
            owner.onGround = true;
            boolean jumpJump = Boolean.TRUE.equals(callModule(kinetic, "jump")) && owner.motionY >= 0.42D;
            owner.motionX = 1.0D;
            owner.motionZ = 1.0D;
            boolean stopStop = Boolean.TRUE.equals(callModule(kinetic, "stop")) && close(owner.motionX, 0.0D)
                && close(owner.motionZ, 0.0D);
            boolean lookAtOk = Boolean.TRUE
                .equals(callModule(kinetic, "lookAt", owner.posX + 2.0D, owner.posY + owner.getEyeHeight(), owner.posZ))
                && close(owner.rotationYaw, -90.0F)
                && close(owner.rotationPitch, 0.0F);
            boolean sneakOn = Boolean.TRUE.equals(callModule(kinetic, "sneak", true)) && owner.isSneaking();
            boolean sprintOn = Boolean.TRUE.equals(callModule(kinetic, "sprint", true)) && owner.isSprinting();
            boolean sneakOff = Boolean.TRUE.equals(callModule(kinetic, "sneak", false)) && !owner.isSneaking();
            boolean sprintOff = Boolean.TRUE.equals(callModule(kinetic, "sprint", false)) && !owner.isSprinting();
            Config.neuralControlMovementControlEnabled = false;
            String movementDisabled = luaError(kinetic, "stop");
            Config.neuralControlMovementControlEnabled = true;
            GameTestChecks.check(
                "K5b player movement actions and opt-out gate work",
                jumpJump && stopStop
                    && lookAtOk
                    && sneakOn
                    && sprintOn
                    && sneakOff
                    && sprintOff
                    && movementDisabled != null
                    && movementDisabled.toLowerCase(Locale.ENGLISH)
                        .contains("disabled"));

            owner.rotationYaw = 0.0F;
            owner.rotationPitch = 0.0F;
            net.minecraft.entity.monster.EntityZombie k5bTarget = new net.minecraft.entity.monster.EntityZombie(world);
            k5bTarget.setPosition(0.5D, 64.0D, 2.5D);
            world.spawnEntityInWorld(k5bTarget);
            boolean attackCall = Boolean.TRUE.equals(callModule(kinetic, "attack", k5bTarget.getEntityId()));
            boolean attackOk = attackCall && k5bTarget.getHealth() < 20.0F;
            Config.neuralControlCombatControlEnabled = false;
            String combatDisabled = luaError(kinetic, "attack", k5bTarget.getEntityId());
            Config.neuralControlCombatControlEnabled = true;
            boolean igniteOk = Boolean.TRUE.equals(callModule(kinetic, "ignite", 2)) && owner.isBurning();
            boolean extinguishOk = Boolean.TRUE.equals(callModule(kinetic, "extinguish")) && !owner.isBurning();
            boolean combatPassed = attackOk && combatDisabled != null
                && combatDisabled.toLowerCase(Locale.ENGLISH)
                    .contains("disabled")
                && igniteOk
                && extinguishOk;
            if (!combatPassed) {
                System.out.println(
                    GameTestMod.PREFIX + " detail K5b combat attackCall="
                        + attackCall
                        + " targetHealth="
                        + k5bTarget.getHealth()
                        + " targetDead="
                        + k5bTarget.isDead
                        + " targetInWater="
                        + k5bTarget.isInWater()
                        + " ownerInWater="
                        + owner.isInWater()
                        + " combatDisabled="
                        + combatDisabled
                        + " igniteOk="
                        + igniteOk
                        + " ownerBurning="
                        + owner.isBurning()
                        + " extinguishOk="
                        + extinguishOk);
            }
            GameTestChecks.check("K5b player attack/ignite/extinguish and combat opt-out work", combatPassed);
            k5bTarget.setDead();
            world.removeEntity(k5bTarget);

            owner.setHealth(16.0F);
            boolean healValue = Boolean.TRUE.equals(callModule(kinetic, "heal", 4.0D)) && owner.getHealth() >= 19.99F;
            owner.setHealth(16.0F);
            boolean damageValue = Boolean.FALSE.equals(callModule(kinetic, "damage", 4.0D))
                && close(owner.getHealth(), 16.0F);
            Config.neuralControlVitalsEnabled = false;
            String vitalsDisabled = luaError(kinetic, "damage", 1.0D);
            Config.neuralControlVitalsEnabled = true;
            Config.neuralControlCapabilitiesEnabled = false;
            String capabilitiesDisabled = luaError(kinetic, "setPersistent", true);
            Config.neuralControlCapabilitiesEnabled = true;
            boolean playerPersistent = Boolean.TRUE.equals(callModule(kinetic, "setPersistent", true));
            GameTestChecks.check(
                "K5b player heal works and invulnerable FakePlayer damage is safely false",
                damageValue && healValue);
            GameTestChecks.check(
                "K5b player vitals opt-out rejects with a clear disabled error",
                vitalsDisabled != null && vitalsDisabled.toLowerCase(Locale.ENGLISH)
                    .contains("disabled"));
            GameTestChecks.check(
                "K5b player capability opt-out rejects with a clear disabled error",
                capabilitiesDisabled != null && capabilitiesDisabled.toLowerCase(Locale.ENGLISH)
                    .contains("disabled"));
            GameTestChecks.check("K5b player persistence is a valid no-op", playerPersistent);
            owner.setHealth(owner.getMaxHealth());
            owner.setPosition(0.5D, 64.0D, 0.5D);
            owner.rotationYaw = 0.0F;
            owner.rotationPitch = 0.0F;

            owner.motionX = 0.0D;
            owner.motionY = 0.25D;
            owner.motionZ = 0.0D;
            owner.velocityChanged = false;
            boolean walkOk = Boolean.TRUE.equals(callModule(kinetic, "walk", 3.0D, 0.0D, 4.0D, 0.5D));
            GameTestChecks.check(
                "K1 typed walk applies bounded normalized horizontal velocity",
                walkOk && close(owner.motionX, 0.3D)
                    && close(owner.motionY, 0.25D)
                    && close(owner.motionZ, 0.4D)
                    && owner.velocityChanged);
            GameTestChecks.check(
                "K1 kinetic actions leave item NBT unchanged",
                nbtBaseline.equals(
                    stack.getTagCompound()
                        .toString()));

            Config.neuralControlEnabled = false;
            NeuralHostManager.scan(Collections.singletonList(owner));
            GameTestChecks.check(
                "K1 config disable hides kinetic and preserves stored order",
                !host.hasModule(NeuralControlModuleDefinition.ID)
                    && host.getModule(NeuralControlModuleDefinition.ID, access) == null
                    && Collections.singletonList(STORED_ID)
                        .equals(host.listModules()));
            GameTestChecks.check(
                "K1 config disable preserves stored physical kinetic entry",
                NeuralModuleStorage.hasModule(stack, NeuralControlModuleDefinition.ID)
                    && NeuralModuleStorage.hasModule(stack, STORED_ID));
            GameTestChecks.check("K1 config disable invalidates the kinetic handle", throwsLua(kinetic, "swing"));
            GameTestChecks.check("K1 config disable stops module-started item use", !owner.isUsingItem());

            Config.neuralControlEnabled = true;
            Config.neuralControlMaxActionsPerSecond = 1;
            Config.neuralControlActionCooldownTicks = 0;
            NeuralHostManager.scan(Collections.singletonList(owner));
            ILuaObject fresh = host.getModule(NeuralControlModuleDefinition.ID, access);
            GameTestChecks.check(
                "K1 config re-enable activates a fresh kinetic handle",
                fresh != null && fresh != kinetic && host.hasModule(NeuralControlModuleDefinition.ID));
            if (fresh == null) {
                return;
            }

            owner.rotationYaw = 12.0F;
            owner.rotationPitch = 3.0F;
            owner.motionX = 0.1D;
            owner.motionY = 0.2D;
            owner.motionZ = 0.3D;
            owner.fallDistance = 4.5F;
            owner.velocityChanged = false;
            owner.inventory.mainInventory[0] = new ItemStack(Items.apple);
            owner.inventory.currentItem = 0;
            owner.clearItemInUse();
            float snapshotYaw = owner.rotationYaw;
            float snapshotPitch = owner.rotationPitch;
            double snapshotMotionX = owner.motionX;
            double snapshotMotionY = owner.motionY;
            double snapshotMotionZ = owner.motionZ;
            float snapshotFall = owner.fallDistance;

            boolean wrongTypes = throwsLua(fresh, "look", "bad", 0.0D) && throwsLua(fresh, "look", 0.0D, "bad")
                && throwsLua(fresh, "launch", "bad", 0.0D, 1.0D)
                && throwsLua(fresh, "launch", 0.0D, 0.0D, "bad")
                && throwsLua(fresh, "walk", "bad", 0.0D, 0.0D, 0.5D)
                && throwsLua(fresh, "use", "long")
                && throwsLua(fresh, "use", 1.5D);
            GameTestChecks.check("K1 rejects wrong types and non-numeric arguments", wrongTypes);
            boolean wrongCounts = throwsLua(fresh, "look", 0.0D) && throwsLua(fresh, "launch", 0.0D, 0.0D)
                && throwsLua(fresh, "swing", 1.0D)
                && throwsLua(fresh, "use")
                && throwsLua(fresh, "walk", 1.0D, 0.0D, 0.0D);
            GameTestChecks.check("K1 rejects wrong argument counts", wrongCounts);
            boolean badPitch = throwsLua(fresh, "look", 0.0D, 91.0D) && throwsLua(fresh, "look", 0.0D, -91.0D)
                && throwsLua(fresh, "launch", 0.0D, 91.0D, 0.5D);
            GameTestChecks.check("K1 rejects out-of-range pitch", badPitch);
            boolean badPower = throwsLua(fresh, "launch", 0.0D, 0.0D, -0.01D)
                && throwsLua(fresh, "launch", 0.0D, 0.0D, 1.01D);
            GameTestChecks.check("K1 rejects out-of-range launch power", badPower);
            boolean badWalkY = throwsLua(fresh, "walk", 0.0D, 1.0D, 0.0D, 1.0D)
                && throwsLua(fresh, "walk", 0.0D, -0.1D, 1.0D, 0.5D);
            GameTestChecks.check("K1 rejects nonzero walk y", badWalkY);
            boolean zeroDirection = throwsLua(fresh, "walk", 0.0D, 0.0D, 0.0D, 1.0D);
            GameTestChecks.check("K1 rejects zero walk direction", zeroDirection);
            boolean badWalkRange = throwsLua(fresh, "walk", 8.1D, 0.0D, 0.0D, 0.5D)
                && throwsLua(fresh, "walk", 6.0D, 0.0D, 6.0D, 0.5D)
                && throwsLua(fresh, "walk", 1.0D, 0.0D, 0.0D, 0.09D)
                && throwsLua(fresh, "walk", 1.0D, 0.0D, 0.0D, 1.01D);
            GameTestChecks.check("K1 rejects out-of-range walk vector and speed", badWalkRange);
            boolean badDuration = throwsLua(fresh, "use", 0.0D) && throwsLua(fresh, "use", -1.0D)
                && throwsLua(fresh, "use", 201.0D);
            GameTestChecks.check("K1 rejects out-of-range use duration", badDuration);
            GameTestChecks.check(
                "K1 rejected invalid calls do not mutate wearer state",
                close(owner.rotationYaw, snapshotYaw) && close(owner.rotationPitch, snapshotPitch)
                    && close(owner.motionX, snapshotMotionX)
                    && close(owner.motionY, snapshotMotionY)
                    && close(owner.motionZ, snapshotMotionZ)
                    && owner.fallDistance == snapshotFall
                    && !owner.velocityChanged
                    && !owner.isUsingItem());

            boolean firstLook = Boolean.TRUE.equals(callModule(fresh, "look", 5.0D, 6.0D));
            GameTestChecks.check(
                "K1 rejected invalid calls do not consume action budget",
                firstLook && close(owner.rotationYaw, 5.0F) && close(owner.rotationPitch, 6.0F));
            String budgetError = luaError(fresh, "look", 7.0D, 8.0D);
            GameTestChecks.check(
                "K1 rapid action budget rejection does not mutate state",
                budgetError != null && budgetError.toLowerCase(Locale.ENGLISH)
                    .contains("budget") && close(owner.rotationYaw, 5.0F) && close(owner.rotationPitch, 6.0F));

            Config.neuralControlMaxActionsPerSecond = 20;
            Config.neuralControlEnabled = false;
            NeuralHostManager.scan(Collections.singletonList(owner));
            Config.neuralControlEnabled = true;
            Config.neuralControlActionCooldownTicks = 5;
            NeuralHostManager.scan(Collections.singletonList(owner));
            ILuaObject cooldownHandle = host.getModule(NeuralControlModuleDefinition.ID, access);
            GameTestChecks.check(
                "K1 cooldown test activates a fresh handle",
                cooldownHandle != null && host.hasModule(NeuralControlModuleDefinition.ID));
            if (cooldownHandle == null) {
                return;
            }
            boolean cooldownFirst = Boolean.TRUE.equals(callModule(cooldownHandle, "look", 20.0D, 10.0D));
            String cooldownError = luaError(cooldownHandle, "look", 30.0D, 20.0D);
            GameTestChecks.check(
                "K1 cooldown rejects a rapid second action without mutation",
                cooldownFirst && close(owner.rotationYaw, 20.0F)
                    && close(owner.rotationPitch, 10.0F)
                    && cooldownError != null
                    && cooldownError.toLowerCase(Locale.ENGLISH)
                        .contains("cooldown")
                    && close(owner.rotationYaw, 20.0F)
                    && close(owner.rotationPitch, 10.0F));
            Config.neuralControlActionCooldownTicks = 0;
            boolean cooldownAfter = Boolean.TRUE.equals(callModule(cooldownHandle, "look", 30.0D, 20.0D));
            GameTestChecks.check(
                "K1 rejected cooldown call does not consume action budget",
                cooldownAfter && close(owner.rotationYaw, 30.0F) && close(owner.rotationPitch, 20.0F));

            NeuralNbt.setOwner(stack, UUID.randomUUID());
            NeuralHostManager.scan(Collections.singletonList(owner));
            GameTestChecks.check(
                "K1 owner mismatch deactivates the host and invalidates the handle",
                !NeuralHostManager.hasActiveHost(ownerId) && throwsLua(cooldownHandle, "swing"));
            NeuralNbt.setOwner(stack, ownerId);
            NeuralHostManager.scan(Collections.singletonList(owner));
            PlayerNeuralHost restoredHost = NeuralHostManager.getActiveHost(ownerId);
            ILuaObject restoredHandle = restoredHost == null ? null
                : restoredHost.getModule(NeuralControlModuleDefinition.ID, access);
            GameTestChecks.check(
                "K1 restoring the owner reactivates with a fresh kinetic handle",
                restoredHost != null && restoredHandle != null
                    && restoredHandle != cooldownHandle
                    && restoredHost.hasModule(NeuralControlModuleDefinition.ID));
            if (restoredHost == null || restoredHandle == null) {
                return;
            }

            ItemStack useStack = new ItemStack(Items.apple);
            owner.inventory.mainInventory[0] = useStack;
            owner.inventory.currentItem = 0;
            boolean preUnwearUse = Boolean.TRUE.equals(callModule(restoredHandle, "use", 40.0D));
            GameTestChecks
                .check("K4 pre-unwear module item use finishes synchronously", preUnwearUse && !owner.isUsingItem());
            NeuralComputer preUnwearComputer = NeuralHostManager.getActiveComputer(ownerId);
            int preUnwearInstance = preUnwearComputer == null ? -1 : preUnwearComputer.getInstanceID();
            BaublesNeuralCompat.setNeural(owner, null);
            NeuralHostManager.scan(Collections.singletonList(owner));
            GameTestChecks.check(
                "K1 unwear invalidates the kinetic handle and stops module-started use",
                throwsLua(restoredHandle, "swing") && !owner.isUsingItem()
                    && !NeuralHostManager.hasActiveHost(ownerId));
            GameTestChecks.check(
                "K1 unwear removes the live host and computer",
                !NeuralHostManager.hasActiveHost(ownerId)
                    && (preUnwearInstance < 0 || ComputerCraft.serverComputerRegistry.get(preUnwearInstance) == null));

            BaublesNeuralCompat.setNeural(owner, stack);
            NeuralHostManager.scan(Collections.singletonList(owner));
            PlayerNeuralHost rewearHost = NeuralHostManager.getActiveHost(ownerId);
            ILuaObject rewearHandle = rewearHost == null ? null
                : rewearHost.getModule(NeuralControlModuleDefinition.ID, access);
            GameTestChecks.check(
                "K1 rewear activates a fresh kinetic handle with the stored physical stack",
                rewearHost != null && rewearHandle != null
                    && rewearHandle != restoredHandle
                    && NeuralModuleStorage.hasModule(stack, NeuralControlModuleDefinition.ID)
                    && NeuralModuleItems.matchesModule(
                        NeuralModuleStorage.getStack(stack, NeuralControlModuleDefinition.ID),
                        NeuralControlModuleDefinition.ID)
                    && rewearHost.hasModule(NeuralControlModuleDefinition.ID));
            if (rewearHost == null || rewearHandle == null) {
                return;
            }

            Config.neuralControlMaxActionsPerSecond = 1;
            Config.neuralControlActionCooldownTicks = 0;
            ItemStack resetUseStack = new ItemStack(Items.apple);
            owner.inventory.mainInventory[0] = resetUseStack;
            owner.inventory.currentItem = 0;
            boolean preResetUse = Boolean.TRUE.equals(callModule(rewearHandle, "use", 40.0D));
            GameTestChecks
                .check("K4 pre-reset module item use finishes synchronously", preResetUse && !owner.isUsingItem());
            NeuralComputer preResetComputer = NeuralHostManager.getActiveComputer(ownerId);
            int preResetInstance = preResetComputer == null ? -1 : preResetComputer.getInstanceID();
            NeuralHostManager.resetForTest();
            GameTestChecks.check(
                "K1 server stop reset invalidates the handle and clears module-started use",
                throwsLua(rewearHandle, "swing") && !owner.isUsingItem()
                    && !NeuralHostManager.hasActiveHost(ownerId)
                    && (preResetInstance < 0 || ComputerCraft.serverComputerRegistry.get(preResetInstance) == null));
            NeuralHostManager.setPlayerSourceForTest(() -> Collections.singletonList(owner));
            NeuralHostManager.scan(Collections.singletonList(owner));
            PlayerNeuralHost postResetHost = NeuralHostManager.getActiveHost(ownerId);
            ILuaObject postResetHandle = postResetHost == null ? null
                : postResetHost.getModule(NeuralControlModuleDefinition.ID, access);
            boolean postResetAction = postResetHandle != null
                && Boolean.TRUE.equals(callModule(postResetHandle, "look", 0.0D, 0.0D));
            GameTestChecks.check(
                "K1 reset clears action counters for a fresh activation",
                postResetHost != null && postResetHandle != null && postResetHandle != rewearHandle && postResetAction);
        } catch (Exception e) {
            System.out.println(GameTestMod.PREFIX + " FAIL K1 kinetic module checks threw " + e);
            GameTestChecks.check("K1 kinetic module checks complete without exception", false);
        } finally {
            if (api != null) {
                api.shutdown();
            }
            NeuralHostManager.resetForTest();
            try {
                if (owner.isUsingItem()) {
                    owner.clearItemInUse();
                }
            } catch (RuntimeException e) {
                System.out.println(GameTestMod.PREFIX + " FAIL K1 item-use restore threw " + e);
            }
            if (owner.inventory != null && owner.inventory.mainInventory != null
                && owner.inventory.mainInventory.length > 0) {
                owner.inventory.mainInventory[0] = previousHeld;
                owner.inventory.currentItem = previousCurrentItem;
            }
            owner.capabilities.isCreativeMode = previousOwnerCreative;
            owner.capabilities.allowEdit = previousOwnerAllowEdit;
            BaublesNeuralCompat.setNeural(owner, previousWorn);
            if (storedDefinitionAdded && NeuralModuleRegistry.contains(STORED_ID)) {
                NeuralModuleRegistry.unregister(STORED_ID);
            }
            if (storedAdapterAdded && AdapterRegistry.isRegistered(STORED_ADAPTER_ID)) {
                AdapterRegistry.unregister(STORED_ADAPTER_ID);
            }
            if (controlDefinitionAdded && NeuralModuleRegistry.contains(NeuralControlModuleDefinition.ID)) {
                NeuralModuleRegistry.unregister(NeuralControlModuleDefinition.ID);
            }
            if (controlAdapterAdded && AdapterRegistry.isRegistered(NeuralControlModuleAdapter.SOURCE_ID)) {
                AdapterRegistry.unregister(NeuralControlModuleAdapter.SOURCE_ID);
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
            Config.neuralRackSlots = oldRackSlots;
            Config.neuralModuleAllowlist = oldAllowlist;
            Config.neuralModuleDenylist = oldDenylist;
        }
    }

    private static void clearTestAir(WorldServer world, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                world.getChunkFromBlockCoords(x, z);
            }
        }
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    world.setBlockToAir(x, y, z);
                }
            }
        }
    }

    private static int countTntDrops(WorldServer world, int tntItemId) {
        int count = 0;
        for (Object entity : world.loadedEntityList) {
            if (!(entity instanceof EntityItem)) {
                continue;
            }
            ItemStack stack = ((EntityItem) entity).getEntityItem();
            if (stack != null && stack.getItem() != null && Item.getIdFromItem(stack.getItem()) == tntItemId) {
                count += stack.stackSize;
            }
        }
        return count;
    }

    private static int countEntityArrows(WorldServer world) {
        int count = 0;
        for (Object entity : world.loadedEntityList) {
            if (entity instanceof net.minecraft.entity.projectile.EntityArrow) {
                count++;
            }
        }
        return count;
    }

    private static NBTTagCompound dataValue(String value) {
        NBTTagCompound data = new NBTTagCompound();
        data.setString("value", value);
        return data;
    }

    private static boolean close(double actual, double expected) {
        return Math.abs(actual - expected) < 0.0001D;
    }

    private static Object callApi(NeuralComputerApi api, String method, Object... args) throws Exception {
        int index = Arrays.asList(api.getMethodNames())
            .indexOf(method);
        if (index < 0) {
            return null;
        }
        return firstResult(api.callMethodResult(SYNC_CONTEXT, index, args));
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
        return firstResult(object.callMethodResult(SYNC_CONTEXT, index, args));
    }

    private static Object firstResult(Object result) throws Exception {
        if (result instanceof MethodResult) {
            MethodResult methodResult = (MethodResult) result;
            if (!methodResult.isImmediate()) {
                throw new IllegalStateException("Expected an immediate MethodResult in a synchronous check");
            }
            return firstArrayValue(methodResult.getResults());
        }
        if (result instanceof Object[]) {
            return firstArrayValue((Object[]) result);
        }
        return result;
    }

    private static Object firstArrayValue(Object[] values) {
        return values == null || values.length == 0 ? null : values[0];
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

    private static String luaError(ILuaObject object, String method, Object... args) {
        try {
            callModule(object, method, args);
            return null;
        } catch (LuaException e) {
            return e.getMessage() == null ? "" : e.getMessage();
        } catch (InterruptedException e) {
            Thread.currentThread()
                .interrupt();
            return "interrupted";
        } catch (Exception e) {
            return "unexpected: " + e;
        }
    }

    private static final class K1StoredModuleDefinition implements NeuralModuleDefinition {

        private final String id;

        private K1StoredModuleDefinition(String id) {
            this.id = id;
        }

        @Override
        public String getId() {
            return id;
        }

        @Override
        public boolean isSupported(NeuralModuleContext context) {
            return context != null && context.isActive();
        }

        @Override
        public Object createTarget(NeuralModuleContext context) {
            return new K1StoredTarget();
        }
    }

    private static final class K1StoredTarget {
    }

    public static final class K1StoredAdapter implements IPeripheralAdapter {

        @Override
        public String getSourceId() {
            return STORED_ADAPTER_ID;
        }

        @Override
        public Class<?> getTargetClass() {
            return K1StoredTarget.class;
        }

        @ScriptCallable(
            name = "ping",
            description = "Ping the stored K1 game-test module.",
            returnTypes = { ReturnType.STRING })
        public String ping(K1StoredTarget target) {
            return "pong";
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
            return "k1-kinetic-test";
        }
    }
}
