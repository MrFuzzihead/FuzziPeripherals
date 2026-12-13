package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.glasses.DisplayHost;

import dan200.computercraft.api.lua.MethodResult;

/** The W3a host API contract: {@code waitForResolution} must stay a direct, suspending-free MethodResult method. */
class GlassesHostAdapterResolutionMetadataTest {

    @Test
    void waitForResolutionIsOptedOutOfTheClassLevelAsynchronousWrapper() throws Exception {
        Asynchronous classAnnotation = GlassesHostAdapter.class.getAnnotation(Asynchronous.class);
        assertNotNull(classAnnotation);
        assertTrue(classAnnotation.value(), "the adapter is asynchronous by default");

        Method method = GlassesHostAdapter.class.getMethod("waitForResolution", DisplayHost.class, String.class);
        Asynchronous methodAnnotation = method.getAnnotation(Asynchronous.class);
        assertNotNull(methodAnnotation, "waitForResolution must override the class-level annotation");
        assertFalse(methodAnnotation.value());
        assertEquals(MethodResult.class, method.getReturnType());
    }

    @Test
    void waitForResolutionKeepsItsLuaFacingMetadata() throws Exception {
        Method method = GlassesHostAdapter.class.getMethod("waitForResolution", DisplayHost.class, String.class);
        ScriptCallable callable = method.getAnnotation(ScriptCallable.class);

        assertNotNull(callable);
        assertEquals("waitForResolution", callable.name());
        assertEquals(1, callable.returnTypes().length);
        assertEquals(ReturnType.TABLE, callable.returnTypes()[0]);
        assertTrue(
            callable.description()
                .length() > 0);
    }

    @Test
    void getResolutionStaysAsynchronousAndAlsoReturnsATable() throws Exception {
        Method method = GlassesHostAdapter.class.getMethod("getResolution", DisplayHost.class, String.class);

        assertNull(method.getAnnotation(Asynchronous.class), "getResolution inherits the class-level async wrapper");
        ScriptCallable callable = method.getAnnotation(ScriptCallable.class);
        assertNotNull(callable);
        assertEquals(ReturnType.TABLE, callable.returnTypes()[0]);
    }
}
