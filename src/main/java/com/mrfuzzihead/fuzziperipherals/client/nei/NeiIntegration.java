package com.mrfuzzihead.fuzziperipherals.client.nei;

import codechicken.nei.api.API;

public final class NeiIntegration {

    private NeiIntegration() {}

    public static void register() {
        API.registerRecipeHandler(new TurtleUpgradeRecipeHandler());
        API.registerUsageHandler(new TurtleUpgradeRecipeHandler());
    }
}
