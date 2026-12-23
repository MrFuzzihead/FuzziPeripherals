package com.mrfuzzihead.fuzziperipherals.compat.postea;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

class LegacyUpgradeIdsTest {

    @Test
    void turtleMappingsCoverEveryAuditedEquivalent() {
        assertEquals(
            14,
            LegacyUpgradeIds.turtleTargets()
                .size());
        assertEquals(400, mapTurtle(332));
        assertEquals(401, mapTurtle(333));
        assertEquals(402, mapTurtle(180));
        assertEquals(402, mapTurtle(102));
        assertEquals(419, mapTurtle(103));
        assertEquals(404, mapTurtle(104));
        assertEquals(408, mapTurtle(107));
        assertEquals(410, mapTurtle(108));
        assertEquals(409, mapTurtle(109));
        assertEquals(420, mapTurtle(128));
        assertEquals(418, mapTurtle(129));
        assertEquals(421, mapTurtle(130));
        assertEquals(412, mapTurtle(131));
        assertEquals(413, mapTurtle(147));
    }

    @Test
    void unmappedIdsArePreserved() {
        assertEquals(0, mapTurtle(0));
        assertEquals(105, mapTurtle(105));
        assertEquals(148, mapTurtle(148));
        assertEquals(999, mapTurtle(999));
        assertEquals(1, mapPocket(1));
        assertEquals(6, mapPocket(6));
        assertEquals(9, mapPocket(9));
    }

    @Test
    void pocketMappingsCoverMotionAndContainer() {
        assertEquals(
            2,
            LegacyUpgradeIds.pocketTargets()
                .size());
        assertEquals(21, mapPocket(7));
        assertEquals(20, mapPocket(8));
    }

    @Test
    void loadedLegacySourceSkipsItsOwnMappingsOnly() {
        Set<LegacySource> cctweaks = EnumSet.of(LegacySource.CCTWEAKS);
        assertEquals(332, LegacyUpgradeIds.mapTurtleId(332, cctweaks, Collections.<Integer>emptySet()));
        assertEquals(402, LegacyUpgradeIds.mapTurtleId(102, cctweaks, Collections.<Integer>emptySet()));
        assertEquals(21, LegacyUpgradeIds.mapPocketId(7, cctweaks, Collections.<Integer>emptySet()));
        Set<LegacySource> plusPlus = EnumSet.of(LegacySource.PERIPHERALS_PLUS_PLUS);
        assertEquals(400, LegacyUpgradeIds.mapTurtleId(332, plusPlus, Collections.<Integer>emptySet()));
        assertEquals(102, LegacyUpgradeIds.mapTurtleId(102, plusPlus, Collections.<Integer>emptySet()));
        assertEquals(7, LegacyUpgradeIds.mapPocketId(7, plusPlus, Collections.<Integer>emptySet()));
    }

    @Test
    void liveOldRegistryCollisionSkipsRewrite() {
        Set<Integer> occupied = new HashSet<>(Arrays.asList(332, 102));
        assertEquals(332, LegacyUpgradeIds.mapTurtleId(332, null, occupied));
        assertEquals(102, LegacyUpgradeIds.mapTurtleId(102, null, occupied));
        assertEquals(21, LegacyUpgradeIds.mapPocketId(7, null, Collections.<Integer>emptySet()));
    }

    @Test
    void legacySourceModIdsAreExplicit() {
        assertTrue(LegacySource.CCTWEAKS.isPresent(Collections.singleton("cctweaks")));
        assertFalse(LegacySource.CCTWEAKS.isPresent(Collections.singleton("PeripheralsPlusPlus")));
        assertTrue(LegacySource.OPENPERIPHERAL.isPresent(Collections.singleton("OpenPeripheral")));
        assertTrue(LegacySource.OPENPERIPHERAL.isPresent(Collections.singleton("OpenPeripheralCore")));
        assertTrue(LegacySource.PERIPHERALS_PLUS_PLUS.isPresent(Collections.singleton("PeripheralsPlusPlus")));
        assertTrue(LegacySource.OPENPERIPHERAL.isPresent(null));
    }

