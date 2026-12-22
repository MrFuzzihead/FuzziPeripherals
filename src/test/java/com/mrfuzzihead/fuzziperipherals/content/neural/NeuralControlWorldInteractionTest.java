package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.lua.LuaException;

/**
 * K4 real-world kinetic interaction coverage: opt-out defaults, real swing attacks for player and mob hosts,
 * opt-out animation-only fallbacks, and real player-host use (immediate, block and charged-use completion).
 */
class NeuralControlWorldInteractionTest {

    private static final UUID ALICE = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");

    private final AtomicInteger nextComputerId = new AtomicInteger(3000);
    private final AtomicLong clock = new AtomicLong();

    private boolean oldKineticEnabled;
    private int oldMaxActions;
    private int oldCooldown;
    private int oldUseDuration;
    private boolean oldSwingAttackEnabled;
    private boolean oldUseWorldInteractionEnabled;

    @BeforeEach
    void setUp() {
        oldKineticEnabled = Config.neuralControlEnabled;
        oldMaxActions = Config.neuralControlMaxActionsPerSecond;
        oldCooldown = Config.neuralControlActionCooldownTicks;
        oldUseDuration = Config.neuralControlUseMaxDuration;
        oldSwingAttackEnabled = Config.neuralControlSwingAttackEnabled;
        oldUseWorldInteractionEnabled = Config.neuralControlUseWorldInteractionEnabled;

        Config.neuralControlEnabled = true;
        Config.neuralControlMaxActionsPerSecond = 20;
        Config.neuralControlActionCooldownTicks = 0;
        Config.neuralControlUseMaxDuration = 200;
        Config.neuralControlSwingAttackEnabled = true;
        Config.neuralControlUseWorldInteractionEnabled = true;

        NeuralControlModuleTarget.resetTestSeams();
        NeuralControlModuleTarget.setTickSourceForTest(world -> clock.get());
    }

    @AfterEach
    void tearDown() {
        NeuralControlModuleTarget.resetTestSeams();
        Config.neuralControlEnabled = oldKineticEnabled;
        Config.neuralControlMaxActionsPerSecond = oldMaxActions;
        Config.neuralControlActionCooldownTicks = oldCooldown;
        Config.neuralControlUseMaxDuration = oldUseDuration;
        Config.neuralControlSwingAttackEnabled = oldSwingAttackEnabled;
        Config.neuralControlUseWorldInteractionEnabled = oldUseWorldInteractionEnabled;
    }

    @Test
    void swingAttacksMobHostTargetInLookDirection() throws Exception {
        World world = world(0);
        EntityLiving actor = mock(EntityLiving.class);
        actor.worldObj = world;
        actor.isDead = false;
        actor.posX = 0.0D;
        actor.posY = 64.0D;
        actor.posZ = 0.0D;
        when(actor.getLook(1.0F)).thenReturn(Vec3.createVectorHelper(0.0D, 0.0D, 1.0D));
        when(actor.getEyeHeight()).thenReturn(0.0F);
        when(actor.getHeldItem()).thenReturn(null);
        EntityLivingBase target = mock(EntityLivingBase.class);
        target.worldObj = world;
        target.isDead = false;
        target.posX = 0.0D;
        target.posY = 64.0D;
        target.posZ = 2.0D;
        when(target.getEyeHeight()).thenReturn(0.0F);
        when(target.attackEntityFrom(any(DamageSource.class), anyFloat())).thenReturn(true);
        when(world.getEntitiesWithinAABB(eq(EntityLivingBase.class), any(AxisAlignedBB.class)))
            .thenReturn(Arrays.asList(target));
        Session session = mobSession(actor, world);

        assertTrue(session.target.swing());
        verify(actor).swingItem();
        verify(target).attackEntityFrom(any(DamageSource.class), eq(1.0F));
    }

    @Test
    void swingAttacksPlayerHostTargetWithHeldItem() throws Exception {
        World world = world(0);
        EntityPlayerMP player = playerMP(ALICE, world);
        player.posX = 0.0D;
        player.posY = 64.0D;
        player.posZ = 0.0D;
        when(player.getLook(1.0F)).thenReturn(Vec3.createVectorHelper(0.0D, 0.0D, 1.0D));
        when(player.getEyeHeight()).thenReturn(0.0F);
        EntityLivingBase target = mock(EntityLivingBase.class);
        target.worldObj = world;
        target.isDead = false;
        target.posX = 0.0D;
        target.posY = 64.0D;
        target.posZ = 3.0D;
        when(target.getEyeHeight()).thenReturn(0.0F);
        when(world.getEntitiesWithinAABB(eq(EntityLivingBase.class), any(AxisAlignedBB.class)))
            .thenReturn(Arrays.asList(target));
        NeuralControlModuleTarget.setWearerResolverForTest(id -> player);
        Session session = playerSession(world, player);

        assertTrue(session.target.swing());
        verify(player).swingItem();
        verify(player).attackTargetEntityWithCurrentItem(target);
    }

