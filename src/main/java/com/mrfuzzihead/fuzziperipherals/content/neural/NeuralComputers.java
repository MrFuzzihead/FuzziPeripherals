package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side registry of ComputerCraft computer ids expected to be item-hosted neural computers.
 *
 * <p>
 * Neural ids must be marked before {@code new NeuralComputer(...)} runs because the ComputerCraft core injects Lua
 * API factories during computer construction. {@code GlassesComputerApi} consults this registry through
 * {@code ComputerHostResolver} so a neural id receives {@code NeuralComputerGlassesHost} while fixed, pocket and debug
 * hosts keep their existing selection rules.
 * </p>
 */
public final class NeuralComputers {

    private static final Set<Integer> EXPECTED = Collections.newSetFromMap(new ConcurrentHashMap<Integer, Boolean>());

    private NeuralComputers() {}

    public static void expect(int computerId) {
        if (computerId > 0) {
            EXPECTED.add(computerId);
        }
    }

    public static boolean isExpected(int computerId) {
        return computerId > 0 && EXPECTED.contains(computerId);
    }

    public static void clear(int computerId) {
        if (computerId > 0) {
            EXPECTED.remove(computerId);
        }
    }

    public static int size() {
        return EXPECTED.size();
    }

    public static void reset() {
        EXPECTED.clear();
    }
}
