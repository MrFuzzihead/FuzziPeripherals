package com.mrfuzzihead.fuzziperipherals.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.content.glasses.ItemWirelessKeyboard;
import com.mrfuzzihead.fuzziperipherals.content.pocket.ItemMotionDetector;

class ItemTooltipTest {

    @Test
    @SuppressWarnings({ "unchecked", "rawtypes" })
    void keyboardAndMotionDetectorHaveTooltipLines() {
        ItemWirelessKeyboard keyboard = new ItemWirelessKeyboard();
        List<String> keyboardTooltip = new ArrayList<>();
        keyboard.addInformation(new ItemStack(keyboard), null, keyboardTooltip, false);
        assertEquals(1, keyboardTooltip.size());
        assertEquals(
            StatCollector.translateToLocal("item.fuzziperipherals.wireless_keyboard.tooltip"),
            keyboardTooltip.get(0));
        assertTrue(
            keyboardTooltip.get(0)
                .length() > 0);

        ItemMotionDetector detector = new ItemMotionDetector();
        List<String> detectorTooltip = new ArrayList<>();
        detector.addInformation(new ItemStack(detector), null, detectorTooltip, false);
        assertEquals(1, detectorTooltip.size());
        assertEquals(
            StatCollector.translateToLocal("item.fuzziperipherals.motion_detector.tooltip"),
            detectorTooltip.get(0));
        assertTrue(
            detectorTooltip.get(0)
                .length() > 0);
    }
}