    @Test
    void swingOptOutIsAnimationOnlyForPlayerAndMobHosts() throws Exception {
        Config.neuralControlSwingAttackEnabled = false;
        World world = world(0);
        EntityLiving actor = mock(EntityLiving.class);
        actor.worldObj = world;
        actor.isDead = false;
        actor.posX = 0.0D;
        actor.posY = 64.0D;
        actor.posZ = 0.0D;
        when(actor.getLook(1.0F)).thenReturn(Vec3.createVectorHelper(0.0D, 0.0D, 1.0D));
        when(actor.getEyeHeight()).thenReturn(0.0F);
        EntityLivingBase target = mock(EntityLivingBase.class);
        target.worldObj = world;
        target.isDead = false;
        target.posX = 0.0D;
        target.posY = 64.0D;
        target.posZ = 2.0D;
        when(world.getEntitiesWithinAABB(eq(EntityLivingBase.class), any(AxisAlignedBB.class)))
            .thenReturn(Arrays.asList(target));
        Session session = mobSession(actor, world);
        assertTrue(session.target.swing());
        verify(actor).swingItem();
        verify(target, never()).attackEntityFrom(any(DamageSource.class), anyFloat());

        EntityPlayerMP player = playerMP(ALICE, world);
        player.posX = 0.0D;
        player.posY = 64.0D;
        player.posZ = 0.0D;
        when(player.getLook(1.0F)).thenReturn(Vec3.createVectorHelper(0.0D, 0.0D, 1.0D));
        when(player.getEyeHeight()).thenReturn(0.0F);
        NeuralControlModuleTarget.setWearerResolverForTest(id -> player);
        Session playerSession = playerSession(world, player);
        assertTrue(playerSession.target.swing());
        verify(player, never()).attackTargetEntityWithCurrentItem(any(net.minecraft.entity.Entity.class));
    }

    @Test
    void swingSkipsInvulnerableAndOutOfReachTargets() throws Exception {
        World world = world(0);
        EntityLiving actor = mock(EntityLiving.class);
        actor.worldObj = world;
        actor.isDead = false;
        actor.posX = 0.0D;
        actor.posY = 64.0D;
        actor.posZ = 0.0D;
        when(actor.getLook(1.0F)).thenReturn(Vec3.createVectorHelper(0.0D, 0.0D, 1.0D));
        when(actor.getEyeHeight()).thenReturn(0.0F);
        EntityLivingBase invulnerable = mock(EntityLivingBase.class);
        invulnerable.worldObj = world;
        invulnerable.isDead = false;
        invulnerable.posX = 0.0D;
        invulnerable.posY = 64.0D;
        invulnerable.posZ = 2.0D;
        invulnerable.hurtResistantTime = 5;
        EntityLivingBase far = mock(EntityLivingBase.class);
        far.worldObj = world;
        far.isDead = false;
        far.posX = 0.0D;
        far.posY = 64.0D;
        far.posZ = 10.0D;
        when(world.getEntitiesWithinAABB(eq(EntityLivingBase.class), any(AxisAlignedBB.class)))
            .thenReturn(Arrays.asList(invulnerable, far));
        Session session = mobSession(actor, world);

        assertTrue(session.target.swing());
        verify(invulnerable, never()).attackEntityFrom(any(DamageSource.class), anyFloat());
        verify(far, never()).attackEntityFrom(any(DamageSource.class), anyFloat());
    }

    @Test
    void useOptOutIsAnimationOnly() throws Exception {
        Config.neuralControlUseWorldInteractionEnabled = false;
        World world = world(0);
        EntityPlayerMP player = playerMP(ALICE, world);
        ItemStack apple = new ItemStack(new ProbeUseItem(32));
        when(player.getHeldItem()).thenReturn(apple);
        NeuralControlModuleTarget.setWearerResolverForTest(id -> player);
        Session session = playerSession(world, player);

        assertTrue(session.target.use(40));
        verify(player).setItemInUse(eq(apple), eq(40));
        verify(player, never()).clearItemInUse();
    }

