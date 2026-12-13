package com.mrfuzzihead.fuzziperipherals.core.adapter;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import com.mrfuzzihead.fuzziperipherals.api.adapter.method.IMultiReturn;
import com.mrfuzzihead.fuzziperipherals.core.converter.LuaTypeConverter;
import com.mrfuzzihead.fuzziperipherals.core.doc.ArgDoc;
import com.mrfuzzihead.fuzziperipherals.core.doc.MethodDoc;

import dan200.computercraft.api.lua.LuaException;

/**
 * One callable adapter method: metadata, argument binding and execution.
 */
public final class LuaMethod {

    private enum BindingKind {
        TARGET,
        ARG,
        ENV_COMPUTER,
        ENV_CONTEXT,
        ENV_TARGET,
        ENV_SIDE,
        ENV_ARCHITECTURE
    }

    static final class Binding {

        private final BindingKind kind;
        private final Class<?> type;
        private final String name;
        private final boolean nullable;
        private final boolean optional;

        private Binding(BindingKind kind, Class<?> type, String name, boolean nullable, boolean optional) {
            this.kind = kind;
            this.type = type;
            this.name = name;
            this.nullable = nullable;
            this.optional = optional;
        }
    }

    /** Synthetic invocation used by property accessors. */
    public interface PropertyInvoker {

        Object[] invoke(InvocationContext context, Object[] args) throws LuaException;
    }

    private final Object adapter;
    private final Method method;
    private final PropertyInvoker propertyInvoker;
    private final boolean returnsValue;
    private final String name;
    private final String sourceId;
    private final boolean asynchronous;
    private final boolean multipleReturn;
    private final boolean validateReturn;
    private final List<Binding> bindings;
    private final List<String> returnTypes;
    private final MethodDoc doc;

    LuaMethod(Object adapter, Method method, String name, String sourceId, boolean asynchronous, boolean multipleReturn,
        boolean validateReturn, List<Binding> bindings, List<String> returnTypes, MethodDoc doc) {
        this(
            adapter,
            method,
            null,
            method != null && method.getReturnType() != void.class,
            name,
            sourceId,
            asynchronous,
            multipleReturn,
            validateReturn,
            bindings,
            returnTypes,
            doc);
    }

    private LuaMethod(Object adapter, Method method, PropertyInvoker propertyInvoker, boolean returnsValue, String name,
        String sourceId, boolean asynchronous, boolean multipleReturn, boolean validateReturn, List<Binding> bindings,
        List<String> returnTypes, MethodDoc doc) {
        this.adapter = adapter;
        this.method = method;
        this.propertyInvoker = propertyInvoker;
        this.returnsValue = returnsValue;
        this.name = name;
        this.sourceId = sourceId;
        this.asynchronous = asynchronous;
        this.multipleReturn = multipleReturn;
        this.validateReturn = validateReturn;
        this.bindings = Collections.unmodifiableList(new ArrayList<>(bindings));
        this.returnTypes = Collections.unmodifiableList(new ArrayList<>(returnTypes));
        this.doc = doc;
    }

    LuaMethod(String name, String sourceId, PropertyInvoker propertyInvoker, List<ArgDoc> args,
        List<String> returnTypes, MethodDoc doc) {
        this.adapter = null;
        this.method = null;
        this.propertyInvoker = propertyInvoker;
        this.returnsValue = true;
        this.name = name;
        this.sourceId = sourceId;
        this.asynchronous = false;
        this.multipleReturn = false;
        this.validateReturn = false;
        this.bindings = Collections.emptyList();
        this.returnTypes = Collections.unmodifiableList(new ArrayList<>(returnTypes));
        this.doc = doc;
    }

    public String getName() {
        return name;
    }

    public String getSourceId() {
        return sourceId;
    }

    public boolean isAsynchronous() {
        return asynchronous;
    }

    public List<String> getReturnTypes() {
        return returnTypes;
    }

    LuaMethod renamed(String alias) {
        MethodDoc aliasDoc = new MethodDoc(
            alias,
            doc.getDescription(),
            doc.getSource(),
            doc.getFeatureGroup(),
            doc.getReturnTypes(),
            doc.getArgs());
        return new LuaMethod(
            adapter,
            method,
            propertyInvoker,
            returnsValue,
            alias,
            sourceId,
            asynchronous,
            multipleReturn,
            validateReturn,
            bindings,
            returnTypes,
            aliasDoc);
    }

    public MethodDoc getDoc() {
        return doc;
    }

    public List<ArgDoc> getArgs() {
        return doc.getArgs();
    }

    static Binding target(Class<?> type) {
        return new Binding(BindingKind.TARGET, type, null, false, false);
    }

    static Binding arg(Class<?> type, String name, boolean nullable, boolean optional) {
        return new Binding(BindingKind.ARG, type, name, nullable, optional);
    }

