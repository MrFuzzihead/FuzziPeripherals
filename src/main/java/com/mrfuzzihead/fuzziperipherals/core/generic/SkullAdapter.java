package com.mrfuzzihead.fuzziperipherals.core.generic;

import net.minecraft.tileentity.TileEntitySkull;

import com.mojang.authlib.GameProfile;
import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

@Asynchronous
@PeripheralTypeId("skull")
@FeatureGroup("fuzziperipherals-vanilla")
public final class SkullAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileEntitySkull.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_vanilla_skull";
    }

    @ScriptCallable(name = "getType", description = "Get the skull type id.", returnTypes = { ReturnType.NUMBER })
    public int getType(TileEntitySkull skull) {
        return skull.func_145904_a();
    }

    @ScriptCallable(
        name = "getPlayer",
        description = "Get the player name for a player skull, or nil.",
        returnTypes = { ReturnType.STRING })
    public String getPlayer(TileEntitySkull skull) {
        GameProfile profile = skull.func_152108_a();
        return profile == null ? null : profile.getName();
    }
}
