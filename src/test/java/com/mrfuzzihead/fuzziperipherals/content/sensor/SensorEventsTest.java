package com.mrfuzzihead.fuzziperipherals.content.sensor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.peripheral.IComputerAccess;

class SensorEventsTest {

    private boolean oldEntityEvents;
    private boolean oldPlayerEvents;

    @BeforeEach
    void enableEvents() {
        oldEntityEvents = Config.sensorEntityEvents;
        oldPlayerEvents = Config.sensorPlayerEvents;
        Config.sensorEntityEvents = true;
        Config.sensorPlayerEvents = false;
    }

    @AfterEach
    void restoreEvents() {
        Config.sensorEntityEvents = oldEntityEvents;
        Config.sensorPlayerEvents = oldPlayerEvents;
    }

    @Test
    void firstTickIsABaselineAndSecondTickQueuesEnter() throws Exception {
        World world = mock(World.class);
        ISensorEnvironment environment = environment(world);
        IComputerAccess computer = mock(IComputerAccess.class);
        SensorEvents.attach(environment, computer);

        SensorEvents.tick(environment);

        EntityLivingBase entity = mock(EntityLivingBase.class);
        when(entity.getEntityId()).thenReturn(7);
        when(entity.getCommandSenderName()).thenReturn("Pig");
        when(entity.isEntityAlive()).thenReturn(true);
        setPosition(entity, 2.0D, 0.5D, 0.5D);

        when(world.getEntitiesWithinAABB(eq(EntityLivingBase.class), any(AxisAlignedBB.class)))
            .thenReturn(Collections.singletonList(entity));
        when(world.getEntityByID(7)).thenReturn(entity);

        SensorEvents.tick(environment);

        ArgumentCaptor<Object[]> arguments = ArgumentCaptor.forClass(Object[].class);
        verify(computer).queueEvent(eq("entity_enter"), arguments.capture());
        assertEquals(7, arguments.getValue()[0]);
        assertEquals("mob", arguments.getValue()[1]);
        assertEquals("Pig", arguments.getValue()[2]);
        org.junit.jupiter.api.Assertions.assertTrue(((Number) arguments.getValue()[3]).doubleValue() > 0.0D);
    }

    private static void setPosition(Entity entity, double x, double y, double z) throws Exception {
        setField(entity, "posX", x);
        setField(entity, "posY", y);
        setField(entity, "posZ", z);
    }

    private static void setField(Entity entity, String name, double value) throws Exception {
        Field field = Entity.class.getDeclaredField(name);
        field.setAccessible(true);
        field.setDouble(entity, value);
    }

    @Test
    void firstTickWithAnExistingEntityIsABaselineAndDoesNotQueueEnter() throws Exception {
        World world = mock(World.class);
        ISensorEnvironment environment = environment(world);
        IComputerAccess computer = mock(IComputerAccess.class);
        SensorEvents.attach(environment, computer);
        EntityLivingBase entity = entity(world, 11, "Pig", 2.0D);
        when(world.getEntitiesWithinAABB(eq(EntityLivingBase.class), any(AxisAlignedBB.class)))
            .thenReturn(Collections.singletonList(entity));

        SensorEvents.tick(environment);
        SensorEvents.tick(environment);

        verify(computer, never()).queueEvent(eq("entity_enter"), any(Object[].class));
    }

    @Test
    void secondTickQueuesEntityLeave() throws Exception {
        World world = mock(World.class);
        ISensorEnvironment environment = environment(world);
        IComputerAccess computer = mock(IComputerAccess.class);
        SensorEvents.attach(environment, computer);
        EntityLivingBase entity = entity(world, 12, "Pig", 2.0D);
        when(world.getEntitiesWithinAABB(eq(EntityLivingBase.class), any(AxisAlignedBB.class)))
            .thenReturn(Collections.singletonList(entity));
        SensorEvents.tick(environment);

        when(world.getEntitiesWithinAABB(eq(EntityLivingBase.class), any(AxisAlignedBB.class)))
            .thenReturn(Collections.emptyList());
        SensorEvents.tick(environment);

        ArgumentCaptor<Object[]> arguments = ArgumentCaptor.forClass(Object[].class);
        verify(computer).queueEvent(eq("entity_leave"), arguments.capture());
        assertEquals(12, arguments.getValue()[0]);
        assertEquals("mob", arguments.getValue()[1]);
    }

