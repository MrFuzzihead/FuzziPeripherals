package com.mrfuzzihead.fuzziperipherals.core.adapter;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.mrfuzzihead.fuzziperipherals.api.adapter.CallbackProperty;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IIndexedPropertyCallback;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPeripheralAdapter;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IPropertyCallback;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IndexedCallbackProperty;
import com.mrfuzzihead.fuzziperipherals.api.adapter.IndexedProperty;
import com.mrfuzzihead.fuzziperipherals.api.adapter.Property;
import com.mrfuzzihead.fuzziperipherals.api.property.IIndexedPropertyListener;
import com.mrfuzzihead.fuzziperipherals.api.property.ISinglePropertyListener;
import com.mrfuzzihead.fuzziperipherals.core.converter.LuaTypeConverter;
import com.mrfuzzihead.fuzziperipherals.core.doc.ArgDoc;
import com.mrfuzzihead.fuzziperipherals.core.doc.MethodDoc;

import dan200.computercraft.api.lua.LuaException;

/** Adds OpenPeripheral-style field-backed properties to a composed adapter. */
final class PropertyComposer {

    private PropertyComposer() {}

    static void compose(IPeripheralAdapter adapter, Map<String, LuaMethod> methods, List<MethodDoc> docs,
        String sourceId, String featureGroup) {
        Class<?> current = adapter.getTargetClass();
        while (current != null && current != Object.class) {
            for (Field field : current.getDeclaredFields()) {
                Property property = field.getAnnotation(Property.class);
                IndexedProperty indexed = field.getAnnotation(IndexedProperty.class);
                CallbackProperty callback = field.getAnnotation(CallbackProperty.class);
                IndexedCallbackProperty indexedCallback = field.getAnnotation(IndexedCallbackProperty.class);
                if (property == null && indexed == null && callback == null && indexedCallback == null) {
                    continue;
                }
                addField(
                    adapter,
                    field,
                    property,
                    indexed,
                    callback,
                    indexedCallback,
                    methods,
                    docs,
                    sourceId,
                    featureGroup);
            }
            current = current.getSuperclass();
        }
    }

    private static void addField(IPeripheralAdapter adapter, Field field, Property property, IndexedProperty indexed,
        CallbackProperty callback, IndexedCallbackProperty indexedCallback, Map<String, LuaMethod> methods,
        List<MethodDoc> docs, String sourceId, String featureGroup) {
        if (Modifier.isStatic(field.getModifiers())) {
            throw new AdapterCompositionException("@Property field must not be static: " + field);
        }
        if (callback != null && !IPropertyCallback.class.isAssignableFrom(adapter.getTargetClass())) {
            throw new AdapterCompositionException("Callback property requires IPropertyCallback: " + field);
        }
        if (indexedCallback != null && !IIndexedPropertyCallback.class.isAssignableFrom(adapter.getTargetClass())) {
            throw new AdapterCompositionException(
                "Indexed callback property requires IIndexedPropertyCallback: " + field);
        }
        if (property != null && property.readOnly()
            && Modifier.isFinal(field.getModifiers()) == false
            && indexed != null
            && indexed.readOnly() == false
            && indexed.expandable()) {
            throw new AdapterCompositionException("Read-only property cannot be expandable: " + field);
        }
        if (property != null && property.nullable()
            && field.getType()
                .isPrimitive()) {
            throw new AdapterCompositionException("Primitive property cannot be nullable: " + field);
        }
        field.setAccessible(true);
        String base = name(property, indexed, callback, indexedCallback, field);
        String capitalized = Character.toUpperCase(base.charAt(0)) + base.substring(1);
        PropertyAccess access = new PropertyAccess(field, property, indexed, callback, indexedCallback);

        String getterName = "get" + capitalized;
        List<String> getterReturns = new ArrayList<>();
        getterReturns.add(LuaTypeConverter.typeName(field.getType()));
        List<ArgDoc> getterArgs = new ArrayList<>();
        boolean hasSingle = property != null || callback != null;
        boolean hasIndexed = indexed != null || indexedCallback != null;
        if (hasIndexed) {
            getterArgs.add(indexArg(field, hasSingle));
        }
        String getterDescription = property != null ? property.getterDesc()
            : callback != null ? callback.getterDesc()
                : indexed != null ? indexed.getterDesc() : indexedCallback.getterDesc();
        MethodDoc getterDoc = new MethodDoc(
            getterName,
            getterDescription,
            sourceId,
            featureGroup,
            getterReturns,
            getterArgs);
        LuaMethod getter = new LuaMethod(
            getterName,
            sourceId,
            (context, args) -> access.get(context.getTarget(), args),
            getterArgs,
            getterReturns,
            getterDoc);
        MethodComposer.putMethod(methods, docs, getterName, getter, sourceId);

        boolean readOnly = (property != null && property.readOnly()) || (indexed != null && indexed.readOnly())
            || (callback != null && callback.readOnly())
            || (indexedCallback != null && indexedCallback.readOnly());
        if (readOnly) {
            return;
        }
        String setterName = "set" + capitalized;
        List<ArgDoc> setterArgs = new ArrayList<>();
        if (hasIndexed) {
            setterArgs.add(indexArg(field, hasSingle));
            setterArgs.add(valueArg(field, false));
        } else {
            setterArgs.add(
                valueArg(
                    field,
                    (property != null && property.nullable()) || (callback != null && callback.nullable())));
        }
        List<String> setterReturns = new ArrayList<>();
        String setterDescription = property != null ? property.setterDesc()
            : callback != null ? callback.setterDesc()
                : indexed != null ? indexed.setterDesc() : indexedCallback.setterDesc();
        MethodDoc setterDoc = new MethodDoc(
            setterName,
            setterDescription,
            sourceId,
            featureGroup,
            setterReturns,
            setterArgs);
        LuaMethod setter = new LuaMethod(
            setterName,
            sourceId,
            (context, args) -> access.set(context.getTarget(), args),
            setterArgs,
            setterReturns,
            setterDoc);
        MethodComposer.putMethod(methods, docs, setterName, setter, sourceId);
    }

