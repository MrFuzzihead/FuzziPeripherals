package com.mrfuzzihead.fuzziperipherals.content.tool;

/** Keeps a suspending {@code MethodResult} inside the single-element array CC's bridge expects. */
final class ToolLuaResults {

    private ToolLuaResults() {}

    static Object[] wrap(Object result) {
        return result instanceof Object[] ? (Object[]) result : new Object[] { result };
    }
}
