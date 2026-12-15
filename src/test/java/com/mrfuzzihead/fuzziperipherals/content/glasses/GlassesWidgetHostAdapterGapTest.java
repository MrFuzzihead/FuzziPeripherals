package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.ButtonObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.TextFieldObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.TextObject;

import dan200.computercraft.api.lua.LuaException;

/** Lua adapter script-focus event payloads, switching, surface parsing and validation edge cases. */
class GlassesWidgetHostAdapterGapTest {

    private final GlassesHostAdapter adapter = new GlassesHostAdapter();
    private boolean oldEnabled;
    private int oldMaxId;

    @BeforeEach
    void enable() {
        oldEnabled = Config.glassesWidgetsEnabled;
        oldMaxId = Config.glassesMaxId;
        Config.glassesWidgetsEnabled = true;
        GlassesCaptureEvents.resetForTest();
    }

    @AfterEach
    void restore() {
        Config.glassesWidgetsEnabled = oldEnabled;
        Config.glassesMaxId = oldMaxId;
        GlassesWearers.reset();
        GlassesCaptureEvents.resetForTest();
    }

    @Test
    void scriptFocusAndClearEmitExactSwitchBlurEventsAndIdempotentFocus() throws Exception {
        EntityPlayerMP player = player("Alice");
        FakeHost host = new FakeHost(7L, player);
        GlassesWearers.setSource(() -> Collections.singletonList(player));
        ButtonObject global = host.global.addButtonWithId(10, 0, 0, 20, 10, "global", null);
        ButtonObject privateButton = host.privateSurface.addButtonWithId(11, 0, 0, 20, 10, "private", null);
        TextFieldObject field = host.global.addTextFieldWithId(12, 30, 0, 20, 10, "", 8, null);
        String terminal = TerminalId.format(7L);
        String name = player.getCommandSenderName();
        String uuid = player.getUniqueID()
            .toString();

        adapter.setWidgetFocus(host, "Alice", global.getId(), null);
        assertEquals(Collections.singletonList("glasses_widget_focus"), host.events);
        assertPayload(host.argsList.get(0), terminal, name, uuid, global.getId(), "global", "button");
        assertEquals(
            new GlassesWidgetFocus(7L, GlassesSurfaceType.GLOBAL, global.getId()),
            host.getWidgetFocus(player));

        adapter.setWidgetFocus(host, "Alice", global.getId(), "global");
        assertEquals(1, host.events.size(), "focusing the same widget is a no-op");

        adapter.setWidgetFocus(host, "Alice", field.getId(), "  GLOBAL  ");
        assertEquals(
            java.util.Arrays.asList("glasses_widget_focus", "glasses_widget_blur", "glasses_widget_focus"),
            host.events);
        assertPayload(host.argsList.get(1), terminal, name, uuid, global.getId(), "global", "button");
        assertPayload(host.argsList.get(2), terminal, name, uuid, field.getId(), "global", "text_field");

        host.clearEvents();
        adapter.setWidgetFocus(host, "Alice", privateButton.getId(), "private");
        assertEquals(java.util.Arrays.asList("glasses_widget_blur", "glasses_widget_focus"), host.events);
        assertPayload(host.argsList.get(0), terminal, name, uuid, field.getId(), "global", "text_field");
        assertPayload(host.argsList.get(1), terminal, name, uuid, privateButton.getId(), "private", "button");
        assertEquals(
            new GlassesWidgetFocus(7L, GlassesSurfaceType.PRIVATE, privateButton.getId()),
            host.getWidgetFocus(player));

        Map<Object, Object> table = adapter.getWidgetFocus(host, "Alice");
        assertEquals(terminal, table.get("terminalId"));
        assertEquals("private", table.get("surface"));
        assertEquals(privateButton.getId(), table.get("widgetId"));

        host.clearEvents();
        adapter.clearWidgetFocus(host, "Alice");
        assertEquals(Collections.singletonList("glasses_widget_blur"), host.events);
        assertPayload(host.argsList.get(0), terminal, name, uuid, privateButton.getId(), "private", "button");
        assertNull(host.getWidgetFocus(player));
        assertNull(adapter.getWidgetFocus(host, "Alice"));

        host.clearEvents();
        adapter.clearWidgetFocus(host, "Alice");
        assertEquals(0, host.events.size(), "clearing an absent focus is a no-op without events");
    }

