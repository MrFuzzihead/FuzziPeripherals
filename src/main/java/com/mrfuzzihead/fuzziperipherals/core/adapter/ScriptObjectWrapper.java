package com.mrfuzzihead.fuzziperipherals.core.adapter;

import java.lang.annotation.Annotation;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.ScriptObject;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Alias;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Env;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.MultipleReturn;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Optionals;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.core.converter.LuaTypeConverter;
import com.mrfuzzihead.fuzziperipherals.core.doc.ArgDoc;
import com.mrfuzzihead.fuzziperipherals.core.doc.MethodDoc;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.lua.LuaException;

/** Wraps an inline {@link ScriptObject} target as a Lua object. */
public final class ScriptObjectWrapper implements ILuaObject {

    private final Object target;
    private final IndexedMethodMap methods;

    private ScriptObjectWrapper(Object target, IndexedMethodMap methods) {
        this.target = target;
        this.methods = methods;
    }

    public static boolean isScriptObject(Object value) {
        return value != null && (value.getClass()
            .isAnnotationPresent(ScriptObject.class)
            || value.getClass()
                .isAnnotationPresent(com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptObject.class));
    }

    public static ILuaObject wrap(Object target) {
        if (!isScriptObject(target) || target instanceof ILuaObject) {
            return null;
        }
        Map<String, LuaMethod> methods = new LinkedHashMap<>();
        List<MethodDoc> docs = new ArrayList<>();
        String source = "inline:" + target.getClass()
            .getName();
        InlineAdapter adapter = new InlineAdapter(target.getClass());
        PropertyComposer.compose(adapter, methods, docs, source, "");

        Method[] candidates = target.getClass()
            .getMethods();
        Arrays.sort(
            candidates,
            Comparator.comparing(Method::getName)
                .thenComparing(Method::toGenericString));
        for (Method method : candidates) {
            ScriptCallable callable = method.getAnnotation(ScriptCallable.class);
            if (callable == null || method.isBridge() || method.isSynthetic()) {
                continue;
            }
            String name = ScriptCallable.USE_METHOD_NAME.equals(callable.name()) ? method.getName() : callable.name();
            MethodInvoker invoker = new MethodInvoker(method, name);
            List<String> returns = new ArrayList<>();
            for (com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType type : callable.returnTypes()) {
                returns.add(type.getName());
            }
            List<ArgDoc> args = invoker.argDocs;
            MethodDoc doc = new MethodDoc(name, callable.description(), source, "", returns, args);
            LuaMethod luaMethod = new LuaMethod(
                name,
                source,
                (context, luaArgs) -> invoker.invoke(context, luaArgs),
                args,
                returns,
                doc);
            MethodComposer.putMethod(methods, docs, name, luaMethod, source);
            Alias alias = method.getAnnotation(Alias.class);
            if (alias != null) {
                for (String value : alias.value()) {
                    MethodComposer.putMethod(methods, docs, value, luaMethod.renamed(value), source);
                }
            }
        }
        if (methods.isEmpty()) {
            return null;
        }
        return new ScriptObjectWrapper(target, new IndexedMethodMap(methods));
    }

    @Override
    public String[] getMethodNames() {
        return methods.getNames();
    }

    @Override
    public Object[] callMethod(ILuaContext context, int method, Object[] arguments)
        throws LuaException, InterruptedException {
        LuaMethod luaMethod = methods.get(method);
        if (luaMethod == null) {
            throw new LuaException("No such method " + method);
        }
        return luaMethod.invoke(new InvocationContext(null, context, target, 0), arguments);
    }

    private static final class InlineAdapter implements IPeripheralAdapter {

        private final Class<?> target;

        private InlineAdapter(Class<?> target) {
            this.target = target;
        }

        @Override
        public String getSourceId() {
            return "inline:" + target.getName();
        }

        @Override
        public Class<?> getTargetClass() {
            return target;
        }
    }

    private static final class MethodInvoker {

        private final Method method;
        private final String name;
        private final List<Param> params = new ArrayList<>();
        private final List<ArgDoc> argDocs = new ArrayList<>();
        private final boolean multipleReturn;

