package com.mrfuzzihead.fuzziperipherals.content.neural;

/** Deterministic invalidation reasons delivered to {@link NeuralModuleLifecycle} targets. */
public enum NeuralModuleInvalidationReason {
    /** The module entry was removed from the neural item's module storage. */
    REMOVED,
    /** The neural interface item is no longer worn. */
    UNWORN,
    /** The owning player died. */
    DEATH,
    /** The owning player logged out or left the online scan. */
    LOGOUT,
    /** The host left its world or changed dimension. */
    DIMENSION_CHANGE,
    /** A duplicate item/computer identity invalidated this host. */
    DUPLICATE,
    /** The persisted owner identity changed or mismatched. */
    OWNER_CHANGE,
    /** Config, registry or allowlist/denylist gating disabled the module. */
    DISABLED,
    /** The module definition's host/config support check rejected the context. */
    UNSUPPORTED,
    /** The server stopped or the host manager reset. */
    SERVER_STOP,
    /** The host's world unloaded. */
    WORLD_UNLOAD,
    /** The host was replaced by a different active host identity. */
    REPLACED,
    /** Activation or another runtime failure forced cleanup. */
    ERROR
}
