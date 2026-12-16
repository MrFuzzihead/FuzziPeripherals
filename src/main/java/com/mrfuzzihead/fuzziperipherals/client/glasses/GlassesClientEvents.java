package com.mrfuzzihead.fuzziperipherals.client.glasses;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.common.MinecraftForge;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesSlots;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent.ClientDisconnectionFromServerEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Clears client state on disconnect, dimension change, or terminal change. */
@SideOnly(Side.CLIENT)
public final class GlassesClientEvents {

    private static int lastDimension = Integer.MIN_VALUE;
    private static long lastTerminalId;
    private static boolean registered;

    private GlassesClientEvents() {}

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        FMLCommonHandler.instance()
            .bus()
            .register(new Listener());
        MinecraftForge.EVENT_BUS.register(new GlassesOverlayRenderer());
        MinecraftForge.EVENT_BUS.register(new GlassesWorldRenderer());
        if (com.mrfuzzihead.fuzziperipherals.content.glasses.BaublesGlassesCompat.isAvailable()) {
            MinecraftForge.EVENT_BUS.register(new BaublesGlassesRenderer());
        }
    }

    private static void checkState() {
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayer player = minecraft.thePlayer;
        if (player == null) {
            clearClientGlassesState();
            lastDimension = Integer.MIN_VALUE;
            lastTerminalId = 0L;
            return;
        }
        int dimension = player.worldObj == null ? Integer.MIN_VALUE : player.worldObj.provider.dimensionId;
        long terminalId = Config.glassesEnabled ? GlassesSlots.terminalId(player) : 0L;
        boolean becameActive = lastTerminalId == 0L && terminalId > 0L;
        if (dimension != lastDimension || (terminalId != lastTerminalId && !becameActive)) {
            clearClientGlassesState();
        }
        lastDimension = dimension;
        lastTerminalId = terminalId;
        ClientGlassesResolutionState.tick(terminalId);
        ClientGlassesHudState.setActiveTerminal(terminalId);
    }

    private static void clearClientGlassesState() {
        ClientGlassesState.clearAll();
        ClientGlassesWidgetState.clearAll();
        ClientGlassesMessageState.clearAll();
        ClientGlassesHudState.clearAll();
        ClientGlassesResolutionState.resetForTest();
    }

    public static final class Listener {

        @SubscribeEvent
        public void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase == TickEvent.Phase.END) {
                ClientGlassesState.tick();
                checkState();
            }
        }

        @SubscribeEvent
        public void onDisconnect(ClientDisconnectionFromServerEvent event) {
            clearClientGlassesState();
            lastDimension = Integer.MIN_VALUE;
            lastTerminalId = 0L;
        }
    }
}