    @Test
    void scriptFocusValidatesSurfaceNameTerminalIdBoundsAndMissingPrivateSurface() throws Exception {
        EntityPlayerMP player = player("Alice");
        FakeHost host = new FakeHost(7L, player);
        GlassesWearers.setSource(() -> Collections.singletonList(player));
        ButtonObject button = host.global.addButtonWithId(5, 0, 0, 20, 10, "OK", null);
        ButtonObject privateButton = host.privateSurface.addButtonWithId(5, 0, 0, 20, 10, "private", null);
        TextObject plain = host.global.addText(0, 0, "plain", null);
        Config.glassesMaxId = 5;

        adapter.setWidgetFocus(host, "Alice", button.getId(), "");
        assertSame(button, host.global.getById(5));
        assertThrows(LuaException.class, () -> adapter.setWidgetFocus(host, "Alice", 6, "global"));
        assertEquals(
            "Widget id must be between 1 and 5",
            assertThrows(LuaException.class, () -> adapter.setWidgetFocus(host, "Alice", 6, "global")).getMessage());
        assertThrows(LuaException.class, () -> adapter.setWidgetFocus(host, "Alice", -1, "global"));
        assertThrows(LuaException.class, () -> adapter.setWidgetFocus(host, "Alice", plain.getId(), "global"));
        assertThrows(LuaException.class, () -> adapter.setWidgetFocus(host, "Alice", button.getId(), "bogus"));

        host.privateAvailable = false;
        LuaException noPrivate = assertThrows(
            LuaException.class,
            () -> adapter.setWidgetFocus(host, "Alice", button.getId(), "private"));
        assertEquals("Surface is not available for Alice", noPrivate.getMessage());

        FakeHost noTerminal = new FakeHost(0L, player);
        noTerminal.global.addButtonWithId(1, 0, 0, 20, 10, "OK", null);
        LuaException terminalError = assertThrows(
            LuaException.class,
            () -> adapter.setWidgetFocus(noTerminal, "Alice", 1, null));
        assertEquals("Terminal is not available", terminalError.getMessage());

        host.privateAvailable = true;
        adapter.setWidgetFocus(host, "Alice", privateButton.getId(), "private");
        assertEquals(
            new GlassesWidgetFocus(7L, GlassesSurfaceType.PRIVATE, privateButton.getId()),
            host.getWidgetFocus(player));
    }

    private static void assertPayload(Object[] actual, Object... expected) {
        assertEquals(expected.length, actual.length);
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], actual[i], "payload index " + i);
        }
    }

    private static EntityPlayerMP player(String name) {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        when(player.getCommandSenderName()).thenReturn(name);
        when(player.getUniqueID()).thenReturn(UUID.randomUUID());
        return player;
    }

    private static final class FakeHost implements DisplayHost {

        private final long terminalId;
        private final GlassesSurface global;
        private final GlassesSurface privateSurface;
        private final List<EntityPlayerMP> users;
        private final GlassesWidgetState widgetState = new GlassesWidgetState();
        private final List<String> events = new ArrayList<>();
        private final List<Object[]> argsList = new ArrayList<>();
        private boolean privateAvailable = true;

        private FakeHost(long terminalId, EntityPlayerMP... users) {
            this.terminalId = terminalId;
            this.global = new GlassesSurface(terminalId, GlassesSurfaceType.GLOBAL, null);
            this.privateSurface = new GlassesSurface(terminalId, GlassesSurfaceType.PRIVATE, UUID.randomUUID());
            this.users = new ArrayList<>();
            Collections.addAll(this.users, users);
        }

        private void clearEvents() {
            events.clear();
            argsList.clear();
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
            return privateAvailable ? privateSurface : null;
        }

        @Override
        public List<EntityPlayerMP> getUsers() {
            return users;
        }

        @Override
        public GlassesWidgetFocus getWidgetFocus(EntityPlayerMP player) {
            return widgetState.getFocus(player);
        }

        @Override
        public void setWidgetFocus(EntityPlayerMP player, GlassesWidgetFocus focus) {
            widgetState.setFocus(player, focus);
        }

        @Override
        public void clearWidgetFocus(EntityPlayerMP player) {
            widgetState.clearFocus(player);
        }

        @Override
        public GlassesWidgetFocus getActiveWidget(EntityPlayerMP player) {
            return widgetState.getActive(player);
        }

        @Override
        public void setActiveWidget(EntityPlayerMP player, GlassesWidgetFocus active) {
            widgetState.setActive(player, active);
        }

        @Override
        public void clearActiveWidget(EntityPlayerMP player) {
            widgetState.clearActive(player);
        }

        @Override
        public boolean isWidgetCaptureActive(EntityPlayerMP player) {
            return widgetState.isCaptureActive(player);
        }

        @Override
        public void setWidgetCaptureActive(EntityPlayerMP player, boolean active) {
            widgetState.setCaptureActive(player, active);
        }

        @Override
        public void clearPlayerWidgetState(EntityPlayerMP player) {
            widgetState.clearPlayer(player);
        }

        @Override
        public void clearWidgetState() {
            widgetState.clearAll();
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
