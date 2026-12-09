package com.mrfuzzihead.fuzziperipherals.core.adapter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class FeatureGroupsTest {

    @AfterEach
    void reset() {
        FeatureGroups.clear();
    }

    @Test
    void parsesComputerCraftAndBareEntries() {
        FeatureGroups.reload(new String[] { "ae2:ComputerCraft", "forestry", "ignored:OpenComputers" });
        assertFalse(FeatureGroups.isEnabled("AE2"));
        assertFalse(FeatureGroups.isEnabled("forestry"));
        assertTrue(FeatureGroups.isEnabled("ignored"));
        assertFalse(FeatureGroups.isEnabled(Arrays.asList("forestry", "other")));
        assertTrue(FeatureGroups.isEnabled(Arrays.asList("other", "another")));
    }
}