    @Test
    void useFinishesFoodImmediatelyWhenDurationCoversItemMaximum() throws Exception {
        World world = world(0);
        EntityPlayerMP player = playerMP(ALICE, world);
        ItemStack apple = new ItemStack(new ProbeUseItem(32), 1);
        player.inventory.mainInventory[0] = apple;
        player.inventory.currentItem = 0;
        when(player.getHeldItem()).thenReturn(apple);
        when(player.isUsingItem()).thenReturn(true);
        when(player.getItemInUse()).thenReturn(apple);
        NeuralControlModuleTarget.setWearerResolverForTest(id -> player);
        Session session = playerSession(world, player);

        assertTrue(session.target.use(40));
        verify(player).setItemInUse(eq(apple), eq(32));
        verify(player).clearItemInUse();
    }

    @Test
    void useSchedulesShortDurationAndCompletesOnServerTick() throws Exception {
        World world = world(0);
        EntityPlayerMP player = playerMP(ALICE, world);
        ItemStack apple = new ItemStack(new ProbeUseItem(32), 1);
        when(player.getHeldItem()).thenReturn(apple);
        NeuralControlModuleTarget.setWearerResolverForTest(id -> player);
        Session session = playerSession(world, player);

        assertTrue(session.target.use(10));
        verify(player).setItemInUse(eq(apple), eq(32));
        verify(player, never()).clearItemInUse();

        when(player.isUsingItem()).thenReturn(true);
        when(player.getItemInUse()).thenReturn(apple);
        clock.set(10);
        session.target.onServerTick(session.context);
        verify(player).clearItemInUse();
    }

    @Test
    void useImmediateRightClickForItemWithoutUseDuration() throws Exception {
        World world = world(0);
        EntityPlayerMP player = playerMP(ALICE, world);
        ProbeItem probe = new ProbeItem();
        ItemStack stack = new ItemStack(probe);
        when(player.getHeldItem()).thenReturn(stack);
        NeuralControlModuleTarget.setWearerResolverForTest(id -> player);
        Session session = playerSession(world, player);

        assertTrue(session.target.use(10));
        assertTrue(probe.rightClicked);
        verify(player, never()).setItemInUse(any(ItemStack.class), anyInt());
    }

    @Test
    void useImmediateBlockInteractionCallsOnItemUse() throws Exception {
        World world = world(0);
        EntityPlayerMP player = playerMP(ALICE, world);
        player.posX = 0.0D;
        player.posY = 64.0D;
        player.posZ = 0.0D;
        when(player.getLook(1.0F)).thenReturn(Vec3.createVectorHelper(0.0D, 0.0D, 1.0D));
        when(player.getEyeHeight()).thenReturn(0.0F);
        ProbeItem probe = new ProbeItem();
        ItemStack stack = new ItemStack(probe);
        when(player.getHeldItem()).thenReturn(stack);
        MovingObjectPosition hit = new MovingObjectPosition(1, 64, 0, 1, Vec3.createVectorHelper(1.5D, 64.5D, 0.5D));
        when(world.rayTraceBlocks(any(Vec3.class), any(Vec3.class), eq(false))).thenReturn(hit);
        net.minecraft.block.Block block = mock(net.minecraft.block.Block.class);
        when(block.isAir(any(), anyInt(), anyInt(), anyInt())).thenReturn(false);
        when(block.hasTileEntity(anyInt())).thenReturn(false);
        when(world.getBlock(1, 64, 0)).thenReturn(block);
        NeuralControlModuleTarget.setWearerResolverForTest(id -> player);
        Session session = playerSession(world, player);

        assertTrue(session.target.use(10));
        assertTrue(probe.blockUsed);
        verify(player, never()).setItemInUse(any(ItemStack.class), anyInt());
    }

    @Test
    void mobUseReturnsFalseWithEmptyHandAndRejectsUnsupportedItem() throws Exception {
        World world = world(0);
        EntityLiving living = mock(EntityLiving.class);
        living.worldObj = world;
        living.isDead = false;
        when(living.getHeldItem()).thenReturn(null);
        Session session = mobSession(living, world);
        assertFalse(session.target.use(10));
        when(living.getHeldItem()).thenReturn(new ItemStack(new ProbeItem()));
        LuaException error = org.junit.jupiter.api.Assertions
            .assertThrows(LuaException.class, () -> session.target.use(10));
        assertTrue(
            error.getMessage()
                .contains("not supported"));
    }