    private static String name(Property property, IndexedProperty indexed, CallbackProperty callback,
        IndexedCallbackProperty indexedCallback, Field field) {
        String name = property != null ? property.name()
            : callback != null ? callback.name()
                : indexed != null ? indexed.name() : indexedCallback == null ? "" : indexedCallback.name();
        return name == null || name.trim()
            .isEmpty() ? field.getName() : name;
    }

    private static ArgDoc indexArg(Field field, boolean optional) {
        return new ArgDoc("index", "number", optional, "1-based index or map key");
    }

    private static ArgDoc valueArg(Field field, boolean optional) {
        return new ArgDoc("value", LuaTypeConverter.typeName(valueType(field)), optional, "Property value");
    }

    private static final class PropertyAccess {

        private final Field field;
        private final Property property;
        private final IndexedProperty indexed;
        private final CallbackProperty callback;
        private final IndexedCallbackProperty indexedCallback;

        private PropertyAccess(Field field, Property property, IndexedProperty indexed, CallbackProperty callback,
            IndexedCallbackProperty indexedCallback) {
            this.field = field;
            this.property = property;
            this.indexed = indexed;
            this.callback = callback;
            this.indexedCallback = indexedCallback;
        }

        Object[] get(Object target, Object[] args) throws LuaException {
            try {
                if (args.length == 0) {
                    if (property == null && callback == null) {
                        throw new LuaException("Index required for " + field.getName());
                    }
                    if (target instanceof ISinglePropertyListener) {
                        ((ISinglePropertyListener) target).onPropertyGet(field);
                    }
                    Object value = callback != null ? ((IPropertyCallback) target).getField(field) : field.get(target);
                    return new Object[] { LuaTypeConverter.toLua(value) };
                }
                if (indexed == null && indexedCallback == null) {
                    throw new LuaException(field.getName() + " is not an indexed property");
                }
                if (args.length != 1) {
                    throw new LuaException(field.getName() + " expects zero or one index");
                }
                Object key = convertKey(target, args[0]);
                Object value = indexedCallback != null ? ((IIndexedPropertyCallback) target).getField(field, key)
                    : getIndexed(target, args[0]);
                if (target instanceof IIndexedPropertyListener) {
                    ((IIndexedPropertyListener) target).onPropertyGet(field, key);
                }
                return new Object[] { LuaTypeConverter.toLua(value) };
            } catch (IllegalAccessException e) {
                throw new LuaException("Cannot read property " + field.getName());
            }
        }

        Object[] set(Object target, Object[] args) throws LuaException {
            try {
                if ((property != null || callback != null) && args.length == 1) {
                    Object value = LuaTypeConverter.fromLua(args[0], field.getType(), "value", nullable());
                    if (callback != null) {
                        ((IPropertyCallback) target).setField(field, value);
                    } else {
                        field.set(target, value);
                    }
                    if (target instanceof ISinglePropertyListener) {
                        ((ISinglePropertyListener) target).onPropertySet(field, value);
                    }
                    return new Object[0];
                }
                if ((indexed == null && indexedCallback == null) || args.length != 2) {
                    throw new LuaException("Expected an index and value for " + field.getName());
                }
                Object key = convertKey(target, args[0]);
                Object value = LuaTypeConverter.fromLua(args[1], valueType(field), "value", nullable());
                if (indexedCallback != null) {
                    ((IIndexedPropertyCallback) target).setField(field, key, value);
                } else {
                    setIndexed(target, key, value);
                }
                if (target instanceof IIndexedPropertyListener) {
                    ((IIndexedPropertyListener) target).onPropertySet(field, key, value);
                }
                return new Object[0];
            } catch (IllegalAccessException e) {
                throw new LuaException("Cannot write property " + field.getName());
            }
        }

