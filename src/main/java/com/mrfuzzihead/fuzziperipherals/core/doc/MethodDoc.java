package com.mrfuzzihead.fuzziperipherals.core.doc;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mrfuzzihead.fuzziperipherals.core.converter.LuaTypeConverter;

/**
 * Documentation for one script-callable method, in the shape OpenPeripheral's {@code docs} program expects.
 */
public final class MethodDoc {

    private final String name;
    private final String description;
    private final String source;
    private final String featureGroup;
    private final List<String> returnTypes;
    private final List<ArgDoc> args;

    public MethodDoc(String name, String description, String source, String featureGroup, List<String> returnTypes,
        List<ArgDoc> args) {
        this.name = name;
        this.description = description == null ? "" : description;
        this.source = source == null ? "" : source;
        this.featureGroup = featureGroup == null ? "" : featureGroup;
        this.returnTypes = returnTypes;
        this.args = args;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getSource() {
        return source;
    }

    public String getFeatureGroup() {
        return featureGroup;
    }

    public List<String> getReturnTypes() {
        return returnTypes;
    }

    public List<ArgDoc> getArgs() {
        return args;
    }

    public Map<Object, Object> toLua() {
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("description", description);
        result.put("source", source);
        result.put("featureGroup", featureGroup);
        result.put("returnTypes", LuaTypeConverter.toLua(returnTypes));
        Map<Object, Object> argTable = new LinkedHashMap<>();
        for (ArgDoc arg : args) {
            argTable.put(arg.getName(), LuaTypeConverter.toLua(arg.toLua()));
        }
        result.put("args", argTable);
        return result;
    }
}
