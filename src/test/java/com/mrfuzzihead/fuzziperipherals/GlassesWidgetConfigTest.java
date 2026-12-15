package com.mrfuzzihead.fuzziperipherals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

/** W3b config defaults; tests and debug launches may force the flag through the public static fields. */
class GlassesWidgetConfigTest {

    @Test
    void widgetConfigDefaultsAreDisabledAndBounded() {
        assertFalse(Config.glassesWidgetsEnabled);
        assertEquals(32, Config.glassesMaxWidgets);
        assertEquals(128, Config.glassesMaxWidgetLabelLength);
        assertEquals(128, Config.glassesMaxWidgetTextLength);
        assertEquals(32, Config.glassesMaxWidgetInputsPerSecond);
        assertEquals(1024, Config.glassesMaxWidgetInputBytes);
    }
}
