package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Boundary coverage for the server-tick task queue used by computer host lifecycle work. */
class GlassesServerEventsTasksTest {

    @AfterEach
    void cleanup() {
        GlassesServerEvents.reset();
    }

    @Test
    void drainRunsRemainingTasksAfterOneTaskThrows() {
        GlassesServerEvents.reset();
        AtomicBoolean ran = new AtomicBoolean();
        GlassesServerEvents.enqueueTask(new Runnable() {

            @Override
            public void run() {
                throw new IllegalStateException("bad host task");
            }
        });
        GlassesServerEvents.enqueueTask(() -> ran.set(true));

        GlassesServerEvents.drainTasksForTest();

        assertTrue(ran.get(), "one failing queued task must not stop later lifecycle work");
    }

    @Test
    void nullTasksAreIgnoredAndResetDropsQueuedWork() {
        GlassesServerEvents.reset();
        AtomicBoolean ran = new AtomicBoolean();
        GlassesServerEvents.enqueueTask(null);
        GlassesServerEvents.enqueueTask(() -> ran.set(true));

        GlassesServerEvents.reset();
        GlassesServerEvents.drainTasksForTest();

        assertFalse(ran.get());
    }

    @Test
    void tickWithoutAServerStillDrainsQueuedTasks() {
        GlassesServerEvents.reset();
        AtomicBoolean ran = new AtomicBoolean();
        GlassesServerEvents.enqueueTask(() -> ran.set(true));

        GlassesServerEvents.tick();

        assertTrue(ran.get());
    }
}
