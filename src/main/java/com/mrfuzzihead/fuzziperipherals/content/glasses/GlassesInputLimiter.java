package com.mrfuzzihead.fuzziperipherals.content.glasses;

/** Small per-tick input budget. */
final class GlassesInputLimiter {

    private int budget;

    void beginTick(int limit) {
        budget = Math.max(0, limit);
    }

    boolean consume() {
        if (budget <= 0) {
            return false;
        }
        budget--;
        return true;
    }
}
