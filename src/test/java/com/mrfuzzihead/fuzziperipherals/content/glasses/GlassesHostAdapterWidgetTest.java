package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.ButtonObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.TextFieldObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.TextObject;

import dan200.computercraft.api.lua.LuaException;

/** Lua adapter widget creation and focus API authorization/validation. */
class GlassesHostAdapterWidgetTest {

    private final GlassesHostAdapter adapter = new GlassesHostAdapter();
    private boolean oldEnabled;
    private int oldMaxLabel;
    private int oldMaxText;

    @BeforeEach
    void enable() {
        oldEnabled = Config.glassesWidgetsEnabled;
        oldMaxLabel = Config.glassesMaxWidgetLabelLength;
        oldMaxText = Config.glassesMaxWidgetTextLength;
        Config.glassesWidgetsEnabled = true;
    }

    @AfterEach
    void restore() {
        Config.glassesWidgetsEnabled = oldEnabled;
        Config.glassesMaxWidgetLabelLength = oldMaxLabel;
        Config.glassesMaxWidgetTextLength = oldMaxText;
        GlassesWearers.reset();
    }

    @Test
    void addButtonAndTextFieldCreateWidgetsAndRespectTheGate() throws Exception {
        EntityPlayerMP player = player("Alice");
        FakeHost host = new FakeHost(7L, player);
        GlassesWearers.setSource(() -> Collections.singletonList(player));

        ButtonObject button = adapter.addButton(host, 1, 2, 30, 10, "OK", 0x112233);
        assertSame(button, host.global.getById(button.getId()));
        assertEquals("OK", button.getLabel());
        assertEquals(0x112233, button.getBackground());
        TextFieldObject field = adapter.addTextField(host, 1, 20, 50, 12, "abc", 8, 0x445566);
        assertSame(field, host.global.getById(field.getId()));
        assertEquals("abc", field.getText());
        assertEquals(8, field.getMaxLength());
        assertEquals(0x445566, field.getBackground());

        assertThrows(LuaException.class, () -> adapter.addButton(host, 0, 0, 10, 10, "bad\u0001", null));
        Config.glassesWidgetsEnabled = false;
        assertThrows(LuaException.class, () -> adapter.addButton(host, 0, 0, 10, 10, "OK", null));
        assertThrows(LuaException.class, () -> adapter.addTextField(host, 0, 0, 10, 10, "", null, null));
    }

    @Test
    void getSetAndClearWidgetFocusValidatePlayerSurfaceAndWidget() throws Exception {
        EntityPlayerMP player = player("Alice");
        FakeHost host = new FakeHost(7L, player);
        GlassesWearers.setSource(() -> Collections.singletonList(player));
        ButtonObject globalButton = host.global.addButtonWithId(10, 0, 0, 10, 10, "global", null);
        ButtonObject privateButton = host.privateSurface.addButton(0, 0, 10, 10, "private", null);
        TextObject notWidget = host.global.addText(0, 0, "plain", null);
        ButtonObject disabled = host.global.addButtonWithId(12, 0, 0, 10, 10, "disabled", null);
        disabled.setDisabled(true);

        assertNull(adapter.getWidgetFocus(host, "Alice"));

        adapter.setWidgetFocus(host, "Alice", globalButton.getId(), null);
        Map<Object, Object> table = adapter.getWidgetFocus(host, "Alice");
        assertNotNull(table);
        assertEquals(com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId.format(7L), table.get("terminalId"));
        assertEquals("global", table.get("surface"));
        assertEquals(globalButton.getId(), table.get("widgetId"));
        assertEquals(
            new GlassesWidgetFocus(7L, GlassesSurfaceType.GLOBAL, globalButton.getId()),
            host.getWidgetFocus(player));

        adapter.setWidgetFocus(host, "Alice", privateButton.getId(), "private");
        assertEquals(
            new GlassesWidgetFocus(7L, GlassesSurfaceType.PRIVATE, privateButton.getId()),
            host.getWidgetFocus(player));

        adapter.clearWidgetFocus(host, "Alice");
        assertNull(host.getWidgetFocus(player));
        assertNull(adapter.getWidgetFocus(host, "Alice"));

        assertThrows(LuaException.class, () -> adapter.getWidgetFocus(host, "Ghost"));
        assertThrows(LuaException.class, () -> adapter.setWidgetFocus(host, "Ghost", 1, null));
        assertThrows(LuaException.class, () -> adapter.clearWidgetFocus(host, "Ghost"));
        assertThrows(LuaException.class, () -> adapter.setWidgetFocus(host, "Alice", 0, null));
        assertThrows(LuaException.class, () -> adapter.setWidgetFocus(host, "Alice", Config.glassesMaxId + 1, null));
        assertThrows(LuaException.class, () -> adapter.setWidgetFocus(host, "Alice", 999, "global"));
        assertThrows(LuaException.class, () -> adapter.setWidgetFocus(host, "Alice", notWidget.getId(), "global"));
        assertThrows(LuaException.class, () -> adapter.setWidgetFocus(host, "Alice", disabled.getId(), "global"));
        assertThrows(LuaException.class, () -> adapter.setWidgetFocus(host, "Alice", globalButton.getId(), "other"));
        assertThrows(LuaException.class, () -> adapter.setWidgetFocus(host, "Alice", privateButton.getId(), "global"));

        Config.glassesWidgetsEnabled = false;
        assertThrows(LuaException.class, () -> adapter.setWidgetFocus(host, "Alice", globalButton.getId(), null));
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

        private FakeHost(long terminalId, EntityPlayerMP... users) {
            this.terminalId = terminalId;
            this.global = new GlassesSurface(terminalId, GlassesSurfaceType.GLOBAL, null);
            this.privateSurface = new GlassesSurface(terminalId, GlassesSurfaceType.PRIVATE, UUID.randomUUID());
            this.users = new ArrayList<>();
            Collections.addAll(this.users, users);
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
        }

        @Override
        public void sync() {}

        @Override
        public void sendSnapshot(EntityPlayerMP player) {}

        @Override
        public void sendClear(EntityPlayerMP player) {}
    }
}
