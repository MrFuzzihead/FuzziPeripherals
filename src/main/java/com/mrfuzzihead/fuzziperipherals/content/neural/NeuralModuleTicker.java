package com.mrfuzzihead.fuzziperipherals.content.neural;

/**
 * Optional server-tick hook for active neural module targets. Called only while the owning neural host is active and
 * worn; targets must still verify their own context/state before touching hardware.
 */
public interface NeuralModuleTicker {

    void onServerTick(NeuralModuleContext context);
}
