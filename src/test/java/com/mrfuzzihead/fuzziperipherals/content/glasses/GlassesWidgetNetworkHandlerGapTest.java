package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.ButtonObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesCaptureMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesNetwork;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesWidgetInputMessage;

import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.relauncher.Side;

/** W3b widget input packet handler side gating, forwarding and enabled-flag behavior. */
class GlassesWidgetNetworkHandlerGapTest {

    private boolean oldEnabled;
    private int oldInputsPerTick;

    @BeforeEach
    void captureConfig() {
        oldEnabled = Config.glassesWidgetsEnabled;
        oldInputsPerTick = Config.glassesInputEventsPerTick;
        Config.glassesWidgetsEnabled = true;
        Config.glassesInputEventsPerTick = 64;
        GlassesCaptureEvents.resetForTest();
    }

    @AfterEach
    void cleanup() {
        Config.glassesWidgetsEnabled = oldEnabled;
        Config.glassesInputEventsPerTick = oldInputsPerTick;
        GlassesCaptureEvents.resetForTest();
        GlassesHostRegistry.clear();
        GlassesResolutionCache.clearAll();
    }

    @Test
    void widgetHandlersForwardOnlyServerSideInputAndRespectTheEnabledFlag() throws Exception {
        WidgetHost host = new WidgetHost(99L);
        ButtonObject button = host.getGlobalSurface()
            .addButton(0, 0, 20, 20, "OK", null);
        GlassesHostRegistry.register(host);
        EntityPlayerMP player = playerWithTerminal(99L);
        GlassesCaptureEvents
            .enqueue(player, new GlassesCaptureMessage(99L, GlassesCaptureMessage.CAPTURE_START, 0, 0, 0, 0, 0, 0));
        GlassesCaptureEvents.drainForTest();
        host.events.clear();

        GlassesWidgetInputMessage click = new GlassesWidgetInputMessage(
            99L,
            GlassesWidgetInputMessage.CLICK,
            GlassesSurfaceType.GLOBAL,
            0,
            5,
            5,
            1,
            "");
        NetHandlerPlayServer handler = mock(NetHandlerPlayServer.class);
        handler.playerEntity = player;
        assertNull(new GlassesNetwork.WidgetInputHandler().onMessage(click, context(Side.CLIENT, handler)));
        GlassesCaptureEvents.drainForTest();
        assertTrue(host.events.isEmpty(), "client-side widget input is ignored");

        assertNull(new GlassesNetwork.WidgetInputHandler().onMessage(click, context(Side.SERVER, handler)));
        GlassesCaptureEvents.drainForTest();
        assertEquals(Collections.singletonList("glasses_widget_click"), host.events);
        assertEquals(button.getId(), host.lastArgs()[3]);

        host.events.clear();
        Config.glassesWidgetsEnabled = false;
        new GlassesNetwork.WidgetInputHandler().onMessage(click, context(Side.SERVER, handler));
        GlassesCaptureEvents.drainForTest();
        assertTrue(host.events.isEmpty(), "disabled widgets drop input at enqueue");
    }

    private static MessageContext context(Side side, NetHandlerPlayServer handler) {
        try {
            Constructor<MessageContext> constructor = MessageContext.class
                .getDeclaredConstructor(net.minecraft.network.INetHandler.class, Side.class);
            constructor.setAccessible(true);
            return constructor.newInstance(handler, side);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not create a MessageContext", e);
        }
    }

    private static EntityPlayerMP playerWithTerminal(long terminalId) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        InventoryPlayer inventory = new InventoryPlayer(player);
        player.inventory = inventory;
        player.worldObj = mock(World.class);
        when(player.getCommandSenderName()).thenReturn("TestPlayer");
        when(player.getUniqueID()).thenReturn(UUID.randomUUID());
        ItemStack glasses = new ItemStack(new ItemGlasses());
        TerminalId.set(glasses, terminalId);
        inventory.armorInventory[3] = glasses;
        return player;
    }

    private static final class WidgetHost implements DisplayHost {

        private final long terminalId;
        private final GlassesSurface global;
        private final List<String> events = new ArrayList<>();
        private final List<Object[]> argsList = new ArrayList<>();

        private WidgetHost(long terminalId) {
            this.terminalId = terminalId;
            this.global = new GlassesSurface(terminalId, GlassesSurfaceType.GLOBAL, null);
        }

        private Object[] lastArgs() {
            return argsList.get(argsList.size() - 1);
        }

        @Override
        public long getTerminalId() {
            return terminalId;
        }

        @Override
        public GlassesSurface getSurface() {
            return global;
        }

        @Override
        public GlassesSurface getGlobalSurface() {
            return global;
        }

        @Override
        public GlassesWidgetFocus getWidgetFocus(EntityPlayerMP player) {
            return null;
        }

        @Override
        public void setWidgetFocus(EntityPlayerMP player, GlassesWidgetFocus focus) {}

        @Override
        public void clearWidgetFocus(EntityPlayerMP player) {}

        @Override
        public GlassesWidgetFocus getActiveWidget(EntityPlayerMP player) {
            return null;
        }

        @Override
        public void setActiveWidget(EntityPlayerMP player, GlassesWidgetFocus active) {}

        @Override
        public void clearActiveWidget(EntityPlayerMP player) {}

        @Override
        public boolean isWidgetCaptureActive(EntityPlayerMP player) {
            return true;
        }

        @Override
        public void setWidgetCaptureActive(EntityPlayerMP player, boolean active) {}

        @Override
        public void clearPlayerWidgetState(EntityPlayerMP player) {}

        @Override
        public List<EntityPlayerMP> getUsers() {
            return Collections.emptyList();
        }

        @Override
        public void queueInput(String event, Object[] args) {
            events.add(event);
            argsList.add(args);
        }

        @Override
        public void sync() {}

        @Override
        public void sendSnapshot(EntityPlayerMP player) {}

        @Override
        public void sendClear(EntityPlayerMP player) {}
    }
}
