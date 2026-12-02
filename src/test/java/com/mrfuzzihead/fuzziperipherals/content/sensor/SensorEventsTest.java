package com.mrfuzzihead.fuzziperipherals.content.sensor;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.Collections;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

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

        verify(computer).queueEvent(eq("entity_enter"), any(Object[].class));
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

    private static ISensorEnvironment environment(World world) {
        ISensorEnvironment environment = mock(ISensorEnvironment.class);
        when(environment.getWorld()).thenReturn(world);
        when(environment.getLocation()).thenReturn(Vec3.createVectorHelper(0, 0, 0));
        when(environment.getSensorRange()).thenReturn(5);
        return environment;
    }
}