    private Session mobSession(EntityLiving entity, World world) {
        UUID hostId = UUID.randomUUID();
        int computerId = nextComputerId.getAndIncrement();
        NeuralComputer computer = new NeuralComputer(world, computerId, "neural_control", 1, hostId, ALICE);
        MobNeuralHost host = new MobNeuralHost(
            ALICE,
            "Alice",
            hostId,
            computerId,
            entity,
            TestNeuralModuleItems.neuralControlStack());
        host.attachComputer(computer);
        TestContext context = new TestContext(host, computer, world, ALICE.toString());
        NeuralControlModuleTarget target = (NeuralControlModuleTarget) new NeuralControlModuleDefinition()
            .createTarget(context);
        target.onActivate(context);
        return new Session(target, context);
    }

    private Session playerSession(World world, EntityPlayerMP player) {
        UUID hostId = UUID.randomUUID();
        int computerId = nextComputerId.getAndIncrement();
        NeuralComputer computer = new NeuralComputer(world, computerId, "neural_control", 1, hostId, ALICE);
        PlayerNeuralHost host = new PlayerNeuralHost(ALICE, hostId, computerId, "Alice");
        host.attachComputer(computer);
        TestContext context = new TestContext(host, computer, world, ALICE.toString());
        NeuralControlModuleTarget target = (NeuralControlModuleTarget) new NeuralControlModuleDefinition()
            .createTarget(context);
        target.onActivate(context);
        return new Session(target, context);
    }

    private static EntityPlayerMP playerMP(UUID uuid, World world) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        when(player.getUniqueID()).thenReturn(uuid);
        when(player.getCommandSenderName()).thenReturn("Alice");
        when(player.getHeldItem()).thenReturn(null);
        player.worldObj = world;
        player.inventory = mock(InventoryPlayer.class);
        player.inventory.mainInventory = new ItemStack[36];
        player.inventory.armorInventory = new ItemStack[4];
        player.isDead = false;
        return player;
    }

    private static World world(int dimension) {
        World world = mock(World.class);
        WorldProvider provider = mock(WorldProvider.class);
        provider.dimensionId = dimension;
        try {
            Field field = World.class.getDeclaredField("provider");
            field.setAccessible(true);
            field.set(world, provider);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not set test world provider", e);
        }
        world.loadedEntityList = new ArrayList<>();
        when(world.getTotalWorldTime()).thenReturn(0L);
        return world;
    }

    private static final class ProbeUseItem extends Item {

        private final int maxDuration;

        private ProbeUseItem(int maxDuration) {
            this.maxDuration = maxDuration;
        }

        @Override
        public int getMaxItemUseDuration(ItemStack stack) {
            return maxDuration;
        }
    }

    private static final class ProbeItem extends Item {

        private boolean rightClicked;
        private boolean blockUsed;

        @Override
        public ItemStack onItemRightClick(ItemStack stack, World world,
            net.minecraft.entity.player.EntityPlayer player) {
            rightClicked = true;
            return stack;
        }

        @Override
        public boolean onItemUse(ItemStack stack, net.minecraft.entity.player.EntityPlayer player, World world, int x,
            int y, int z, int side, float hitX, float hitY, float hitZ) {
            blockUsed = true;
            return true;
        }
    }

    private static final class Session {

        private final NeuralControlModuleTarget target;
        private final TestContext context;

        private Session(NeuralControlModuleTarget target, TestContext context) {
            this.target = target;
            this.context = context;
        }
    }

    private static final class TestContext implements NeuralModuleContext {

        private final NeuralHost host;
        private final NeuralComputer computer;
        private final World world;
        private final ItemStack moduleStack = TestNeuralModuleItems.neuralControlStack();
        private final String ownerId;
        private boolean active = true;

        private TestContext(NeuralHost host, NeuralComputer computer, World world, String ownerId) {
            this.host = host;
            this.computer = computer;
            this.world = world;
            this.ownerId = ownerId;
        }

        @Override
        public ItemStack getModuleStack() {
            return active ? moduleStack.copy() : null;
        }

        @Override
        public boolean updateModuleStack(ItemStack stack) {
            return false;
        }

        @Override
        public NeuralHost getHost() {
            return active ? host : null;
        }

        @Override
        public String getModuleId() {
            return NeuralControlModuleDefinition.ID;
        }

        @Override
        public String getOwnerId() {
            return active ? ownerId : null;
        }

        @Override
        public String getOwner() {
            return active ? "Alice" : null;
        }

        @Override
        public World getWorld() {
            return active ? world : null;
        }

        @Override
        public NeuralComputer getComputer() {
            return active ? computer : null;
        }

        @Override
        public boolean isActive() {
            return active;
        }

        @Override
        public int getMaxDataBytes() {
            return Config.neuralMaxModuleDataBytes;
        }

        @Override
        public NBTTagCompound getData() {
            return null;
        }

        @Override
        public boolean setData(NBTTagCompound data) {
            return false;
        }
    }
}
