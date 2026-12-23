package com.mrfuzzihead.fuzziperipherals.compat.postea;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Pure legacy -> Fuzzi upgrade id tables. Rewrites are guarded by source mod availability and live-registry
 * collisions; unknown ids are preserved.
 */
final class LegacyUpgradeIds {

    private static final Map<Integer, Integer> TURTLE_BY_SOURCE;
    private static final Map<Integer, LegacySource> TURTLE_SOURCES;
    private static final Map<Integer, Integer> POCKET_BY_SOURCE;
    private static final Map<Integer, LegacySource> POCKET_SOURCES;

    static {
        Map<Integer, Integer> turtle = new LinkedHashMap<>();
        Map<Integer, LegacySource> turtleSources = new LinkedHashMap<>();
        // CCTweaks
        add(turtle, turtleSources, 332, 400, LegacySource.CCTWEAKS);
        add(turtle, turtleSources, 333, 401, LegacySource.CCTWEAKS);
        // OpenPeripheral Addons
        add(turtle, turtleSources, 180, 402, LegacySource.OPENPERIPHERAL);
        // Peripherals++
        add(turtle, turtleSources, 102, 402, LegacySource.PERIPHERALS_PLUS_PLUS);
        add(turtle, turtleSources, 103, 419, LegacySource.PERIPHERALS_PLUS_PLUS);
        add(turtle, turtleSources, 104, 404, LegacySource.PERIPHERALS_PLUS_PLUS);
        add(turtle, turtleSources, 107, 408, LegacySource.PERIPHERALS_PLUS_PLUS);
        add(turtle, turtleSources, 108, 410, LegacySource.PERIPHERALS_PLUS_PLUS);
        add(turtle, turtleSources, 109, 409, LegacySource.PERIPHERALS_PLUS_PLUS);
        add(turtle, turtleSources, 128, 420, LegacySource.PERIPHERALS_PLUS_PLUS);
        add(turtle, turtleSources, 129, 418, LegacySource.PERIPHERALS_PLUS_PLUS);
        add(turtle, turtleSources, 130, 421, LegacySource.PERIPHERALS_PLUS_PLUS);
        add(turtle, turtleSources, 131, 412, LegacySource.PERIPHERALS_PLUS_PLUS);
        add(turtle, turtleSources, 147, 413, LegacySource.PERIPHERALS_PLUS_PLUS);
        TURTLE_BY_SOURCE = Collections.unmodifiableMap(turtle);
        TURTLE_SOURCES = Collections.unmodifiableMap(turtleSources);

        Map<Integer, Integer> pocket = new LinkedHashMap<>();
        Map<Integer, LegacySource> pocketSources = new LinkedHashMap<>();
        add(pocket, pocketSources, 7, 21, LegacySource.PERIPHERALS_PLUS_PLUS);
        add(pocket, pocketSources, 8, 20, LegacySource.PERIPHERALS_PLUS_PLUS);
        POCKET_BY_SOURCE = Collections.unmodifiableMap(pocket);
        POCKET_SOURCES = Collections.unmodifiableMap(pocketSources);
    }

    private LegacyUpgradeIds() {}

    private static void add(Map<Integer, Integer> targets, Map<Integer, LegacySource> sources, int oldId, int newId,
        LegacySource source) {
        targets.put(oldId, newId);
        sources.put(oldId, source);
    }

    static Map<Integer, Integer> turtleTargets() {
        return TURTLE_BY_SOURCE;
    }

    static Map<Integer, Integer> pocketTargets() {
        return POCKET_BY_SOURCE;
    }

    static LegacySource turtleSource(int oldId) {
        return TURTLE_SOURCES.get(oldId);
    }

    static LegacySource pocketSource(int oldId) {
        return POCKET_SOURCES.get(oldId);
    }

    /**
     * Maps one turtle upgrade id.
     *
     * @param oldId          saved numeric id
     * @param skippedSources source mods that are still loaded and must not be rewritten
     * @param occupiedNewIds live upgrade ids that must not be shadowed by a migration
     */
    static Map<Integer, Integer> activeTurtleMappings(Set<LegacySource> skippedSources, Set<Integer> occupiedOldIds,
        Set<Integer> availableTargetIds) {
        return activeMappings(TURTLE_BY_SOURCE, TURTLE_SOURCES, skippedSources, occupiedOldIds, availableTargetIds);
    }

    static Map<Integer, Integer> activePocketMappings(Set<LegacySource> skippedSources, Set<Integer> occupiedOldIds,
        Set<Integer> availableTargetIds) {
        return activeMappings(POCKET_BY_SOURCE, POCKET_SOURCES, skippedSources, occupiedOldIds, availableTargetIds);
    }

    private static Map<Integer, Integer> activeMappings(Map<Integer, Integer> table, Map<Integer, LegacySource> sources,
        Set<LegacySource> skippedSources, Set<Integer> occupiedOldIds, Set<Integer> availableTargetIds) {
        Map<Integer, Integer> active = new LinkedHashMap<>();
        if (skippedSources == null) {
            skippedSources = Collections.emptySet();
        }
        if (occupiedOldIds == null) {
            occupiedOldIds = Collections.emptySet();
        }
        if (availableTargetIds == null) {
            availableTargetIds = Collections.emptySet();
        }
        for (Map.Entry<Integer, Integer> entry : table.entrySet()) {
            int oldId = entry.getKey();
            int newId = entry.getValue();
            if (skippedSources.contains(sources.get(oldId))) {
                continue;
            }
            if (occupiedOldIds.contains(oldId)) {
                continue;
            }
            if (!availableTargetIds.contains(newId)) {
                continue;
            }
            active.put(oldId, newId);
        }
        return Collections.unmodifiableMap(active);
    }

    static int mapTurtleId(int oldId, Set<LegacySource> skippedSources, Set<Integer> occupiedNewIds) {
        Integer mapped = TURTLE_BY_SOURCE.get(oldId);
        if (mapped == null) {
            return oldId;
        }
        LegacySource source = TURTLE_SOURCES.get(oldId);
        if (skippedSources != null && skippedSources.contains(source)) {
            return oldId;
        }
        if (occupiedNewIds != null && occupiedNewIds.contains(oldId) && oldId != mapped) {
            // Another live mod still owns the old numeric id; rewriting would corrupt its upgrade.
            return oldId;
        }
        return mapped;
    }

    static int mapPocketId(int oldId, Set<LegacySource> skippedSources, Set<Integer> occupiedNewIds) {
        Integer mapped = POCKET_BY_SOURCE.get(oldId);
        if (mapped == null) {
            return oldId;
        }
        LegacySource source = POCKET_SOURCES.get(oldId);
        if (skippedSources != null && skippedSources.contains(source)) {
            return oldId;
        }
        if (occupiedNewIds != null && occupiedNewIds.contains(oldId) && oldId != mapped) {
            return oldId;
        }
        return mapped;
    }
}
