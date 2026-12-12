package com.mrfuzzihead.fuzziperipherals.core.architecture;

import com.mrfuzzihead.fuzziperipherals.api.architecture.IArchitecture;
import com.mrfuzzihead.fuzziperipherals.api.helpers.Index;
import com.mrfuzzihead.fuzziperipherals.core.adapter.ScriptObjectWrapper;

/** ComputerCraft implementation of the architecture hook. */
public final class ComputerCraftArchitecture implements IArchitecture {

    public static final ComputerCraftArchitecture INSTANCE = new ComputerCraftArchitecture();

    private ComputerCraftArchitecture() {}

    @Override
    public String architecture() {
        return "ComputerCraft";
    }

    @Override
    public Object wrapObject(Object target) {
        return ScriptObjectWrapper.wrap(target);
    }

    @Override
    public Index createIndex(int value) {
        return Index.fromJava(value, 1);
    }

    @Override
    public Object getConverter() {
        return null;
    }
}
