package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.common.tiles.TileVisRelay;

/** Vis relay attunement, range and orientation. */
@Asynchronous
@PeripheralTypeId("thaumcraft_vis_relay")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftVisRelayAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileVisRelay.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_thaumcraft_vis_relay";
    }

    @ScriptCallable(name = "getAttunement", description = "Relay attunement.", returnTypes = { ReturnType.NUMBER })
    public int getAttunement(TileVisRelay relay) {
        return relay.getAttunement();
    }

    @ScriptCallable(name = "getRange", description = "Relay link range.", returnTypes = { ReturnType.NUMBER })
    public int getRange(TileVisRelay relay) {
        return relay.getRange();
    }

    @ScriptCallable(
        name = "isSource",
        description = "Whether the relay is a vis source.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isSource(TileVisRelay relay) {
        return relay.isSource();
    }

    @ScriptCallable(name = "getColor", description = "Relay colour id.", returnTypes = { ReturnType.NUMBER })
    public int getColor(TileVisRelay relay) {
        return relay.color & 0xFF;
    }

    @ScriptCallable(name = "getOrientation", description = "Relay orientation.", returnTypes = { ReturnType.NUMBER })
    public int getOrientation(TileVisRelay relay) {
        return relay.orientation;
    }
}
