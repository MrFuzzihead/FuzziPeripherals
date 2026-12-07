package com.mrfuzzihead.fuzziperipherals;

import net.minecraft.world.World;
import net.minecraftforge.common.ForgeChunkManager;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;

@Mod(
    modid = FuzziPeripherals.MODID,
    version = Tags.VERSION,
    name = "FuzziPeripherals",
    dependencies = "required-after:ComputerCraft@[3.5.0,)",
    acceptedMinecraftVersions = "[1.7.10]",
    guiFactory = "com.mrfuzzihead.fuzziperipherals.client.FuzziConfigGuiFactory")
public class FuzziPeripherals {

    public static final String MODID = "fuzziperipherals";
    public static final Logger LOG = LogManager.getLogger(MODID);

    @Mod.Instance(MODID)
    public static FuzziPeripherals instance;

    @SidedProxy(
        clientSide = "com.mrfuzzihead.fuzziperipherals.ClientProxy",
        serverSide = "com.mrfuzzihead.fuzziperipherals.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        ForgeChunkManager.setForcedChunkLoadingCallback(this, new ForgeChunkManager.LoadingCallback() {

            @Override
            public void ticketsLoaded(java.util.List<ForgeChunkManager.Ticket> tickets, World world) {
                // Teleporter/game-test tickets are re-forced by their owners.
            }
        });
        proxy.preInit(event);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.init(event);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        proxy.postInit(event);
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        proxy.serverStarting(event);
    }
}
