package com.mrfuzzihead.fuzziperipherals.content.glasses;

/**
 * Small host-family hook used when a computer's {@code glasses} Lua API is created.
 *
 * <p>
 * The glasses module owns the API factory, but only the neural module knows which persistent computer ids belong to
 * item-hosted neural computers. That module registers a neural-id predicate during pre-init; without it every
 * non-pocket id keeps the fixed-Computer host.
 * </p>
 */
public final class ComputerHostResolver {

    public interface NeuralResolver {

        boolean isNeural(int computerId);
    }

    private static final NeuralResolver NONE = new NeuralResolver() {

        @Override
        public boolean isNeural(int computerId) {
            return false;
        }
    };

    private static volatile NeuralResolver neuralResolver = NONE;

    private ComputerHostResolver() {}

    public static void registerNeuralResolver(NeuralResolver resolver) {
        neuralResolver = resolver == null ? NONE : resolver;
    }

    public static boolean isNeuralComputer(int computerId) {
        if (computerId <= 0) {
            return false;
        }
        NeuralResolver current = neuralResolver;
        if (current == null) {
            return false;
        }
        try {
            return current.isNeural(computerId);
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    /** Build the server host for a computer id using neural, pocket and fixed-Computer priority. */
    static ComputerGlassesHost createHost(int computerId) {
        if (isNeuralComputer(computerId)) {
            return new NeuralComputerGlassesHost(computerId);
        }
        if (PocketComputers.isPocketComputer(computerId)) {
            return new PocketComputerGlassesHost(computerId);
        }
        return new ComputerGlassesHost(computerId);
    }

    public static void resetForTest() {
        neuralResolver = NONE;
    }
}
