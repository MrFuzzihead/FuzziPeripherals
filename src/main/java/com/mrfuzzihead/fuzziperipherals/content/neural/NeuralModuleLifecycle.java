package com.mrfuzzihead.fuzziperipherals.content.neural;

/**
 * Explicit lifecycle hooks for a neural module target object. Activation is invoked once after the target is created
 * and before its handle is exposed; invalidation is invoked once when the activation ends, before its context clears
 * references.
 */
public interface NeuralModuleLifecycle {

    void onActivate(NeuralModuleContext context);

    void onInvalidate(NeuralModuleContext context, NeuralModuleInvalidationReason reason);
}
