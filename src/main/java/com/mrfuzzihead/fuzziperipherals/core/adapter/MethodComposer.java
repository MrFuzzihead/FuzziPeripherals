package com.mrfuzzihead.fuzziperipherals.core.adapter;

import java.lang.annotation.Annotation;
import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.mrfuzzihead.fuzziperipherals.api.adapter.Asynchronous;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Alias;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Arg;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ArgType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Env;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.MultipleReturn;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.Optionals;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ReturnType;
import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ScriptCallable;
import com.mrfuzzihead.fuzziperipherals.api.architecture.FeatureGroup;
import com.mrfuzzihead.fuzziperipherals.api.peripheral.PeripheralTypeId;
import com.mrfuzzihead.fuzziperipherals.core.converter.LuaTypeConverter;
import com.mrfuzzihead.fuzziperipherals.core.doc.ArgDoc;
import com.mrfuzzihead.fuzziperipherals.core.doc.MethodDoc;

/**
 * Scans one adapter and turns its {@code @ScriptCallable} methods into an indexed method map plus documentation.
 */
public final class MethodComposer {

    private MethodComposer() {}

    public static ComposedAdapter compose(IPeripheralAdapter adapter) {
        String sourceId = adapter.getSourceId();
        if (sourceId == null || sourceId.trim()
            .isEmpty()) {
            throw new AdapterCompositionException(adapter.getClass() + " returned an empty source id");
        }

        String type = peripheralType(adapter);

        Map<String, LuaMethod> methods = new LinkedHashMap<>();
        List<MethodDoc> docs = new ArrayList<>();
        Set<String> adapterFeatureGroups = new LinkedHashSet<>();
        boolean callableSeen = false;

        Method[] candidates = adapter.getClass()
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
            if (Modifier.isAbstract(method.getModifiers())) {
                throw new AdapterCompositionException("@ScriptCallable method must not be abstract: " + method);
            }
            callableSeen = true;

            Set<String> methodFeatureGroups = featureGroups(adapter.getClass(), method);
            if (!FeatureGroups.isEnabled(methodFeatureGroups)) {
                continue;
            }
            adapterFeatureGroups.addAll(methodFeatureGroups);
            String featureGroup = String.join(",", methodFeatureGroups);

            String luaName = ScriptCallable.USE_METHOD_NAME.equals(callable.name()) ? method.getName()
                : callable.name();
            if (luaName == null || luaName.trim()
                .isEmpty()) {
                throw new AdapterCompositionException("Empty Lua name on " + method);
            }

            Asynchronous methodAsynchronous = method.getAnnotation(Asynchronous.class);
            boolean asynchronous = callable.asynchronous()
                || (methodAsynchronous != null ? methodAsynchronous.value() : classAsynchronous(adapter.getClass()));
            List<String> returnTypes = returnTypes(callable, method);

            LuaMethod composed = composeMethod(
                adapter,
                method,
                luaName,
                sourceId,
                featureGroup,
                asynchronous,
                callable,
                returnTypes);

            putMethod(methods, docs, luaName, composed, sourceId);

            Alias aliases = method.getAnnotation(Alias.class);
            if (aliases != null) {
                for (String alias : aliases.value()) {
                    if (alias == null || alias.trim()
                        .isEmpty()) {
                        throw new AdapterCompositionException("Empty @Alias on " + method);
                    }
                    putMethod(methods, docs, alias.trim(), composed.renamed(alias.trim()), sourceId);
                }
            }
        }

        PropertyComposer.compose(adapter, methods, docs, sourceId, String.join(",", adapterFeatureGroups));

        if (methods.isEmpty()) {
            if (callableSeen) {
                return new ComposedAdapter(
                    adapter,
                    sourceId,
                    type,
                    "",
                    adapter.getAdditionalTypes(),
                    new IndexedMethodMap(methods),
                    docs);
            }
            throw new AdapterCompositionException("Adapter " + sourceId + " has no @ScriptCallable methods");
        }

