package com.mrfuzzihead.fuzziperipherals.content.mfr;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import powercrystals.minefactoryreloaded.tile.machine.TileEntityAutoEnchanter;

@PeripheralTypeId("mfr_auto_enchanter")
@FeatureGroup("fuzziperipherals-mfr")
public final class MfrAutoEnchanterAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileEntityAutoEnchanter.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_mfr_auto_enchanter";
    }

    @ScriptCallable(
        name = "getTargetLevel",
        description = "Target enchantment level.",
        returnTypes = { ReturnType.NUMBER })
    public int getTargetLevel(TileEntityAutoEnchanter enchanter) {
        return enchanter.getTargetLevel();
    }

    @ScriptCallable(name = "setTargetLevel", description = "Set target enchantment level.")
    public void setTargetLevel(TileEntityAutoEnchanter enchanter,
        @Arg(name = "level", description = "Enchantment level.") int level) {
        enchanter.setTargetLevel(level);
    }
}
