package com.mrfuzzihead.fuzziperipherals.content.mfr;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import powercrystals.minefactoryreloaded.tile.machine.TileEntityEjector;

@PeripheralTypeId("mfr_ejector")
@FeatureGroup("fuzziperipherals-mfr")
public final class MfrEjectorAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return TileEntityEjector.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_mfr_ejector";
    }

    @ScriptCallable(
        name = "getIsWhitelist",
        description = "Whether the ejector uses a whitelist.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean getIsWhitelist(TileEntityEjector ejector) {
        return ejector.getIsWhitelist();
    }

    @ScriptCallable(name = "setIsWhitelist", description = "Set whitelist mode.")
    public void setIsWhitelist(TileEntityEjector ejector,
        @Arg(name = "whitelist", description = "Whitelist mode.") boolean whitelist) {
        ejector.setIsWhitelist(whitelist);
    }

    @ScriptCallable(name = "getMatchNBT", description = "Whether NBT must match.", returnTypes = { ReturnType.BOOLEAN })
    public boolean getMatchNBT(TileEntityEjector ejector) {
        return ejector.getIsNBTMatch();
    }

    @ScriptCallable(name = "setMatchNBT", description = "Set NBT matching.")
    public void setMatchNBT(TileEntityEjector ejector,
        @Arg(name = "matchNBT", description = "NBT matching.") boolean matchNBT) {
        ejector.setIsNBTMatch(matchNBT);
    }

    @ScriptCallable(
        name = "getMatchMeta",
        description = "Whether metadata must match.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean getMatchMeta(TileEntityEjector ejector) {
        // MFR's getIsIDMatch returns _ignoreDamage, the inverse of the GUI "match damage" button.
        return !ejector.getIsIDMatch();
    }

    @ScriptCallable(name = "setMatchMeta", description = "Set metadata matching.")
    public void setMatchMeta(TileEntityEjector ejector,
        @Arg(name = "matchMeta", description = "Metadata matching.") boolean matchMeta) {
        ejector.setIsIDMatch(!matchMeta);
    }
}
