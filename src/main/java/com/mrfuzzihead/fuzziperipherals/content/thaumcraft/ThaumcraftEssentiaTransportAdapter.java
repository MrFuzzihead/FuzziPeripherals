package com.mrfuzzihead.fuzziperipherals.content.thaumcraft;

import net.minecraftforge.common.util.ForgeDirection;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.IEssentiaTransport;

/** Read-only essentia transport state for tubes, jars, alembics, lamps and reservoirs. */
@Asynchronous
@PeripheralTypeId("thaumcraft_essentia")
@FeatureGroup("fuzziperipherals-thaumcraft")
public final class ThaumcraftEssentiaTransportAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return IEssentiaTransport.class;
    }

    @Override
    public String getSourceId() {
        return "thaumcraft_essentia_transport";
    }

    @ScriptCallable(
        name = "getEssentiaType",
        description = "Essentia tag available on a side, or an empty string.",
        returnTypes = { ReturnType.STRING })
    public String getEssentiaType(IEssentiaTransport transport,
        @Arg(name = "side", description = "Side to query, as a direction name or 0-5.") ForgeDirection side) {
        Aspect aspect = transport.getEssentiaType(side);
        return ThaumcraftAspectUtils.tag(aspect);
    }

    @ScriptCallable(
        name = "getEssentiaAmount",
        description = "Essentia amount available on a side.",
        returnTypes = { ReturnType.NUMBER })
    public int getEssentiaAmount(IEssentiaTransport transport,
        @Arg(name = "side", description = "Side to query, as a direction name or 0-5.") ForgeDirection side) {
        return transport.getEssentiaAmount(side);
    }

    @ScriptCallable(
        name = "getSuctionType",
        description = "Aspect tag a side is suctioning, or an empty string.",
        returnTypes = { ReturnType.STRING })
    public String getSuctionType(IEssentiaTransport transport,
        @Arg(name = "side", description = "Side to query, as a direction name or 0-5.") ForgeDirection side) {
        Aspect aspect = transport.getSuctionType(side);
        return ThaumcraftAspectUtils.tag(aspect);
    }

    @ScriptCallable(
        name = "getSuctionAmount",
        description = "Suction amount on a side.",
        returnTypes = { ReturnType.NUMBER })
    public int getSuctionAmount(IEssentiaTransport transport,
        @Arg(name = "side", description = "Side to query, as a direction name or 0-5.") ForgeDirection side) {
        return transport.getSuctionAmount(side);
    }

    @ScriptCallable(
        name = "getMinimumSuction",
        description = "Minimum suction required by this transport.",
        returnTypes = { ReturnType.NUMBER })
    public int getMinimumSuction(IEssentiaTransport transport) {
        return transport.getMinimumSuction();
    }

    @ScriptCallable(
        name = "isConnectable",
        description = "Whether a side can connect to essentia transport.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean isConnectable(IEssentiaTransport transport,
        @Arg(name = "side", description = "Side to query, as a direction name or 0-5.") ForgeDirection side) {
        return transport.isConnectable(side);
    }

    @ScriptCallable(
        name = "canInputFrom",
        description = "Whether a side can input essentia.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean canInputFrom(IEssentiaTransport transport,
        @Arg(name = "side", description = "Side to query, as a direction name or 0-5.") ForgeDirection side) {
        return transport.canInputFrom(side);
    }

    @ScriptCallable(
        name = "canOutputTo",
        description = "Whether a side can output essentia.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean canOutputTo(IEssentiaTransport transport,
        @Arg(name = "side", description = "Side to query, as a direction name or 0-5.") ForgeDirection side) {
        return transport.canOutputTo(side);
    }

    @ScriptCallable(
        name = "renderExtendedTube",
        description = "Whether this transport renders an extended tube.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean renderExtendedTube(IEssentiaTransport transport) {
        return transport.renderExtendedTube();
    }
}
