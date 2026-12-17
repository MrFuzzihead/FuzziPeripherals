package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.BoxObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesCaptureMessage;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesResolutionReplyMessage;

/** W4a.2 capture dispatch: resolution-aware conversion, per-surface canvases and global-then-private ordering. */
class GlassesCaptureEventsRelativeTest {

    @AfterEach
    void cleanup() {
        GlassesCaptureEvents.resetForTest();
        GlassesHostRegistry.clear();
        GlassesResolutionCache.clearAll();
    }

    @Test
    void cachedResolutionConvertsTheCapturePointForRelativeSurfaces() throws Exception {
        RelativeHost host = new RelativeHost(99L);
        BoxObject box = host.global.addBox(10, 10, 20, 10, 0xFFFFFF);
        host.global.setRelativeMode(100, 50);
        GlassesHostRegistry.register(host);
        EntityPlayerMP player = playerWithTerminal(99L);
        accept(player, 99L, 200, 100);
        GlassesCaptureEvents.resetForTest();

        enqueueMouseDown(player, 40, 30);
        GlassesCaptureEvents.drainForTest();

        assertEquals(Collections.singletonList("glasses_component_mouse_down"), host.events);
        assertEquals(box.getId(), host.lastArgs()[3]);
        assertEquals("global", host.lastArgs()[4]);
    }

    @Test
    void unknownResolutionKeepsTheVirtualInterpretation() throws Exception {
        RelativeHost host = new RelativeHost(99L);
        BoxObject box = host.global.addBox(40, 20, 10, 10, 0xFFFFFF);
        host.global.setRelativeMode(100, 50);
        GlassesHostRegistry.register(host);
        EntityPlayerMP player = playerWithTerminal(99L);
        GlassesCaptureEvents.resetForTest();

        enqueueMouseDown(player, 45, 25);
        GlassesCaptureEvents.drainForTest();

        assertEquals(Collections.singletonList("glasses_component_mouse_down"), host.events);
        assertEquals(box.getId(), host.lastArgs()[3]);
    }

    @Test
    void privateSurfaceUsesItsOwnCanvasAndWinsTheHit() throws Exception {
        RelativeHost host = new RelativeHost(99L);
        host.global.setRelativeMode(100, 50);
        host.global.addBox(0, 0, 100, 50, 0xFF0000);
        UUID owner = UUID.randomUUID();
        GlassesSurface privateSurface = host.privateSurface(owner);
        privateSurface.setRelativeMode(100, 100);
        BoxObject privateBox = privateSurface.addBox(0, 0, 10, 10, 0x00FF00);
        GlassesHostRegistry.register(host);
        EntityPlayerMP player = playerWithTerminal(99L);
        when(player.getUniqueID()).thenReturn(owner);
        accept(player, 99L, 200, 100);
        GlassesCaptureEvents.resetForTest();

        enqueueMouseDown(player, 10, 10);
        GlassesCaptureEvents.drainForTest();

        assertEquals(Collections.singletonList("glasses_component_mouse_down"), host.events);
        assertEquals(privateBox.getId(), host.lastArgs()[3]);
        assertEquals("private", host.lastArgs()[4]);
    }

    @Test
    void eachPlayerUsesTheirOwnCachedResolution() throws Exception {
        RelativeHost host = new RelativeHost(99L);
        host.global.setRelativeMode(100, 50);
        BoxObject box = host.global.addBox(35, 25, 20, 20, 0xFFFFFF);
        GlassesHostRegistry.register(host);

        EntityPlayerMP first = playerWithTerminal(99L);
        EntityPlayerMP second = playerWithTerminal(99L);
        assertNotNull(first.getUniqueID());
        accept(first, 99L, 200, 100);
        accept(second, 99L, 100, 50);
        GlassesCaptureEvents.resetForTest();

        enqueueMouseDown(first, 50, 35);
        enqueueMouseDown(second, 50, 35);
        GlassesCaptureEvents.drainForTest();

        assertEquals("glasses_mouse_down", host.events.get(0), "virtual (25,17) misses the box for the first player");
        assertEquals("glasses_component_mouse_down", host.events.get(1));
        assertEquals(box.getId(), host.argsList.get(1)[3]);
    }

    private static void accept(EntityPlayerMP player, long terminalId, int width, int height) {
        GlassesResolutionCache.accept(player, new GlassesResolutionReplyMessage(terminalId, 0, width, height));
    }

    private static void enqueueMouseDown(EntityPlayerMP player, int mouseX, int mouseY) {
        GlassesCaptureEvents.enqueue(
            player,
            new GlassesCaptureMessage(99L, GlassesCaptureMessage.MOUSE_DOWN, 0, 0, mouseX, mouseY, 0, 0));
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

    private static final class RelativeHost implements DisplayHost {

        private final long terminalId;
        private final GlassesSurface global;
        private GlassesSurface privateSurface;
        private final List<String> events = new ArrayList<>();
        private final List<Object[]> argsList = new ArrayList<>();

        private RelativeHost(long terminalId) {
            this.terminalId = terminalId;
            this.global = new GlassesSurface(terminalId, GlassesSurfaceType.GLOBAL, null);
        }

        private GlassesSurface privateSurface(UUID owner) {
            if (privateSurface == null) {
                privateSurface = new GlassesSurface(terminalId, GlassesSurfaceType.PRIVATE, owner);
            }
            return privateSurface;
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
        public GlassesSurface getPrivateSurface(EntityPlayerMP player) {
            return privateSurface;
        }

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
