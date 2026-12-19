package com.mrfuzzihead.fuzziperipherals.network.neural;

/** Common-side bridge implemented by the client-only kinetic visual feedback handler. */
public interface NeuralKineticClientSink {

    void swing();

    void startUse(int duration);

    void stopUse();
}
