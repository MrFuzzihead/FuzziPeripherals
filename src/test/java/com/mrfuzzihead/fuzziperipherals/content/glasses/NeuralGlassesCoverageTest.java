package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.neural.ItemNeuralInterface;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralComputers;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralHostManager;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralNbt;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralSlot;
import com.mrfuzzihead.fuzziperipherals.content.neural.NeuralSlots;

/** Focused edge coverage for the N4 resolver, expected-id registry and shared binding entry points. */
class NeuralGlassesCoverageTest {

    private boolean oldCore;
    private boolean oldAdapters;
    private boolean oldNeural;
    private boolean oldAudit;

    @BeforeEach
    void setUp() {
        oldCore = Config.coreEnabled;
        oldAdapters = Config.adaptersEnabled;
        oldNeural = Config.neuralEnabled;
        oldAudit = Config.neuralAuditLog;
        Config.coreEnabled = true;
        Config.adaptersEnabled = true;
        Config.neuralEnabled = true;
        Config.neuralAuditLog = false;
        NeuralHostManager.resetForTest();
        NeuralComputers.reset();
        ComputerHostResolver.resetForTest();
        NeuralSlots.setActive(availableSlot());
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        GlassesServerEvents.reset();
    }

    @AfterEach
    void tearDown() {
        NeuralHostManager.resetForTest();
        NeuralComputers.reset();
        ComputerHostResolver.resetForTest();
        NeuralSlots.resetForTest();
        GlassesSlots.setActive(null);
        GlassesHostRegistry.clear();
        ComputerGlassesHosts.clear();
        GlassesServerEvents.reset();
        Config.coreEnabled = oldCore;
        Config.adaptersEnabled = oldAdapters;
        Config.neuralEnabled = oldNeural;
        Config.neuralAuditLog = oldAudit;
    }

    @Test
    void hostResolverRejectsInvalidNullAndThrowingResolvers() {
        assertFalse(ComputerHostResolver.isNeuralComputer(0));
        assertFalse(ComputerHostResolver.isNeuralComputer(-1));
        ComputerHostResolver.registerNeuralResolver(null);
        assertFalse(ComputerHostResolver.isNeuralComputer(34));

        ComputerHostResolver.registerNeuralResolver(id -> { throw new IllegalStateException("resolver failed"); });
        assertFalse(ComputerHostResolver.isNeuralComputer(34));

        ComputerHostResolver.registerNeuralResolver(id -> id == 34);
        assertTrue(ComputerHostResolver.isNeuralComputer(34));
        assertFalse(ComputerHostResolver.isNeuralComputer(35));
    }

    @Test
    void expectedComputerRegistryIgnoresInvalidIdsAndResets() {
        NeuralComputers.expect(0);
        NeuralComputers.expect(-3);
        NeuralComputers.expect(34);
        assertEquals(1, NeuralComputers.size());
        assertFalse(NeuralComputers.isExpected(0));
        assertFalse(NeuralComputers.isExpected(-3));
        assertTrue(NeuralComputers.isExpected(34));

        NeuralComputers.clear(0);
        NeuralComputers.clear(34);
        assertEquals(0, NeuralComputers.size());
        assertFalse(NeuralComputers.isExpected(34));

        NeuralComputers.expect(1);
        NeuralComputers.expect(2);
        NeuralComputers.reset();
        assertEquals(0, NeuralComputers.size());
    }

    @Test
    void sharedBindingRejectsWrongItemTypesAndMissingActorIdentity() {
        World world = mock(World.class);
        EntityPlayer player = mock(EntityPlayer.class);
        when(player.getUniqueID()).thenReturn(UUID.fromString("aaaaaaaa-1111-2222-3333-444444444444"));
        ItemStack glasses = new ItemStack(new ItemGlasses());
        ItemStack neural = new ItemStack(new ItemNeuralInterface());
        NeuralNbt.setOwner(neural, player.getUniqueID());
        NeuralNbt.setHostId(neural, UUID.randomUUID());
        NeuralNbt.setComputerId(neural, 34);

        assertFalse(NeuralGlassesBinding.tryBind(null, world, glasses, neural));
        assertFalse(NeuralGlassesBinding.tryBind(player, null, glasses, neural));
        World remote = mock(World.class);
        remote.isRemote = true;
        assertFalse(NeuralGlassesBinding.tryBind(player, remote, glasses, neural));
        assertFalse(NeuralGlassesBinding.tryBind(player, world, null, neural));
        assertFalse(NeuralGlassesBinding.tryBind(player, world, new ItemStack(Items.stick), neural));
        assertFalse(NeuralGlassesBinding.tryBind(player, world, glasses, null));
        assertFalse(NeuralGlassesBinding.tryBind(player, world, glasses, new ItemStack(Items.stick)));
        assertEquals(0, ComputerBinding.getComputerId(glasses));

        EntityPlayer noIdentity = mock(EntityPlayer.class);
        when(noIdentity.getUniqueID()).thenReturn(null);
        assertTrue(NeuralGlassesBinding.tryBind(noIdentity, world, glasses, neural));
        assertEquals(0, ComputerBinding.getComputerId(glasses));
        verify(noIdentity).addChatMessage(any(IChatComponent.class));

        NeuralHostManager.auditLink("test", player.getUniqueID(), "detail");
    }

    @Test
    void bindingRefreshesCurrentAndPreviouslyLinkedNeuralHosts() {
        World world = mock(World.class);
        EntityPlayer player = mock(EntityPlayer.class);
        when(player.getUniqueID()).thenReturn(UUID.fromString("bbbbbbbb-1111-2222-3333-444444444444"));
        ItemStack glasses = new ItemStack(new ItemGlasses());
        TerminalId.set(glasses, 777L);
        ComputerBinding.bind(glasses, 500);
        ItemStack neural = new ItemStack(new ItemNeuralInterface());
        NeuralNbt.setOwner(neural, player.getUniqueID());
        NeuralNbt.setHostId(neural, UUID.randomUUID());
        NeuralNbt.setComputerId(neural, 600);
        ComputerGlassesHosts.register(new NeuralComputerGlassesHost(500));
        ComputerGlassesHosts.register(new NeuralComputerGlassesHost(600));
        NeuralHostManager.setPlayerSourceForTest(java.util.Collections::emptyList);

        assertTrue(NeuralGlassesBinding.tryBind(player, world, glasses, neural));
        assertEquals(600, ComputerBinding.getComputerId(glasses));
        assertEquals(777L, TerminalId.get(glasses));
    }

    private static NeuralSlot availableSlot() {
        return new NeuralSlot() {

            @Override
            public ItemStack get(EntityPlayer player) {
                return null;
            }

            @Override
            public void set(EntityPlayer player, ItemStack stack) {}

            @Override
            public String getName() {
                return "brain";
            }

            @Override
            public boolean isAvailable() {
                return true;
            }
        };
    }
}
