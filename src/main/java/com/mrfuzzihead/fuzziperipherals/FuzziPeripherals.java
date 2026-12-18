package com.mrfuzzihead.fuzziperipherals;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.mrfuzzihead.fuzziperipherals.content.turtle.ChunkLoaderManager;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterBlacklist;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLInterModComms;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppingEvent;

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
        ChunkLoaderManager.init(this);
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

    @Mod.EventHandler
    public void serverStopping(FMLServerStoppingEvent event) {
        proxy.serverStopping(event);
    }

    @Mod.EventHandler
    public void processIMC(FMLInterModComms.IMCEvent event) {
        for (FMLInterModComms.IMCMessage message : event.getMessages()) {
            if (message.isStringMessage() && "ignoreTileEntity".equalsIgnoreCase(message.key)) {
                AdapterBlacklist.add(message.getStringValue());
            }
        }
    }
}
