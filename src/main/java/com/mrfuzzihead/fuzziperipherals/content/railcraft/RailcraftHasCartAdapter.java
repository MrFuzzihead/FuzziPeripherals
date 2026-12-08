package com.mrfuzzihead.fuzziperipherals.content.railcraft;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;

import mods.railcraft.common.plugins.buildcraft.triggers.IHasCart;

/** Railcraft BuildCraft cart-presence trigger. */
@Asynchronous
@PeripheralTypeId("railcraft_has_cart")
@FeatureGroup("fuzziperipherals-railcraft")
public final class RailcraftHasCartAdapter implements IPeripheralAdapter {

    @Override
    public Class<?> getTargetClass() {
        return IHasCart.class;
    }

    @Override
    public String getSourceId() {
        return "fuzziperipherals_railcraft_has_cart";
    }

    @ScriptCallable(
        name = "hasCart",
        description = "Whether the block currently has a minecart.",
        returnTypes = { ReturnType.BOOLEAN })
    public boolean hasCart(IHasCart target) {
        return target.hasMinecart();
    }
}
