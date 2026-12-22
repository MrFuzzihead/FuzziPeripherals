package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

class MobNeuralSlotTest {

    private static final UUID ALICE = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID BOB = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

    @Test
    void eligibilityAllowsNonPlayerEntitiesIncludingChildrenAndNonLiving() {
        assertFalse(MobNeuralSlot.isEligible(null));
        assertFalse(MobNeuralSlot.isEligible(mock(EntityPlayer.class)));

        EntityPig child = mock(EntityPig.class);
        when(child.isChild()).thenReturn(true);
        assertTrue(MobNeuralSlot.isEligible(child));
        assertTrue(MobNeuralSlot.isEligible(mock(EntityItem.class)));
        assertTrue(MobNeuralSlot.isEligible(mock(Entity.class)));
    }

    @Test
    void ownerCompatibilityRespectsEntityOwnableAndTamedHorseOwners() {
        EntityPlayer alice = mock(EntityPlayer.class);
        EntityPlayer bob = mock(EntityPlayer.class);
        when(alice.getUniqueID()).thenReturn(ALICE);
        when(bob.getUniqueID()).thenReturn(BOB);
        Entity plain = mock(Entity.class);

        assertFalse(MobNeuralSlot.isOwnerCompatible(null, alice));
        assertFalse(MobNeuralSlot.isOwnerCompatible(plain, (EntityPlayer) null));
        assertFalse(MobNeuralSlot.isOwnerCompatible(plain, mock(EntityPlayer.class)));
        assertTrue(MobNeuralSlot.isOwnerCompatible(plain, alice));
        assertTrue(MobNeuralSlot.isOwnerCompatible(plain, ALICE));
        assertFalse(MobNeuralSlot.isOwnerCompatible(plain, (UUID) null));

        EntityWolf wolf = mock(EntityWolf.class);
        when(wolf.func_152113_b()).thenReturn(BOB.toString());
        assertFalse(MobNeuralSlot.isOwnerCompatible(wolf, alice));
        assertFalse(MobNeuralSlot.isOwnerCompatible(wolf, ALICE));
        assertTrue(MobNeuralSlot.isOwnerCompatible(wolf, bob));
        assertTrue(MobNeuralSlot.isOwnerCompatible(wolf, BOB));

        EntityWolf untamed = mock(EntityWolf.class);
        when(untamed.func_152113_b()).thenReturn("");
        assertTrue(MobNeuralSlot.isOwnerCompatible(untamed, alice));

        EntityHorse horse = mock(EntityHorse.class);
        when(horse.isTame()).thenReturn(true);
        when(horse.func_152119_ch()).thenReturn(BOB.toString());
        assertFalse(MobNeuralSlot.isOwnerCompatible(horse, alice));
        assertTrue(MobNeuralSlot.isOwnerCompatible(horse, bob));

        EntityHorse wildHorse = mock(EntityHorse.class);
        when(wildHorse.isTame()).thenReturn(false);
        when(wildHorse.func_152119_ch()).thenReturn(BOB.toString());
        assertTrue(MobNeuralSlot.isOwnerCompatible(wildHorse, alice));
    }

    @Test
    void saveGetClearRoundTripPreservesModuleNbtAndReturnsDefensiveCopy() {
        Entity entity = mock(Entity.class);
        NBTTagCompound data = new NBTTagCompound();
        when(entity.getEntityData()).thenReturn(data);

        assertNull(MobNeuralSlot.get(null));
        assertNull(MobNeuralSlot.get(entity));
        assertFalse(MobNeuralSlot.has(entity));
        assertFalse(MobNeuralSlot.save(null, TestNeuralInterfaceItems.stack()));
        assertFalse(MobNeuralSlot.save(entity, null));
        assertFalse(MobNeuralSlot.save(entity, new ItemStack(net.minecraft.init.Items.stick)));

        ItemStack oversized = TestNeuralInterfaceItems.stack();
        oversized.stackSize = 2;
        assertFalse(MobNeuralSlot.save(entity, oversized));

        ItemStack stack = TestNeuralInterfaceItems.stack();
        NeuralNbt.setOwner(stack, ALICE);
        NeuralNbt.setOwnerName(stack, "Alice");
        NeuralNbt.setComputerId(stack, 42);
        NBTTagCompound moduleData = new NBTTagCompound();
        moduleData.setString("value", "mob-slot");
        assertTrue(NeuralModuleStorage.install(stack, "test:mobslot", null, moduleData));

        assertTrue(MobNeuralSlot.save(entity, stack));
        assertTrue(data.hasKey(MobNeuralSlot.TAG_HOST, 10));
        assertTrue(MobNeuralSlot.has(entity));

        ItemStack loaded = MobNeuralSlot.get(entity);
        assertNotNull(loaded);
        assertNotSame(stack, loaded);
        assertEquals(TestNeuralInterfaceItems.ITEM, loaded.getItem());
        assertEquals(1, loaded.stackSize);
        assertEquals(ALICE, NeuralNbt.getOwner(loaded));
        assertEquals("Alice", NeuralNbt.getOwnerName(loaded));
        assertEquals(42, NeuralNbt.getComputerId(loaded));
        assertEquals(
            "mob-slot",
            NeuralModuleStorage.getData(loaded, "test:mobslot")
                .getString("value"));
        assertEquals(
            stack.getTagCompound()
                .toString(),
            loaded.getTagCompound()
                .toString());

        // Mutating the returned copy (including its nested NBT) must not mutate stored entity data.
        NeuralNbt.setLabel(loaded, "Mutated");
        assertNull(NeuralNbt.getLabel(MobNeuralSlot.get(entity)));

        MobNeuralSlot.clear(entity);
        assertFalse(MobNeuralSlot.has(entity));
        assertNull(MobNeuralSlot.get(entity));
        assertFalse(data.hasKey(MobNeuralSlot.TAG_HOST));
        MobNeuralSlot.clear(null);
        MobNeuralSlot.clear(mock(Entity.class));
    }

