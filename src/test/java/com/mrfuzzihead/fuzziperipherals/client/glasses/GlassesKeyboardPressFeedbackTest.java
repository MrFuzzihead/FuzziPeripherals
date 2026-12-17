package com.mrfuzzihead.fuzziperipherals.client.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.content.glasses.GlassesWidgetFocus;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurfaceType;

/** Keyboard activation pressed-feedback timing. */
class GlassesKeyboardPressFeedbackTest {

    @Test
    void buttonActivationKeysBeginFeedbackAndOtherKeysDoNot() {
        GlassesWidgetFocus button = new GlassesWidgetFocus(7L, GlassesSurfaceType.GLOBAL, 304);
        GlassesKeyboardPressFeedback feedback = new GlassesKeyboardPressFeedback();

        assertFalse(feedback.beginButtonActivation(button, ClientGlassesWidgetRouter.KEY_A, 5));
        assertNull(feedback.current(), "non-activation keys must not show pressed feedback");

        for (int key : new int[] { ClientGlassesWidgetRouter.KEY_ENTER, ClientGlassesWidgetRouter.KEY_NUMPAD_ENTER,
            ClientGlassesWidgetRouter.KEY_SPACE }) {
            feedback.clear();
            assertTrue(feedback.beginButtonActivation(button, key, 5));
            assertSame(button, feedback.current());
            assertEquals(key, feedback.getKeyCode());
            assertEquals(5, feedback.getRemainingTicks());
        }
    }

    @Test
    void quickTapKeepsPressedStateForMinimumTicks() {
        GlassesWidgetFocus button = new GlassesWidgetFocus(7L, GlassesSurfaceType.GLOBAL, 301);
        GlassesKeyboardPressFeedback feedback = new GlassesKeyboardPressFeedback();
        feedback.press(button, ClientGlassesWidgetRouter.KEY_ENTER, 5);

        assertSame(button, feedback.current());
        assertEquals(ClientGlassesWidgetRouter.KEY_ENTER, feedback.getKeyCode());

        feedback.tick(false);
        assertSame(button, feedback.current());
        assertEquals(4, feedback.getRemainingTicks());
        for (int i = 0; i < 3; i++) {
            feedback.tick(false);
        }
        assertSame(button, feedback.current());
        assertEquals(1, feedback.getRemainingTicks());
        feedback.tick(false);
        assertNull(feedback.current());
        assertEquals(-1, feedback.getKeyCode());
    }

    @Test
    void heldKeyStaysPressedUntilReleaseAfterMinimumTicks() {
        GlassesWidgetFocus button = new GlassesWidgetFocus(7L, GlassesSurfaceType.GLOBAL, 304);
        GlassesKeyboardPressFeedback feedback = new GlassesKeyboardPressFeedback();
        feedback.press(button, ClientGlassesWidgetRouter.KEY_SPACE, 3);

        for (int i = 0; i < 10; i++) {
            feedback.tick(true);
        }
        assertSame(button, feedback.current());
        assertEquals(0, feedback.getRemainingTicks());

        feedback.tick(false);
        assertNull(feedback.current());
    }

    @Test
    void clearAndNullPressResetStateAndRepeatedPressRefreshesTimer() {
        GlassesWidgetFocus first = new GlassesWidgetFocus(7L, GlassesSurfaceType.GLOBAL, 304);
        GlassesWidgetFocus second = new GlassesWidgetFocus(7L, GlassesSurfaceType.GLOBAL, 307);
        GlassesKeyboardPressFeedback feedback = new GlassesKeyboardPressFeedback();

        feedback.tick(false);
        assertNull(feedback.current());
        feedback.press(null, ClientGlassesWidgetRouter.KEY_ENTER, 5);
        assertNull(feedback.current());

        feedback.press(first, ClientGlassesWidgetRouter.KEY_ENTER, 5);
        feedback.tick(false);
        feedback.tick(false);
        feedback.press(second, ClientGlassesWidgetRouter.KEY_SPACE, 4);
        assertSame(second, feedback.current());
        assertEquals(ClientGlassesWidgetRouter.KEY_SPACE, feedback.getKeyCode());
        assertEquals(4, feedback.getRemainingTicks());

        feedback.clear();
        assertNull(feedback.current());
        assertEquals(-1, feedback.getKeyCode());
        assertEquals(0, feedback.getRemainingTicks());
    }
}