    @Test
    void sourceLookupsAndNullFilterSetsAreSafe() {
        assertEquals(LegacySource.CCTWEAKS, LegacyUpgradeIds.turtleSource(332));
        assertEquals(LegacySource.PERIPHERALS_PLUS_PLUS, LegacyUpgradeIds.turtleSource(147));
        assertEquals(LegacySource.OPENPERIPHERAL, LegacyUpgradeIds.turtleSource(180));
        assertEquals(null, LegacyUpgradeIds.turtleSource(999));
        assertEquals(LegacySource.PERIPHERALS_PLUS_PLUS, LegacyUpgradeIds.pocketSource(7));
        assertEquals(LegacySource.PERIPHERALS_PLUS_PLUS, LegacyUpgradeIds.pocketSource(8));
        assertEquals(null, LegacyUpgradeIds.pocketSource(999));
        String[] modIds = LegacySource.CCTWEAKS.getModIds();
        assertEquals("cctweaks", modIds[0]);
        modIds[0] = "mutated";
        assertEquals("cctweaks", LegacySource.CCTWEAKS.getModIds()[0]);
        assertEquals(3, LegacySource.OPENPERIPHERAL.getModIds().length);

        assertEquals(400, LegacyUpgradeIds.mapTurtleId(332, null, null));
        assertEquals(21, LegacyUpgradeIds.mapPocketId(7, null, null));
        assertTrue(
            LegacyUpgradeIds.activeTurtleMappings(null, null, null)
                .isEmpty());
        assertTrue(
            LegacyUpgradeIds.activePocketMappings(null, null, null)
                .isEmpty());
        assertEquals(
            14,
            LegacyUpgradeIds.activeTurtleMappings(
                null,
                null,
                new HashSet<>(
                    LegacyUpgradeIds.turtleTargets()
                        .values()))
                .size());
        assertEquals(
            2,
            LegacyUpgradeIds.activePocketMappings(
                null,
                null,
                new HashSet<>(
                    LegacyUpgradeIds.pocketTargets()
                        .values()))
                .size());
    }

    @Test
    void activeMappingsFilterSkippedSourcesOccupiedOldIdsAndUnavailableTargets() {
        Set<Integer> allTurtleTargets = new HashSet<>(
            LegacyUpgradeIds.turtleTargets()
                .values());
        assertEquals(
            12,
            LegacyUpgradeIds
                .activeTurtleMappings(
                    EnumSet.of(LegacySource.CCTWEAKS),
                    Collections.<Integer>emptySet(),
                    allTurtleTargets)
                .size());
        assertEquals(
            13,
            LegacyUpgradeIds
                .activeTurtleMappings(
                    Collections.<LegacySource>emptySet(),
                    Collections.singleton(102),
                    allTurtleTargets)
                .size());
        Set<Integer> missingOneTarget = new HashSet<>(allTurtleTargets);
        missingOneTarget.remove(413);
        assertFalse(
            LegacyUpgradeIds
                .activeTurtleMappings(
                    Collections.<LegacySource>emptySet(),
                    Collections.<Integer>emptySet(),
                    missingOneTarget)
                .containsKey(147));

        Set<Integer> allPocketTargets = new HashSet<>(
            LegacyUpgradeIds.pocketTargets()
                .values());
        assertEquals(
            0,
            LegacyUpgradeIds
                .activePocketMappings(
                    EnumSet.of(LegacySource.PERIPHERALS_PLUS_PLUS),
                    Collections.<Integer>emptySet(),
                    allPocketTargets)
                .size());
        assertEquals(
            2,
            LegacyUpgradeIds
                .activePocketMappings(
                    EnumSet.of(LegacySource.CCTWEAKS),
                    Collections.<Integer>emptySet(),
                    allPocketTargets)
                .size());
        assertFalse(
            LegacyUpgradeIds
                .activePocketMappings(Collections.<LegacySource>emptySet(), Collections.singleton(7), allPocketTargets)
                .containsKey(7));
        assertFalse(
            LegacyUpgradeIds
                .activePocketMappings(
                    Collections.<LegacySource>emptySet(),
                    Collections.<Integer>emptySet(),
                    Collections.singleton(21))
                .containsKey(8));
    }

    private static int mapTurtle(int id) {
        return LegacyUpgradeIds.mapTurtleId(id, Collections.<LegacySource>emptySet(), Collections.<Integer>emptySet());
    }

    private static int mapPocket(int id) {
        return LegacyUpgradeIds.mapPocketId(id, Collections.<LegacySource>emptySet(), Collections.<Integer>emptySet());
    }
}
