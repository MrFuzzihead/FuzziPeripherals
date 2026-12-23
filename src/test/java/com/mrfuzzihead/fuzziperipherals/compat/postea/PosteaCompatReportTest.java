package com.mrfuzzihead.fuzziperipherals.compat.postea;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class PosteaCompatReportTest {

    @AfterEach
    void reset() {
        PosteaCompatReport.update("not installed", 0, 0, 0, 0, "");
    }

    @Test
    void updatePublishesEveryDiagnosticFieldAndSanitizesNulls() {
        PosteaCompatReport.update("12 block mappings", 12, 21, 14, 2, "CCTWEAKS");
        assertEquals("12 block mappings", PosteaCompatReport.getSummary());
        assertEquals(12, PosteaCompatReport.getBlockMappings());
        assertEquals(21, PosteaCompatReport.getItemMappings());
        assertEquals(14, PosteaCompatReport.getTurtleUpgradeIds());
        assertEquals(2, PosteaCompatReport.getPocketUpgradeIds());
        assertEquals("CCTWEAKS", PosteaCompatReport.getSkippedSources());

        PosteaCompatReport.update(null, 0, 0, 0, 0, null);
        assertEquals("", PosteaCompatReport.getSummary());
        assertEquals("", PosteaCompatReport.getSkippedSources());
        assertEquals(0, PosteaCompatReport.getBlockMappings());
        assertEquals(0, PosteaCompatReport.getItemMappings());
        assertEquals(0, PosteaCompatReport.getTurtleUpgradeIds());
        assertEquals(0, PosteaCompatReport.getPocketUpgradeIds());
    }
}
