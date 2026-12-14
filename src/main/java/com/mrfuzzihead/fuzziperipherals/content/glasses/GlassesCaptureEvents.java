package com.mrfuzzihead.fuzziperipherals.content.glasses;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import net.minecraft.entity.player.EntityPlayerMP;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost;
import com.mrfuzzihead.fuzziperipherals.api.glasses.GlassesHostRegistry;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesDrawOrder;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;
import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesCaptureMessage;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Bounded netty-to-server capture queue with terminal authentication and a simple per-tick budget. */
public final class GlassesCaptureEvents {

    private static final int MAX_PENDING = 256;
    private static final Queue<Pending> PENDING = new ConcurrentLinkedQueue<>();
    private static boolean initialized;
    private static int tickCount;
    private static final GlassesInputLimiter LIMITER = new GlassesInputLimiter();

    private GlassesCaptureEvents() {}

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        FMLCommonHandler.instance()
            .bus()
            .register(new Listener());
    }

    public static void enqueue(EntityPlayerMP player, GlassesCaptureMessage message) {
        if (player == null || message == null || PENDING.size() >= MAX_PENDING) {
            return;
        }
        PENDING.add(new Pending(player, message));
    }

    public static void drainForTest() {
        drain();
    }

    static void resetForTest() {
        PENDING.clear();
        LIMITER.beginTick(0);
    }

    private static void drain() {
        LIMITER.beginTick(Config.glassesInputEventsPerTick);
        Pending pending;
        while (LIMITER.consume() && (pending = PENDING.poll()) != null) {
            EntityPlayerMP player = pending.player;
            GlassesCaptureMessage message = pending.message;
            if (!isAuthorized(player, message.getTerminalId())) {
                continue;
            }
            DisplayHost host = GlassesHostRegistry.get(message.getTerminalId());
            if (host == null || !host.acceptsUser(player)) {
                continue;
            }
            GlassesObject hit = null;
            GlassesSurfaceType hitSurface = null;
            if (message.getType() == GlassesCaptureMessage.MOUSE_DOWN
                || message.getType() == GlassesCaptureMessage.MOUSE_UP
                || message.getType() == GlassesCaptureMessage.MOUSE_SCROLL) {
                // Relative surfaces hit-test in virtual space, so convert through the cached client resolution when
                // W3a knows it. Unknown resolutions fall back to treating the capture point as already virtual.
                int[] resolution = GlassesResolutionCache.get(player, message.getTerminalId());
                int actualWidth = resolution == null ? 0 : resolution[0];
                int actualHeight = resolution == null ? 0 : resolution[1];
                // Walk surfaces in the same global-then-private paint order the client uses and keep the last hit:
                // private content is painted on top of global content, so it also wins the hit.
                for (GlassesSurface surface : GlassesDrawOrder.surfacesInDrawOrder(host.getSurfaces(player))) {
                    GlassesObject candidate = surface
                        .findHit(message.getMouseX(), message.getMouseY(), actualWidth, actualHeight);
                    if (candidate != null) {
                        hit = candidate;
                        hitSurface = surface.getType();
                    }
                }
            }
            String event = eventName(message.getType(), hit != null);
            if (event == null) {
                continue;
            }
            Object[] args;
            if (hit != null) {
                args = new Object[] { TerminalId.format(message.getTerminalId()), player.getCommandSenderName(),
                    player.getUniqueID()
                        .toString(),
                    hit.getId(), hitSurface.name()
                        .toLowerCase(java.util.Locale.ROOT),
                    message.getMouseX(), message.getMouseY(), message.getButton() };
            } else {
                args = new Object[] { TerminalId.format(message.getTerminalId()), player.getCommandSenderName(),
                    player.getUniqueID()
                        .toString(),
                    message.getKey(), message.getCharacter(), message.getMouseX(), message.getMouseY(),
                    message.getWheel(), message.getButton() };
            }
            host.queueInput(event, args);
        }
    }

    public static boolean isAuthorized(EntityPlayerMP player, long terminalId) {
        return player != null && player.worldObj != null
            && terminalId > 0L
            && GlassesSlots.terminalId(player) == terminalId;
    }

    private static String eventName(int type, boolean component) {
        if (component) {
            if (type == GlassesCaptureMessage.MOUSE_DOWN) {
                return "glasses_component_mouse_down";
            }
            if (type == GlassesCaptureMessage.MOUSE_UP) {
                return "glasses_component_mouse_up";
            }
            if (type == GlassesCaptureMessage.MOUSE_SCROLL) {
                return "glasses_component_mouse_wheel";
            }
        }
        return eventName(type);
    }

    private static String eventName(int type) {
        switch (type) {
            case GlassesCaptureMessage.CAPTURE_START:
                return "glasses_capture";
            case GlassesCaptureMessage.CAPTURE_STOP:
                return "glasses_release";
            case GlassesCaptureMessage.KEY_DOWN:
                return "glasses_key_down";
            case GlassesCaptureMessage.KEY_UP:
                return "glasses_key_up";
            case GlassesCaptureMessage.MOUSE_DOWN:
                return "glasses_mouse_down";
            case GlassesCaptureMessage.MOUSE_UP:
                return "glasses_mouse_up";
            case GlassesCaptureMessage.MOUSE_SCROLL:
                return "glasses_mouse_scroll";
            case GlassesCaptureMessage.MOUSE_DRAG:
                return "glasses_mouse_drag";
            default:
                return null;
        }
    }

    public static final class Listener {

        @SubscribeEvent
        public void onServerTick(TickEvent.ServerTickEvent event) {
            if (event.phase == TickEvent.Phase.END) {
                drain();
            }
        }
    }

    private static final class Pending {

        private final EntityPlayerMP player;
        private final GlassesCaptureMessage message;

        private Pending(EntityPlayerMP player, GlassesCaptureMessage message) {
            this.player = player;
            this.message = message;
        }
    }
}