        private MethodInvoker(Method method, String name) {
            this.method = method;
            this.name = name;
            this.multipleReturn = method.isAnnotationPresent(MultipleReturn.class);
            Class<?>[] types = method.getParameterTypes();
            Annotation[][] annotations = method.getParameterAnnotations();
            boolean optionalStarted = false;
            Set<String> names = new HashSet<>();
            for (int i = 0; i < types.length; i++) {
                Arg arg = annotation(annotations[i], Arg.class);
                Env env = annotation(annotations[i], Env.class);
                boolean optional = optionalStarted || annotation(annotations[i], Optionals.class) != null;
                optionalStarted |= optional;
                if (arg != null && env != null) {
                    throw new AdapterCompositionException(method + " parameter is both @Arg and @Env");
                }
                if (arg != null) {
                    if (optional && types[i].isPrimitive()) {
                        throw new AdapterCompositionException(method + " optional argument is primitive");
                    }
                    if (!names.add(arg.name())) {
                        throw new AdapterCompositionException(method + " duplicate argument " + arg.name());
                    }
                    params.add(Param.arg(types[i], arg.name(), optional, arg.isNullable()));
                    argDocs.add(
                        new ArgDoc(
                            arg.name(),
                            arg.type() == com.mrfuzzihead.fuzziperipherals.api.adapter.method.ArgType.AUTO
                                ? LuaTypeConverter.typeName(types[i])
                                : arg.type()
                                    .getName(),
                            optional,
                            arg.description()));
                } else if (env != null) {
                    params.add(Param.env(env.value(), types[i]));
                } else {
                    throw new AdapterCompositionException(method + " parameter is neither @Arg nor @Env");
                }
            }
        }

        private Object[] invoke(InvocationContext context, Object[] luaArgs) throws LuaException {
            Object[] javaArgs = new Object[params.size()];
            int luaIndex = 0;
            for (int i = 0; i < params.size(); i++) {
                Param param = params.get(i);
                if (param.env != null) {
                    javaArgs[i] = env(context, param);
                } else {
                    Object raw = luaIndex < luaArgs.length ? luaArgs[luaIndex] : null;
                    luaIndex++;
                    javaArgs[i] = raw == null && param.optional ? null
                        : LuaTypeConverter.fromLua(raw, param.type, param.name, param.nullable || param.optional);
                }
            }
            if (luaIndex < luaArgs.length) {
                throw new LuaException(name + " takes " + luaIndex + " argument(s), got " + luaArgs.length);
            }
            Object result;
            try {
                result = method.invoke(context.getTarget(), javaArgs);
            } catch (InvocationTargetException e) {
                Throwable cause = e.getCause();
                if (cause instanceof LuaException) throw (LuaException) cause;
                throw new LuaException(cause == null ? "Java exception" : cause.toString());
            } catch (IllegalAccessException e) {
                throw new LuaException("Cannot call " + method);
            }
            if (method.getReturnType() == void.class) {
                return new Object[0];
            }
            Object[] values;
            if (result instanceof com.mrfuzzihead.fuzziperipherals.api.adapter.method.IMultiReturn) {
                values = ((com.mrfuzzihead.fuzziperipherals.api.adapter.method.IMultiReturn) result).getObjects();
            } else if (multipleReturn && result instanceof Iterable) {
                List<Object> list = new ArrayList<>();
                for (Object value : (Iterable<?>) result) list.add(value);
                values = list.toArray();
            } else if (multipleReturn && result != null
                && result.getClass()
                    .isArray()) {
                        int length = java.lang.reflect.Array.getLength(result);
                        values = new Object[length];
                        for (int i = 0; i < length; i++) values[i] = java.lang.reflect.Array.get(result, i);
                    } else {
                        values = new Object[] { result };
                    }
            Object[] converted = new Object[values.length];
            for (int i = 0; i < values.length; i++) converted[i] = LuaTypeConverter.toLua(values[i]);
            return converted;
        }

        private static Object env(InvocationContext context, Param param) throws LuaException {
            switch (param.env) {
                case "context":
                    return context.getLuaContext();
                case "target":
                    return context.getTarget();
                case "computer":
                    if (context.getComputer() == null) throw new LuaException("No computer available");
                    return context.getComputer();
                case "side":
                    return context.getSide();
                case "architecture":
                    return context.getArchitecture();
                default:
                    throw new LuaException("Unsupported @Env " + param.env + " on script object");
            }
        }

        private static <T extends Annotation> T annotation(Annotation[] annotations, Class<T> type) {
            for (Annotation annotation : annotations) {
                if (type.isInstance(annotation)) return type.cast(annotation);
            }
            return null;
        }
    }

    private static final class Param {

        private final Class<?> type;
        private final String name;
        private final boolean optional;
        private final boolean nullable;
        private final String env;

        private Param(Class<?> type, String name, boolean optional, boolean nullable, String env) {
            this.type = type;
            this.name = name;
            this.optional = optional;
            this.nullable = nullable;
            this.env = env;
        }

        private static Param arg(Class<?> type, String name, boolean optional, boolean nullable) {
            return new Param(type, name, optional, nullable, null);
        }

        private static Param env(String env, Class<?> type) {
            return new Param(type, env, false, false, env);
        }
    }
}
