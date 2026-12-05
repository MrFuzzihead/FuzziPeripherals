package com.mrfuzzihead.fuzziperipherals;

public class ClientProxy extends CommonProxy {

    @Override
    public void init(cpw.mods.fml.common.event.FMLInitializationEvent event) {
        super.init(event);
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(
            com.mrfuzzihead.fuzziperipherals.content.selector.TileItemSelector.class,
            new com.mrfuzzihead.fuzziperipherals.client.selector.TileItemSelectorRenderer());
    }
}
