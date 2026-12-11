package com.mrfuzzihead.fuzziperipherals.content.mfr;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import powercrystals.minefactoryreloaded.tile.machine.TileEntityAutoSpawner;

@PeripheralTypeId("mfr_auto_spawner")
@FeatureGroup("fuzziperipherals-mfr")
public final class MfrAutoSpawnerAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileEntityAutoSpawner.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_mfr_auto_spawner";
    }

    @ScriptCallable(
        name = "getSpawnExact",
        description = "Whether the spawner copies exact entity data.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean getSpawnExact(TileEntityAutoSpawner spawner) {
        return spawner.getSpawnExact();
    }

    @ScriptCallable(name = "setSpawnExact", description = "Set exact entity-copy spawning.")
    public void setSpawnExact(TileEntityAutoSpawner spawner,
        @Arg(name = "spawnExact", description = "Exact entity copying.") boolean spawnExact) {
        spawner.setSpawnExact(spawnExact);
    }
}
