package com.mrfuzzihead.fuzziperipherals.client.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Field;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.network.glasses.GlassesResolutionRequestMessage;

/**
 * Guard paths of {@link ClientGlassesResolutionState}. Only the branches that return before touching
 * {@code Minecraft} are exercised; the reply path needs a live client and stays in the game test.
 */
class ClientGlassesResolutionStateGuardTest {

    @AfterEach
    void cleanup() {
        ClientGlassesResolutionState.resetForTest();
    }

    @Test
    void resetForTestZeroesEveryField() throws Exception {
        set("requestedTerminal", 11L);
        set("requestedSequence", 7);
        set("lastTerminal", 22L);
        set("lastWidth", 33);
        set("lastHeight", 44);
        set("cooldown", 3);

        ClientGlassesResolutionState.resetForTest();

        assertEquals(0L, read("requestedTerminal"));
        assertEquals(0, read("requestedSequence"));
        assertEquals(0L, read("lastTerminal"));
        assertEquals(0, read("lastWidth"));
        assertEquals(0, read("lastHeight"));
        assertEquals(0, read("cooldown"));
    }

    @Test
    void invalidRequestsLeaveThePendingRequestUntouched() throws Exception {
        set("requestedTerminal", 11L);
        set("requestedSequence", 7);

        ClientGlassesResolutionState.acceptRequest(null);
        ClientGlassesResolutionState.acceptRequest(new GlassesResolutionRequestMessage(0L, 5));
        ClientGlassesResolutionState.acceptRequest(new GlassesResolutionRequestMessage(-1L, 5));

        assertEquals(11L, read("requestedTerminal"));
        assertEquals(7, read("requestedSequence"));
    }

    @Test
    void ticksWithAnInvalidTerminalAreIgnored() throws Exception {
        set("requestedTerminal", 11L);
        set("requestedSequence", 7);
        set("lastTerminal", 22L);
        set("lastWidth", 33);
        set("lastHeight", 44);
        set("cooldown", 3);

        ClientGlassesResolutionState.tick(0L);
        ClientGlassesResolutionState.tick(-1L);

        assertEquals(11L, read("requestedTerminal"));
        assertEquals(7, read("requestedSequence"));
        assertEquals(22L, read("lastTerminal"));
        assertEquals(33, read("lastWidth"));
        assertEquals(44, read("lastHeight"));
        assertEquals(3, read("cooldown"));
    }

    private static Object read(String name) throws Exception {
        return field(name).get(null);
    }

    private static void set(String name, Object value) throws Exception {
        field(name).set(null, value);
    }

    private static Field field(String name) throws Exception {
        Field field = ClientGlassesResolutionState.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }
}