    static Binding env(String name, Class<?> type) {
        BindingKind kind;
        if ("computer".equals(name)) {
            kind = BindingKind.ENV_COMPUTER;
        } else if ("context".equals(name)) {
            kind = BindingKind.ENV_CONTEXT;
        } else if ("target".equals(name)) {
            kind = BindingKind.ENV_TARGET;
        } else if ("side".equals(name)) {
            kind = BindingKind.ENV_SIDE;
        } else if ("architecture".equals(name)) {
            kind = BindingKind.ENV_ARCHITECTURE;
        } else {
            throw new AdapterCompositionException(
                "Unknown @Env name '" + name + "'; expected computer, context, target or side");
        }
        return new Binding(kind, type, null, false, false);
    }

    /**
     * Invoke the method. Callers that need suspension should use {@link #isAsynchronous()} and run this on the main
     * thread through {@code ILuaContext#executeMainThreadTask}.
     */
    public Object[] invoke(InvocationContext context, Object[] luaArgs) throws LuaException, InterruptedException {
        if (propertyInvoker != null) {
            return propertyInvoker.invoke(context, luaArgs == null ? new Object[0] : luaArgs);
        }
        Object[] javaArgs = new Object[bindings.size()];
        int luaIndex = 0;

        for (int i = 0; i < bindings.size(); i++) {
            Binding binding = bindings.get(i);
            switch (binding.kind) {
                case TARGET:
                case ENV_TARGET:
                    javaArgs[i] = context.getTarget();
                    break;
                case ENV_COMPUTER:
                    javaArgs[i] = context.getComputer();
                    break;
                case ENV_CONTEXT:
                    javaArgs[i] = context.getLuaContext();
                    break;
                case ENV_SIDE:
                    javaArgs[i] = context.getSide();
                    break;
                case ENV_ARCHITECTURE:
                    javaArgs[i] = context.getArchitecture();
                    break;
                case ARG:
                    Object raw = luaIndex < luaArgs.length ? luaArgs[luaIndex] : null;
                    luaIndex++;
                    if (raw == null && binding.optional) {
                        javaArgs[i] = null;
                    } else {
                        javaArgs[i] = LuaTypeConverter
                            .fromLua(raw, binding.type, binding.name, binding.nullable || binding.optional);
                    }
                    break;
                default:
                    throw new AdapterCompositionException("Unknown argument binding " + binding.kind);
            }
        }

        if (luaIndex < luaArgs.length) {
            throw new LuaException(
                name + " takes "
                    + luaIndex
                    + " argument(s), got "
                    + luaArgs.length
                    + "; extra arguments are not silently ignored");
        }

        Object result;
        try {
            result = method.invoke(adapter, javaArgs);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof LuaException) {
                throw (LuaException) cause;
            }
            if (cause instanceof InterruptedException) {
                throw (InterruptedException) cause;
            }
            String message = cause == null ? "Java Exception Thrown" : cause.toString();
            LuaException luaException = new LuaException(message);
            luaException.initCause(cause);
            throw luaException;
        } catch (IllegalAccessException e) {
            throw new AdapterCompositionException("Cannot call " + method + " on " + adapter.getClass(), e);
        }

        return convertResult(result);
    }

    private Object[] convertResult(Object result) throws LuaException {
        if (!returnsValue) {
            return new Object[0];
        }

        if (result instanceof dan200.computercraft.api.lua.MethodResult) {
            // The Cobalt bridge accepts a single-element MethodResult sentinel and suspends the
            // coroutine. Do not pass it through LuaTypeConverter, which would turn it into nil.
            return new Object[] { result };
        }

        Object[] values;
        if (result instanceof IMultiReturn) {
            values = ((IMultiReturn) result).getObjects();
        } else if (multipleReturn && result instanceof Collection) {
            values = ((Collection<?>) result).toArray();
        } else if (multipleReturn && result != null
            && result.getClass()
                .isArray()) {
                    int length = java.lang.reflect.Array.getLength(result);
                    values = new Object[length];
                    for (int i = 0; i < length; i++) {
                        values[i] = java.lang.reflect.Array.get(result, i);
                    }
                } else
            if (result instanceof Object[]) {
                values = (Object[]) result;
            } else {
                values = new Object[] { result };
            }

        Object[] converted = new Object[values.length];
        for (int i = 0; i < values.length; i++) {
            converted[i] = LuaTypeConverter.toLua(values[i]);
        }

        if (validateReturn && !returnTypes.isEmpty() && converted.length != returnTypes.size()) {
            throw new LuaException(
                "Adapter bug: " + name
                    + " declared "
                    + returnTypes.size()
                    + " return value(s) but produced "
                    + converted.length);
        }
        return converted;
    }
}