    @Test
    void playerEnterAndLeaveAreQueued() throws Exception {
        Config.sensorEntityEvents = false;
        Config.sensorPlayerEvents = true;
        World world = mock(World.class);
        ISensorEnvironment environment = environment(world);
        IComputerAccess computer = mock(IComputerAccess.class);
        SensorEvents.attach(environment, computer);
        EntityPlayer player = player(world, "Alice", 2.0D);
        when(world.getEntitiesWithinAABB(eq(EntityLivingBase.class), any(AxisAlignedBB.class)))
            .thenReturn(Collections.emptyList());
        SensorEvents.tick(environment);

        when(world.getEntitiesWithinAABB(eq(EntityLivingBase.class), any(AxisAlignedBB.class)))
            .thenReturn(Collections.singletonList(player));
        SensorEvents.tick(environment);

        when(world.getEntitiesWithinAABB(eq(EntityLivingBase.class), any(AxisAlignedBB.class)))
            .thenReturn(Collections.emptyList());
        SensorEvents.tick(environment);

        ArgumentCaptor<Object[]> enter = ArgumentCaptor.forClass(Object[].class);
        ArgumentCaptor<Object[]> leave = ArgumentCaptor.forClass(Object[].class);
        verify(computer).queueEvent(eq("player_enter"), enter.capture());
        verify(computer).queueEvent(eq("player_leave"), leave.capture());
        assertEquals("Alice", enter.getValue()[0]);
        assertEquals("Alice", leave.getValue()[0]);
        assertEquals(
            UUID.nameUUIDFromBytes("Alice".getBytes())
                .toString(),
            enter.getValue()[1]);
    }

    @Test
    void detachStopsEventTracking() throws Exception {
        World world = mock(World.class);
        ISensorEnvironment environment = environment(world);
        IComputerAccess computer = mock(IComputerAccess.class);
        SensorEvents.attach(environment, computer);
        SensorEvents.tick(environment);
        SensorEvents.detach(environment, computer);

        EntityLivingBase entity = entity(world, 13, "Pig", 2.0D);
        when(world.getEntitiesWithinAABB(eq(EntityLivingBase.class), any(AxisAlignedBB.class)))
            .thenReturn(Collections.singletonList(entity));
        SensorEvents.tick(environment);

        verify(computer, never()).queueEvent(eq("entity_enter"), any(Object[].class));
    }

    @Test
    void eventFlagsDisabledMeansNoTracking() throws Exception {
        Config.sensorEntityEvents = false;
        Config.sensorPlayerEvents = false;
        World world = mock(World.class);
        ISensorEnvironment environment = environment(world);
        IComputerAccess computer = mock(IComputerAccess.class);
        SensorEvents.attach(environment, computer);
        EntityLivingBase entity = entity(world, 14, "Pig", 2.0D);
        when(world.getEntitiesWithinAABB(eq(EntityLivingBase.class), any(AxisAlignedBB.class)))
            .thenReturn(Collections.singletonList(entity));

        SensorEvents.tick(environment);
        SensorEvents.tick(environment);

        verify(computer, never()).queueEvent(any(), any(Object[].class));
    }

    @Test
    void hasLivingEntityCanRequirePlayers() throws Exception {
        World world = mock(World.class);
        ISensorEnvironment environment = environment(world);
        EntityLivingBase pig = entity(world, 15, "Pig", 2.0D);
        when(world.getEntitiesWithinAABB(eq(EntityLivingBase.class), any(AxisAlignedBB.class)))
            .thenReturn(Collections.singletonList(pig));
        org.junit.jupiter.api.Assertions.assertTrue(SensorEvents.hasLivingEntity(environment, false));
        org.junit.jupiter.api.Assertions.assertFalse(SensorEvents.hasLivingEntity(environment, true));
    }

    private static EntityLivingBase entity(World world, int id, String name, double x) throws Exception {
        EntityLivingBase entity = mock(EntityLivingBase.class);
        when(entity.getEntityId()).thenReturn(id);
        when(entity.getCommandSenderName()).thenReturn(name);
        when(entity.isEntityAlive()).thenReturn(true);
        setPosition(entity, x, 0.5D, 0.5D);
        when(world.getEntityByID(id)).thenReturn(entity);
        return entity;
    }

    private static EntityPlayer player(World world, String name, double x) throws Exception {
        EntityPlayer player = mock(EntityPlayer.class);
        when(player.getUniqueID()).thenReturn(UUID.nameUUIDFromBytes(name.getBytes()));
        when(player.getCommandSenderName()).thenReturn(name);
        when(player.isEntityAlive()).thenReturn(true);
        setPosition(player, x, 0.5D, 0.5D);
        return player;
    }

    private static ISensorEnvironment environment(World world) {
        ISensorEnvironment environment = mock(ISensorEnvironment.class);
        when(environment.getWorld()).thenReturn(world);
        when(environment.getLocation()).thenReturn(Vec3.createVectorHelper(0, 0, 0));
        when(environment.getSensorRange()).thenReturn(5);
        return environment;
    }
}
