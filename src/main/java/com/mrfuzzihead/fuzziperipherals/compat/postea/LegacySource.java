package com.mrfuzzihead.fuzziperipherals.compat.postea;

import java.util.Set;

/** The legacy source mods whose retired registry content FuzziPeripherals can migrate through Postea. */
enum LegacySource {

    CCTWEAKS("cctweaks"),
    OPENPERIPHERAL("OpenPeripheral", "OpenPeripheralCore", "OpenPeripheralIntegration"),
    PERIPHERALS_PLUS_PLUS("PeripheralsPlusPlus");

    private final String[] modIds;

    LegacySource(String... modIds) {
        this.modIds = modIds;
    }

    String[] getModIds() {
        return modIds.clone();
    }

    /**
     * Returns true when any source mod that can still own this content is loaded. Migrations for a loaded source are
     * skipped so coexistence never rewrites live old content underneath that mod.
     */
    boolean isPresent(Set<String> loadedModIds) {
        if (loadedModIds == null) {
            return true;
        }
        for (String modId : modIds) {
            if (loadedModIds.contains(modId)) {
                return true;
            }
        }
        return false;
    }
}
