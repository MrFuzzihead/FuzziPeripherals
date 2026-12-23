package com.mrfuzzihead.fuzziperipherals;

public class ClientProxy extends CommonProxy {

    @Override
    public void preInit(cpw.mods.fml.common.event.FMLPreInitializationEvent event) {
        super.preInit(event);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(new com.mrfuzzihead.fuzziperipherals.content.turtle.TurtleUpgradeIcons.Stitcher());
    }

    @Override
    public void init(cpw.mods.fml.common.event.FMLInitializationEvent event) {
        super.init(event);
        if (Config.itemSelectorEnabled) {
            int selectorRenderId = cpw.mods.fml.client.registry.RenderingRegistry.getNextAvailableRenderId();
            com.mrfuzzihead.fuzziperipherals.content.selector.BlockItemSelector.renderId = selectorRenderId;
            cpw.mods.fml.client.registry.RenderingRegistry.registerBlockHandler(
                selectorRenderId,
                new com.mrfuzzihead.fuzziperipherals.client.selector.TileItemSelectorBlockRenderer(selectorRenderId));
            cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(
                com.mrfuzzihead.fuzziperipherals.content.selector.TileItemSelector.class,
                new com.mrfuzzihead.fuzziperipherals.client.selector.TileItemSelectorRenderer());
            net.minecraftforge.common.MinecraftForge.EVENT_BUS
                .register(new com.mrfuzzihead.fuzziperipherals.client.selector.ItemSelectorSelectionHandler());
        }
        if (Config.glassesEnabled) {
            com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesNetwork
                .setClientSink(new com.mrfuzzihead.fuzziperipherals.client.glasses.ClientGlassesSink());
            com.mrfuzzihead.fuzziperipherals.client.glasses.GlassesClientEvents.register();
        }
        if (Config.neuralEnabled) {
            com.mrfuzzihead.fuzziperipherals.client.neural.NeuralKeyHandler.register();
            com.mrfuzzihead.fuzziperipherals.network.neural.NeuralNetwork.setNeuralControlClientSink(
                new com.mrfuzzihead.fuzziperipherals.client.neural.ClientNeuralControlSink());
            com.mrfuzzihead.fuzziperipherals.network.neural.NeuralNetwork.setAttachmentClientSink(
                new com.mrfuzzihead.fuzziperipherals.network.neural.NeuralNetwork.AttachmentClientSink() {

                    @Override
                    public void setAttachment(int entityId, boolean attached) {
                        com.mrfuzzihead.fuzziperipherals.client.neural.NeuralAttachmentClientState
                            .set(entityId, attached);
                    }
                });
            com.mrfuzzihead.fuzziperipherals.network.neural.NeuralNetwork.setLinkStateClientSink(
                new com.mrfuzzihead.fuzziperipherals.network.neural.NeuralNetwork.LinkStateClientSink() {

                    @Override
                    public void setSnapshot(
                        com.mrfuzzihead.fuzziperipherals.content.neural.NeuralLinkSnapshot snapshot) {
                        com.mrfuzzihead.fuzziperipherals.client.neural.ClientNeuralLinkState.setSnapshot(snapshot);
                    }
                });
            net.minecraftforge.common.MinecraftForge.EVENT_BUS
                .register(new com.mrfuzzihead.fuzziperipherals.client.neural.MobNeuralInterfaceRenderer());
        }
        if (Config.neuralEnabled
            && com.mrfuzzihead.fuzziperipherals.content.neural.BaublesNeuralCompat.isExpandedAvailable()) {
            net.minecraftforge.common.MinecraftForge.EVENT_BUS
                .register(new com.mrfuzzihead.fuzziperipherals.client.neural.BaublesNeuralRenderer());
        }
        if (cpw.mods.fml.common.Loader.isModLoaded("NotEnoughItems")) {
            com.mrfuzzihead.fuzziperipherals.client.nei.NeiIntegration.register();
        }
        if (com.mrfuzzihead.fuzziperipherals.Config.turtleRidableEnabled) {
            cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
                com.mrfuzzihead.fuzziperipherals.content.turtle.RidableTurtleEntity.class,
                new com.mrfuzzihead.fuzziperipherals.client.turtle.RenderRidableTurtle());
        }
    }
}
