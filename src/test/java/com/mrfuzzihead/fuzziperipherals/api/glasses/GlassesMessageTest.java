package com.mrfuzzihead.fuzziperipherals.api.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Constructor normalization and value semantics for the immutable passive HUD message. */
class GlassesMessageTest {

    @Test
    void nullTextBecomesEmpty() {
        GlassesMessage message = new GlassesMessage(1, null, 0xFFFFFF, 1.0F, 0);

        assertEquals("", message.text);
    }

    @Test
    void colorIsMaskedToRgb() {
        GlassesMessage message = new GlassesMessage(1, "hello", 0xFF112233, 1.0F, 0);

        assertEquals(0x112233, message.color);
    }

    @Test
    void alphaClampsToTheUnitRangeAndNormalizesNan() {
        assertEquals(1.0F, new GlassesMessage(1, "a", 0, 5.0F, 0).alpha);
        assertEquals(0.0F, new GlassesMessage(1, "a", 0, -5.0F, 0).alpha);
        assertEquals(0.0F, new GlassesMessage(1, "a", 0, Float.NaN, 0).alpha);
        assertEquals(0.5F, new GlassesMessage(1, "a", 0, 0.5F, 0).alpha);
    }

    @Test
    void equalityCoversEveryFieldAndMatchesHashCode() {
        GlassesMessage base = new GlassesMessage(1, "hello", 0x112233, 0.5F, 10);
        GlassesMessage same = new GlassesMessage(1, "hello", 0x112233, 0.5F, 10);

        assertEquals(base, same);
        assertEquals(base.hashCode(), same.hashCode());
        assertNotEquals(base, new GlassesMessage(2, "hello", 0x112233, 0.5F, 10));
        assertNotEquals(base, new GlassesMessage(1, "other", 0x112233, 0.5F, 10));
        assertNotEquals(base, new GlassesMessage(1, "hello", 0x445566, 0.5F, 10));
        assertNotEquals(base, new GlassesMessage(1, "hello", 0x112233, 0.25F, 10));
        assertNotEquals(base, new GlassesMessage(1, "hello", 0x112233, 0.5F, 11));
        assertNotEquals(base, null);
        assertNotEquals(base, "hello");
    }

    @Test
    void toStringExposesTheDiagnosticFields() {
        String rendered = new GlassesMessage(3, "hi", 0x112233, 0.5F, 4).toString();

        assertTrue(rendered.contains("id=3"));
        assertTrue(rendered.contains("text='hi'"));
        assertTrue(rendered.contains("color=1122867"));
        assertTrue(rendered.contains("createdTick=4"));
    }
}