        return new ComposedAdapter(
            adapter,
            sourceId,
            type,
            String.join(",", adapterFeatureGroups),
            adapter.getAdditionalTypes(),
            new IndexedMethodMap(methods),
            docs);
    }

    private static LuaMethod composeMethod(IPeripheralAdapter adapter, Method method, String luaName, String sourceId,
        String featureGroup, boolean asynchronous, ScriptCallable callable, List<String> returnTypes) {
        Class<?>[] parameterTypes = method.getParameterTypes();
        Annotation[][] parameterAnnotations = method.getParameterAnnotations();
        List<LuaMethod.Binding> bindings = new ArrayList<>();
        List<ArgDoc> argDocs = new ArrayList<>();

        boolean targetSeen = false;
        boolean optionalStarted = false;
        Set<String> argNames = new HashSet<>();

        for (int i = 0; i < parameterTypes.length; i++) {
            Class<?> type = parameterTypes[i];
            Arg arg = annotation(parameterAnnotations[i], Arg.class);
            Env env = annotation(parameterAnnotations[i], Env.class);
            boolean optionalMarker = annotation(parameterAnnotations[i], Optionals.class) != null;

            if (optionalMarker) {
                optionalStarted = true;
            }

            if (arg != null && env != null) {
                throw new AdapterCompositionException(method + " parameter " + i + " is both @Arg and @Env");
            }

            if (arg != null) {
                boolean nullable = arg.isNullable();
                boolean optional = optionalStarted || nullable;
                if (optional && type.isPrimitive()) {
                    throw new AdapterCompositionException(
                        method + " argument '" + arg.name() + "' is optional but has primitive type " + type);
                }
                if (!argNames.add(arg.name())) {
                    throw new AdapterCompositionException(method + " declares argument '" + arg.name() + "' twice");
                }
                bindings.add(LuaMethod.arg(type, arg.name(), nullable, optional));
                String docType = arg.type() == ArgType.AUTO ? LuaTypeConverter.typeName(type)
                    : arg.type()
                        .getName();
                argDocs.add(new ArgDoc(arg.name(), docType, optional, arg.description()));
            } else if (env != null) {
                validateEnvType(method, env.value(), type);
                bindings.add(LuaMethod.env(env.value(), type));
            } else if (!targetSeen && i == 0 && type.isAssignableFrom(adapter.getTargetClass())) {
                targetSeen = true;
                bindings.add(LuaMethod.target(type));
            } else {
                throw new AdapterCompositionException(
                    method + " parameter " + i + " is neither the target, @Arg nor @Env");
            }
        }

        String description = callable.description();
        MethodDoc doc = new MethodDoc(luaName, description, sourceId, featureGroup, returnTypes, argDocs);

        return new LuaMethod(
            adapter,
            method,
            luaName,
            sourceId,
            asynchronous,
            method.isAnnotationPresent(MultipleReturn.class),
            callable.validateReturn(),
            bindings,
            returnTypes,
            doc);
    }

    static void putMethod(Map<String, LuaMethod> methods, List<MethodDoc> docs, String name, LuaMethod method,
        String sourceId) {
        LuaMethod previous = methods.put(name, method);
        if (previous != null) {
            throw new AdapterCompositionException(
                "Adapter " + sourceId
                    + " declares method '"
                    + name
                    + "' twice ("
                    + previous.getSourceId()
                    + "); rename one method or use a distinct @ScriptCallable(name = ...)");
        }
        docs.add(method.getDoc());
    }

    private static void validateEnvType(Method method, String name, Class<?> type) {
        if ("computer".equals(name)) {
            if (!dan200.computercraft.api.peripheral.IComputerAccess.class.isAssignableFrom(type)
                && !type.isAssignableFrom(dan200.computercraft.api.peripheral.IComputerAccess.class)) {
                throw new AdapterCompositionException("@Env(\"computer\") must be an IComputerAccess: " + method);
            }
        } else if ("context".equals(name)) {
            if (!dan200.computercraft.api.lua.ILuaContext.class.isAssignableFrom(type)
                && !type.isAssignableFrom(dan200.computercraft.api.lua.ILuaContext.class)) {
                throw new AdapterCompositionException("@Env(\"context\") must be an ILuaContext: " + method);
            }
        } else if ("side".equals(name)) {
            if (type != int.class && type != Integer.class) {
                throw new AdapterCompositionException("@Env(\"side\") must be an int: " + method);
            }
        } else if ("architecture".equals(name)) {
            if (!com.mrfuzzihead.fuzziperipherals.api.architecture.IArchitecture.class.isAssignableFrom(type)
                && !type.isAssignableFrom(com.mrfuzzihead.fuzziperipherals.api.architecture.IArchitecture.class)) {
                throw new AdapterCompositionException("@Env(\"architecture\") must be an IArchitecture: " + method);
            }
        } else if (!"target".equals(name)) {
            throw new AdapterCompositionException(
                "Unknown @Env name '" + name + "'; expected computer, context, target or side");
        }
    }

    private static List<String> returnTypes(ScriptCallable callable, Method method) {
        List<String> result = new ArrayList<>();
        for (ReturnType type : callable.returnTypes()) {
            if (type == ReturnType.VOID) {
                throw new AdapterCompositionException(
                    "Use an empty returnTypes list, not ReturnType.VOID, on " + method);
            }
            result.add(type.getName());
        }
        return result;
    }

    private static boolean classAsynchronous(Class<?> type) {
        Asynchronous asynchronous = type.getAnnotation(Asynchronous.class);
        return asynchronous != null && asynchronous.value();
    }

    private static Set<String> featureGroups(Class<?> type, Method method) {
        Set<String> groups = new LinkedHashSet<>();
        addFeatureGroup(groups, type.getPackage());
        addFeatureGroup(groups, type);
        addFeatureGroup(groups, method);
        return groups;
    }

    private static void addFeatureGroup(Set<String> groups, AnnotatedElement element) {
        if (element == null) {
            return;
        }
        FeatureGroup group = element.getAnnotation(FeatureGroup.class);
        if (group == null) {
            return;
        }
        for (String value : group.value()) {
            if (value != null && !value.trim()
                .isEmpty()) {
                groups.add(value.trim());
            }
        }
    }

    private static String peripheralType(IPeripheralAdapter adapter) {
        PeripheralTypeId onAdapter = adapter.getClass()
            .getAnnotation(PeripheralTypeId.class);
        if (onAdapter != null) {
            return onAdapter.value();
        }
        PeripheralTypeId onTarget = adapter.getTargetClass()
            .getAnnotation(PeripheralTypeId.class);
        if (onTarget != null) {
            return onTarget.value();
        }
        String simple = adapter.getTargetClass()
            .getSimpleName();
        if (simple.startsWith("TileEntity")) {
            simple = simple.substring("TileEntity".length());
        }
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < simple.length(); i++) {
            char c = simple.charAt(i);
            if (Character.isUpperCase(c)) {
                if (result.length() > 0) result.append('_');
                result.append(Character.toLowerCase(c));
            } else {
                result.append(c);
            }
        }
        return result.length() == 0 ? "peripheral"
            : result.toString()
                .toLowerCase(Locale.ENGLISH);
    }

    private static <T extends Annotation> T annotation(Annotation[] annotations, Class<T> type) {
        for (Annotation annotation : annotations) {
            if (type.isInstance(annotation)) {
                return type.cast(annotation);
            }
        }
        return null;
    }
}
