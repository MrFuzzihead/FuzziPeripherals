package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.Map;

/**
 * Host abstraction for the item-hosted neural interface. N1 defines the contract and registry shell; v1 runtime
 * lifecycle is player-only and implemented in N2. Keep this interface independent of {@code EntityPlayer} so future
 * mob hosts can implement it without Baubles assumptions.
 */
public interface NeuralHost {

    int getComputerId();

    String getHostId();

    /** Friendly owner display name, with a stable id fallback when no name is available. */
    String getOwner();

    /** Stable owner UUID string used for identity and authorization. */
    String getOwnerId();

    String getLabel();

    String setLabel(String label);

    boolean isWorn();

    boolean isBoundToGlasses();

    String getBoundGlassesTerminal();

    Map<String, Object> getCapabilities();
}
