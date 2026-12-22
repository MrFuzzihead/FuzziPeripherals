package com.mrfuzzihead.fuzziperipherals.network.neural;

/** Common-side bridge implemented by the client-only neural control visual feedback handler. */
public interface NeuralControlClientSink {

    void swing();

    void startUse(int duration);

    void stopUse();
}
