package com.mrfuzzihead.fuzziperipherals.network.glasses;

/** Client-side hook installed by ClientProxy; keeps the common packet class free of client imports. */
public interface GlassesClientSink {

    void accept(GlassesSnapshotMessage message);

    void accept(GlassesTypedSnapshotMessage message);

    void captureConfig(GlassesCaptureConfigMessage message);

    void clear(long terminalId);
}