        private boolean nullable() {
            return property != null && property.nullable() || indexed != null && indexed.nullable()
                || callback != null && callback.nullable()
                || indexedCallback != null && indexedCallback.nullable();
        }

        private Object convertKey(Object target, Object rawIndex) throws LuaException, IllegalAccessException {
            Object value = field.get(target);
            if (value instanceof Map) {
                return LuaTypeConverter.fromLua(rawIndex, keyType(field), "index", false);
            }
            return rawIndex;
        }

        @SuppressWarnings("unchecked")
        private void setIndexed(Object target, Object rawIndex, Object rawValue)
            throws LuaException, IllegalAccessException {
            Object value = field.get(target);
            if (value == null) {
                throw new LuaException("Property " + field.getName() + " is null");
            }
            Class<?> valueClass = valueType(field);
            if (value instanceof Map) {
                Object key = LuaTypeConverter.fromLua(rawIndex, keyType(field), "index", false);
                Map<Object, Object> map = (Map<Object, Object>) value;
                if (!map.containsKey(key) && (indexed == null || !indexed.expandable())) {
                    throw new LuaException("No such key " + rawIndex);
                }
                map.put(key, LuaTypeConverter.fromLua(rawValue, valueClass, "value", nullable()));
                return;
            }
            int index = index(rawIndex);
            if (value instanceof List) {
                List<Object> list = (List<Object>) value;
                if (index < 0 || index >= list.size()) {
                    if (index == list.size() && indexed != null && indexed.expandable()) {
                        list.add(LuaTypeConverter.fromLua(rawValue, valueClass, "value", nullable()));
                        return;
                    }
                    throw new LuaException("Index out of range: " + rawIndex);
                }
                list.set(index, LuaTypeConverter.fromLua(rawValue, valueClass, "value", nullable()));
                return;
            }
            if (value.getClass()
                .isArray()) {
                if (index < 0 || index >= Array.getLength(value)) {
                    throw new LuaException("Index out of range: " + rawIndex);
                }
                Array.set(value, index, LuaTypeConverter.fromLua(rawValue, valueClass, "value", nullable()));
                return;
            }
            throw new LuaException("Property is not indexed: " + field.getName());
        }

        private Object getIndexed(Object target, Object rawIndex) throws LuaException, IllegalAccessException {
            Object value = field.get(target);
            if (value == null) {
                throw new LuaException("Property " + field.getName() + " is null");
            }
            if (value instanceof Map) {
                Object key = LuaTypeConverter.fromLua(rawIndex, keyType(field), "index", false);
                return ((Map<?, ?>) value).get(key);
            }
            int index = index(rawIndex);
            if (value instanceof List) {
                List<?> list = (List<?>) value;
                if (index < 0 || index >= list.size()) {
                    throw new LuaException("Index out of range: " + rawIndex);
                }
                return list.get(index);
            }
            if (value.getClass()
                .isArray()) {
                if (index < 0 || index >= Array.getLength(value)) {
                    throw new LuaException("Index out of range: " + rawIndex);
                }
                return Array.get(value, index);
            }
            throw new LuaException("Property is not indexed: " + field.getName());
        }

        private static int index(Object raw) throws LuaException {
            if (!(raw instanceof Number)) {
                throw new LuaException("Expected a number index");
            }
            Number number = (Number) raw;
            int index = number.intValue() - 1;
            if (number.doubleValue() != number.intValue() || index < 0) {
                throw new LuaException("Index must be a positive integer");
            }
            return index;
        }
    }

    private static Class<?> valueType(Field field) {
        Type type = field.getGenericType();
        if (type instanceof ParameterizedType) {
            Type[] args = ((ParameterizedType) type).getActualTypeArguments();
            if (Map.class.isAssignableFrom(field.getType()) && args.length == 2) {
                return raw(args[1]);
            }
            if (List.class.isAssignableFrom(field.getType()) && args.length == 1) {
                return raw(args[0]);
            }
        }
        if (field.getType()
            .isArray()) {
            return field.getType()
                .getComponentType();
        }
        return Object.class;
    }

    private static Class<?> keyType(Field field) {
        Type type = field.getGenericType();
        if (type instanceof ParameterizedType && Map.class.isAssignableFrom(field.getType())) {
            Type[] args = ((ParameterizedType) type).getActualTypeArguments();
            if (args.length == 2) {
                return raw(args[0]);
            }
        }
        return String.class;
    }

    private static Class<?> raw(Type type) {
        if (type instanceof Class<?>) {
            return (Class<?>) type;
        }
        if (type instanceof ParameterizedType) {
            return raw(((ParameterizedType) type).getRawType());
        }
        return Object.class;
    }
}
