package com.mrfuzzihead.fuzziperipherals.core.generic;

import net.minecraft.tileentity.TileEntityMobSpawner;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

@Asynchronous
@PeripheralTypeId("mob_spawner")
@FeatureGroup("fuzziperipherals-vanilla")
public final class MobSpawnerAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileEntityMobSpawner.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_vanilla_mob_spawner";
    }

    @ScriptCallable(
        name = "getSpawningMobName",
        description = "Get the entity name this spawner is configured to spawn.",
        returnTypes = { ReturnType.STRING })
    public String getSpawningMobName(TileEntityMobSpawner spawner) {
        return spawner.func_145881_a()
            .getEntityNameToSpawn();
    }
}
