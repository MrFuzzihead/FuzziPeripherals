package com.mrfuzzihead.fuzziperipherals.core.doc;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The source of truth for {@code getAdvancedMethodsData()} and the {@code /fuzzip/docs} program.
 */
public final class DocRegistry {

    private DocRegistry() {}

    /**
     * Build the Lua table returned by {@code getAdvancedMethodsData()}.
     *
     * <p>
     * The shape matches OpenPeripheral's: {@code docs[method] = { description, source, returnTypes, args }}. It is a
     * map so Cobalt converts it to a Lua table with string keys.
     * </p>
     */
    public static Map<Object, Object> toLua(List<MethodDoc> methods) {
        Map<Object, Object> result = new LinkedHashMap<>();
        for (MethodDoc method : methods) {
            result.put(method.getName(), method.toLua());
        }
        return result;
    }

    /** Build the plain-text form used by {@code /fuzziperipherals docs}. */
    public static List<String> toLines(String peripheralType, List<MethodDoc> methods) {
        if (methods.isEmpty()) {
            return Collections.singletonList(peripheralType + ": no documented methods");
        }
        List<String> lines = new ArrayList<>();
        lines.add(peripheralType + ":");
        for (MethodDoc method : methods) {
            StringBuilder line = new StringBuilder("  ").append(method.getName())
                .append('(');
            for (int i = 0; i < method.getArgs()
                .size(); i++) {
                if (i > 0) line.append(", ");
                ArgDoc arg = method.getArgs()
                    .get(i);
                line.append(arg.getName())
                    .append(": ")
                    .append(arg.getType());
                if (arg.isOptional()) line.append('?');
            }
            line.append(')');
            if (!method.getReturnTypes()
                .isEmpty()) {
                line.append(" -> ")
                    .append(String.join(", ", method.getReturnTypes()));
            }
            if (!method.getDescription()
                .isEmpty()) {
                line.append(" -- ")
                    .append(method.getDescription());
            }
            lines.add(line.toString());
        }
        return lines;
    }
}
