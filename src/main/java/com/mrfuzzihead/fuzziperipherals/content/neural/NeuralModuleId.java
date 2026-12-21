package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.regex.Pattern;

/**
 * Stable namespaced neural module ID validation. IDs are exact, lowercase, bounded strings such as
 * {@code fuzziperipherals:neural_control}; whitespace, control characters and malformed namespaces are rejected.
 *
 * <p>
 * Internal K0 seam for the neural module subsystem; not a stable addon API.
 * </p>
 */
public final class NeuralModuleId {

    public static final int MAX_LENGTH = 64;

    private static final Pattern PATTERN = Pattern.compile("^[a-z0-9][a-z0-9_.-]*:[a-z0-9][a-z0-9_./-]*$");

    private NeuralModuleId() {}

    public static boolean isValid(String moduleId) {
        if (moduleId == null || moduleId.isEmpty() || moduleId.length() > MAX_LENGTH) {
            return false;
        }
        for (int i = 0; i < moduleId.length(); i++) {
            char c = moduleId.charAt(i);
            if (Character.isISOControl(c) || Character.isWhitespace(c)) {
                return false;
            }
        }
        return PATTERN.matcher(moduleId)
            .matches();
    }
}
