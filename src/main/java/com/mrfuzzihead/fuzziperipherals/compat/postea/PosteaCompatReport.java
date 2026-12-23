package com.mrfuzzihead.fuzziperipherals.compat.postea;

/** Postea-free status snapshot exposed for diagnostics and game tests. */
public final class PosteaCompatReport {

    private static volatile String summary = "not installed";
    private static volatile int blockMappings;
    private static volatile int itemMappings;
    private static volatile int turtleUpgradeIds;
    private static volatile int pocketUpgradeIds;
    private static volatile String skippedSources = "";

    private PosteaCompatReport() {}

    static void update(String summary, int blockMappings, int itemMappings, int turtleUpgradeIds, int pocketUpgradeIds,
        String skippedSources) {
        PosteaCompatReport.summary = summary == null ? "" : summary;
        PosteaCompatReport.blockMappings = blockMappings;
        PosteaCompatReport.itemMappings = itemMappings;
        PosteaCompatReport.turtleUpgradeIds = turtleUpgradeIds;
        PosteaCompatReport.pocketUpgradeIds = pocketUpgradeIds;
        PosteaCompatReport.skippedSources = skippedSources == null ? "" : skippedSources;
    }

    public static String getSummary() {
        return summary;
    }

    public static int getBlockMappings() {
        return blockMappings;
    }

    public static int getItemMappings() {
        return itemMappings;
    }

    public static int getTurtleUpgradeIds() {
        return turtleUpgradeIds;
    }

    public static int getPocketUpgradeIds() {
        return pocketUpgradeIds;
    }

    public static String getSkippedSources() {
        return skippedSources;
    }
}