    @Test
    void malformedOrWrongItemStoredStacksAreRejected() {
        Entity entity = mock(Entity.class);
        NBTTagCompound data = new NBTTagCompound();
        when(entity.getEntityData()).thenReturn(data);
        when(mock(Entity.class).getEntityData()).thenReturn(null);

        NBTTagCompound host = new NBTTagCompound();
        data.setTag(MobNeuralSlot.TAG_HOST, host);
        assertNull(MobNeuralSlot.get(entity));

        NBTTagCompound wrongStack = new NBTTagCompound();
        new ItemStack(net.minecraft.init.Items.stick).writeToNBT(wrongStack);
        host.setTag(MobNeuralSlot.TAG_STACK, wrongStack);
        data.setTag(MobNeuralSlot.TAG_HOST, host);
        assertNull(MobNeuralSlot.get(entity));

        NBTTagCompound oversizedTag = new NBTTagCompound();
        ItemStack oversized = TestNeuralInterfaceItems.stack();
        oversized.stackSize = 2;
        oversized.writeToNBT(oversizedTag);
        host.setTag(MobNeuralSlot.TAG_STACK, oversizedTag);
        data.setTag(MobNeuralSlot.TAG_HOST, host);
        assertNull(MobNeuralSlot.get(entity));

        Entity noData = mock(Entity.class);
        when(noData.getEntityData()).thenReturn(null);
        assertFalse(MobNeuralSlot.save(noData, TestNeuralInterfaceItems.stack()));
        assertNull(MobNeuralSlot.get(noData));
        MobNeuralSlot.clear(noData);
    }

    @Test
    void controlledByRequiresMatchingOwnerAndOwnerCompatibleEntity() {
        Entity plain = mock(Entity.class);
        when(plain.getEntityData()).thenReturn(new NBTTagCompound());
        EntityPlayer alice = mock(EntityPlayer.class);
        EntityPlayer bob = mock(EntityPlayer.class);
        when(alice.getUniqueID()).thenReturn(ALICE);
        when(bob.getUniqueID()).thenReturn(BOB);

        assertFalse(MobNeuralSlot.isControlledBy(null, alice));
        assertFalse(MobNeuralSlot.isControlledBy(plain, null));
        assertFalse(MobNeuralSlot.isControlledBy(plain, mock(EntityPlayer.class)));
        assertFalse(MobNeuralSlot.isControlledBy(plain, alice));

        ItemStack stack = TestNeuralInterfaceItems.stack();
        NeuralNbt.setOwner(stack, ALICE);
        assertTrue(MobNeuralSlot.save(plain, stack));
        assertTrue(MobNeuralSlot.isControlledBy(plain, alice));
        assertFalse(MobNeuralSlot.isControlledBy(plain, bob));

        EntityWolf wolf = mock(EntityWolf.class);
        when(wolf.getEntityData()).thenReturn(new NBTTagCompound());
        when(wolf.func_152113_b()).thenReturn(BOB.toString());
        assertTrue(MobNeuralSlot.save(wolf, stack));
        assertFalse(MobNeuralSlot.isControlledBy(wolf, alice));
    }
}
