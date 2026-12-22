package com.mrfuzzihead.fuzziperipherals.core.converter;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;

import com.mojang.authlib.GameProfile;
import com.mrfuzzihead.fuzziperipherals.api.helpers.Index;
import com.mrfuzzihead.fuzziperipherals.core.adapter.ScriptObjectWrapper;

import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.lua.LuaException;

/**
 * Bidirectional conversion between Lua values and Java types.
 *
 * <p>
 * The registry is deliberately small: it covers the types the Phase 1 adapters need and defines the extension point
 * for later ItemStack/FluidStack/UUID work. All errors name the Lua argument, because a bare
 * {@code ClassCastException} is not useful from a Lua prompt.
 * </p>
 */
public final class LuaTypeConverter {

    private static final List<ITypeConverter> CONVERTERS = new ArrayList<>();

    static {
        CONVERTERS.add(new IndexConverter());
        CONVERTERS.add(new ScalarConverter());
        CONVERTERS.add(new EnumConverter());
        CONVERTERS.add(new UuidConverter());
        CONVERTERS.add(new ForgeDirectionConverter());
        CONVERTERS.add(new ItemStackConverter());
        CONVERTERS.add(new FluidStackConverter());
        CONVERTERS.add(new GameProfileConverter());
        CONVERTERS.add(new FluidTankInfoConverter());
        CONVERTERS.add(new CollectionConverter());
    }

    private LuaTypeConverter() {}

    /** Register an additional converter ahead of the generic collection conversion. */
    public static synchronized void register(ITypeConverter converter) {
        CONVERTERS.add(converter);
    }

    public static Object fromLua(Object value, Class<?> type, String argument, boolean nullable) throws LuaException {
        if (value == null) {
            if (nullable) {
                return null;
            }
            throw new LuaException("Expected " + typeName(type) + " for argument '" + argument + "', got nil");
        }

        for (ITypeConverter converter : CONVERTERS) {
            if (converter.canConvertFromLua(type)) {
                return converter.fromLua(value, type, argument, nullable);
            }
        }

        if (type.isInstance(value)) {
            return value;
        }
        throw new LuaException(
            "Expected " + typeName(type)
                + " for argument '"
                + argument
                + "', got "
                + value.getClass()
                    .getSimpleName());
    }

    public static Object toLua(Object value) {
        return toLua(value, Collections.newSetFromMap(new IdentityHashMap<>()));
    }

    private static Object toLua(Object value, Set<Object> seen) {
        if (value == null) {
            return null;
        }
        if (ScriptObjectWrapper.isScriptObject(value) && !(value instanceof ILuaObject)) {
            Object wrapped = ScriptObjectWrapper.wrap(value);
            if (wrapped != null) {
                return wrapped;
            }
        }

        for (ITypeConverter converter : CONVERTERS) {
            Object converted = converter.toLua(value);
            if (converted != null) {
                return converted;
            }
        }

        if (value instanceof Map) {
            if (!seen.add(value)) {
                return null;
            }
            try {
                Map<Object, Object> result = new LinkedHashMap<>();
                for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
                    result.put(toLua(entry.getKey(), seen), toLua(entry.getValue(), seen));
                }
                return result;
            } finally {
                seen.remove(value);
            }
        }
        if (value instanceof Iterable) {
            if (!seen.add(value)) {
                return null;
            }
            try {
                Map<Object, Object> result = new LinkedHashMap<>();
                int index = 1;
                for (Object element : (Iterable<?>) value) {
                    result.put(index++, toLua(element, seen));
                }
                return result;
            } finally {
                seen.remove(value);
            }
        }
        if (value.getClass()
            .isArray()) {
            if (!seen.add(value)) {
                return null;
            }
            try {
                Map<Object, Object> result = new LinkedHashMap<>();
                int length = java.lang.reflect.Array.getLength(value);
                for (int i = 0; i < length; i++) {
                    result.put(i + 1, toLua(java.lang.reflect.Array.get(value, i), seen));
                }
                return result;
            } finally {
                seen.remove(value);
            }
        }
        return value;
    }

    public static String typeName(Class<?> type) {
        if (type == String.class) return "string";
        if (type == boolean.class || type == Boolean.class) return "boolean";
        if (type == int.class || type == Integer.class
            || type == long.class
            || type == Long.class
            || type == double.class
            || type == Double.class
            || type == float.class
            || type == Float.class
            || type == short.class
            || type == Short.class
            || type == byte.class
            || type == Byte.class
            || Number.class.isAssignableFrom(type)) return "number";
        if (type.isEnum()) return "string";
        if (type == UUID.class) return "string";
        if (type == ItemStack.class) return "table";
        if (type == FluidStack.class || type == FluidTankInfo.class || type == GameProfile.class) return "table";
        if (Map.class.isAssignableFrom(type) || Collection.class.isAssignableFrom(type) || type.isArray())
            return "table";
        return type.getSimpleName();
    }

    private static final class ScalarConverter implements ITypeConverter {

        @Override
        public boolean canConvertFromLua(Class<?> type) {
            return type.isPrimitive() || type == String.class
                || Number.class.isAssignableFrom(type)
                || type == Boolean.class
                || type == Character.class;
        }

        @Override
        public Object fromLua(Object value, Class<?> type, String argument, boolean nullable) throws LuaException {
            if (type == String.class) {
                if (value instanceof String) {
                    return value;
                }
                throw mismatch("string", value, argument);
            }

            if (type == boolean.class || type == Boolean.class) {
                if (value instanceof Boolean) {
                    return value;
                }
                throw mismatch("boolean", value, argument);
            }

            if (type == char.class || type == Character.class) {
                if (value instanceof String && ((String) value).length() == 1) {
                    return ((String) value).charAt(0);
                }
                throw mismatch("single-character string", value, argument);
            }

            if (!(value instanceof Number)) {
                throw mismatch("number", value, argument);
            }
            Number number = (Number) value;
            if (type == byte.class || type == Byte.class) return (byte) number.intValue();
            if (type == short.class || type == Short.class) return (short) number.intValue();
            if (type == int.class || type == Integer.class) {
                double raw = number.doubleValue();
                int result = number.intValue();
                if (raw != result) throw new LuaException("Expected an integer for argument '" + argument + "'");
                return result;
            }
            if (type == long.class || type == Long.class) {
                double raw = number.doubleValue();
                long result = number.longValue();
                if (raw != result) throw new LuaException("Expected an integer for argument '" + argument + "'");
                return result;
            }
            if (type == float.class || type == Float.class) return number.floatValue();
            if (type == double.class || type == Double.class) return number.doubleValue();
            return number.intValue();
        }

        @Override
        public Object toLua(Object value) {
            if (value instanceof Number || value instanceof String
                || value instanceof Boolean
                || value instanceof Character) {
                return value instanceof Character ? value.toString() : value;
            }
            return null;
        }
    }

    private static final class EnumConverter implements ITypeConverter {

        @Override
        public boolean canConvertFromLua(Class<?> type) {
            return type.isEnum();
        }

        @Override
        public Object fromLua(Object value, Class<?> type, String argument, boolean nullable) throws LuaException {
            if (!(value instanceof String)) {
                throw mismatch("string", value, argument);
            }
            String wanted = ((String) value).trim();
            for (Object constant : type.getEnumConstants()) {
                String name = ((Enum<?>) constant).name();
                if (name.equalsIgnoreCase(wanted)) {
                    return constant;
                }
            }
            throw new LuaException(
                "Unknown value '" + wanted + "' for argument '" + argument + "'; expected one of " + enumNames(type));
        }

        @Override
        public Object toLua(Object value) {
            return value instanceof Enum ? ((Enum<?>) value).name()
                .toLowerCase(Locale.ENGLISH) : null;
        }

        private static String enumNames(Class<?> type) {
            StringBuilder result = new StringBuilder();
            for (Object constant : type.getEnumConstants()) {
                if (result.length() > 0) result.append(", ");
                result.append(
                    ((Enum<?>) constant).name()
                        .toLowerCase(Locale.ENGLISH));
            }
            return result.toString();
        }
    }

    private static final class UuidConverter implements ITypeConverter {

        @Override
        public boolean canConvertFromLua(Class<?> type) {
            return type == UUID.class;
        }

        @Override
        public Object fromLua(Object value, Class<?> type, String argument, boolean nullable) throws LuaException {
            if (!(value instanceof String)) {
                throw mismatch("string", value, argument);
            }
            try {
                return UUID.fromString((String) value);
            } catch (IllegalArgumentException e) {
                throw new LuaException("Invalid UUID for argument '" + argument + "': " + value);
            }
        }

        @Override
        public Object toLua(Object value) {
            return value instanceof UUID ? value.toString() : null;
        }
    }

    private static final class ForgeDirectionConverter implements ITypeConverter {

        @Override
        public boolean canConvertFromLua(Class<?> type) {
            return type == ForgeDirection.class;
        }

        @Override
        public Object fromLua(Object value, Class<?> type, String argument, boolean nullable) throws LuaException {
            if (value instanceof Number) {
                int side = ((Number) value).intValue();
                if (side >= 0 && side < ForgeDirection.values().length) {
                    return ForgeDirection.getOrientation(side);
                }
            } else if (value instanceof String) {
                String wanted = ((String) value).trim();
                for (ForgeDirection direction : ForgeDirection.values()) {
                    if (direction.name()
                        .equalsIgnoreCase(wanted)) {
                        return direction;
                    }
                }
            }
            throw new LuaException(
                "Expected a side name or 0-5 for argument '" + argument + "', got " + String.valueOf(value));
        }

        @Override
        public Object toLua(Object value) {
            return value instanceof ForgeDirection ? ((ForgeDirection) value).name()
                .toLowerCase(Locale.ENGLISH) : null;
        }
    }

    private static final class ItemStackConverter implements ITypeConverter {

        @Override
        public boolean canConvertFromLua(Class<?> type) {
            return type == ItemStack.class;
        }

        @Override
        public Object fromLua(Object value, Class<?> type, String argument, boolean nullable) throws LuaException {
            if (value instanceof ItemStack) {
                return value;
            }
            if (!(value instanceof Map)) {
                throw mismatch("table", value, argument);
            }
            Map<?, ?> table = (Map<?, ?>) value;
            Object name = table.containsKey("id") ? table.get("id") : table.get("name");
            if (!(name instanceof String)) {
                throw new LuaException("Argument '" + argument + "' needs a string 'name' field");
            }
            Item item = (Item) Item.itemRegistry.getObject((String) name);
            if (item == null && !((String) name).contains(":")) {
                item = (Item) Item.itemRegistry.getObject("minecraft:" + name);
            }
            if (item == null) {
                throw new LuaException("Unknown item '" + name + "' for argument '" + argument + "'");
            }
            Object countValue = table.containsKey("count") ? table.get("count") : table.get("qty");
            Object damageValue = table.containsKey("damage") ? table.get("damage") : table.get("dmg");
            int count = number(countValue, 1);
            int damage = number(damageValue, 0);
            return new ItemStack(item, count, damage);
        }

        @Override
        public Object toLua(Object value) {
            if (!(value instanceof ItemStack)) {
                return null;
            }
            ItemStack stack = (ItemStack) value;
            Map<Object, Object> result = new LinkedHashMap<>();
            result.put("name", Item.itemRegistry.getNameForObject(stack.getItem()));
            result.put("count", stack.stackSize);
            result.put("damage", stack.getItemDamage());
            result.put("maxStackSize", stack.getMaxStackSize());
            result.put("displayName", stack.getDisplayName());
            return result;
        }

        private static int number(Object value, int fallback) {
            return value instanceof Number ? ((Number) value).intValue() : fallback;
        }
    }

    private static final class FluidStackConverter implements ITypeConverter {

        @Override
        public boolean canConvertFromLua(Class<?> type) {
            return type == FluidStack.class;
        }

        @Override
        public Object fromLua(Object value, Class<?> type, String argument, boolean nullable) throws LuaException {
            if (value instanceof FluidStack) {
                return value;
            }
            if (!(value instanceof Map)) {
                throw mismatch("table", value, argument);
            }
            Map<?, ?> table = (Map<?, ?>) value;
            Object name = table.containsKey("name") ? table.get("name") : table.get("fluid");
            if (!(name instanceof String)) {
                throw new LuaException("Argument '" + argument + "' needs a string 'name' field");
            }
            net.minecraftforge.fluids.Fluid fluid = FluidRegistry.getFluid((String) name);
            if (fluid == null) {
                throw new LuaException("Unknown fluid '" + name + "' for argument '" + argument + "'");
            }
            int amount = table.get("amount") instanceof Number ? ((Number) table.get("amount")).intValue() : 1000;
            return new FluidStack(fluid, amount);
        }

        @Override
        public Object toLua(Object value) {
            if (!(value instanceof FluidStack)) {
                return null;
            }
            FluidStack stack = (FluidStack) value;
            Map<Object, Object> result = new LinkedHashMap<>();
            result.put("name", FluidRegistry.getFluidName(stack));
            result.put("amount", stack.amount);
            return result;
        }
    }

    private static final class GameProfileConverter implements ITypeConverter {

        @Override
        public boolean canConvertFromLua(Class<?> type) {
            return type == GameProfile.class;
        }

        @Override
        public Object fromLua(Object value, Class<?> type, String argument, boolean nullable) throws LuaException {
            throw mismatch("table", value, argument);
        }

        @Override
        public Object toLua(Object value) {
            if (!(value instanceof GameProfile)) {
                return null;
            }
            GameProfile profile = (GameProfile) value;
            Map<Object, Object> result = new LinkedHashMap<>();
            result.put(
                "id",
                profile.getId() == null ? ""
                    : profile.getId()
                        .toString());
            result.put("name", profile.getName() == null ? "" : profile.getName());
            return result;
        }
    }

    private static final class FluidTankInfoConverter implements ITypeConverter {

        @Override
        public boolean canConvertFromLua(Class<?> type) {
            return type == FluidTankInfo.class;
        }

        @Override
        public Object fromLua(Object value, Class<?> type, String argument, boolean nullable) throws LuaException {
            throw mismatch("table", value, argument);
        }

        @Override
        public Object toLua(Object value) {
            if (!(value instanceof FluidTankInfo)) {
                return null;
            }
            FluidTankInfo tank = (FluidTankInfo) value;
            Map<Object, Object> result = new LinkedHashMap<>();
            result.put("fluid", toLua(tank.fluid));
            result.put("capacity", tank.capacity);
            return result;
        }
    }

    private static final class CollectionConverter implements ITypeConverter {

        @Override
        public boolean canConvertFromLua(Class<?> type) {
            return Collection.class.isAssignableFrom(type) || Map.class.isAssignableFrom(type) || type.isArray();
        }

        @Override
        public Object fromLua(Object value, Class<?> type, String argument, boolean nullable) throws LuaException {
            if (Map.class.isAssignableFrom(type)) {
                if (!(value instanceof Map)) {
                    throw mismatch("table", value, argument);
                }
                return new LinkedHashMap<>((Map<?, ?>) value);
            }

            List<Object> values = new ArrayList<>();
            if (value instanceof Map) {
                Map<?, ?> table = (Map<?, ?>) value;
                for (Map.Entry<?, ?> entry : table.entrySet()) {
                    if (!(entry.getKey() instanceof Number)) {
                        throw new LuaException("Argument '" + argument + "' must be a sequence");
                    }
                    values.add(entry.getValue());
                }
            } else if (value instanceof Collection) {
                values.addAll((Collection<?>) value);
            } else if (value.getClass()
                .isArray()) {
                    int length = java.lang.reflect.Array.getLength(value);
                    for (int i = 0; i < length; i++) {
                        values.add(java.lang.reflect.Array.get(value, i));
                    }
                } else {
                    throw mismatch("table", value, argument);
                }

            if (Set.class.isAssignableFrom(type)) {
                return new java.util.LinkedHashSet<>(values);
            }
            if (type.isArray()) {
                Object array = java.lang.reflect.Array.newInstance(type.getComponentType(), values.size());
                for (int i = 0; i < values.size(); i++) {
                    java.lang.reflect.Array.set(array, i, values.get(i));
                }
                return array;
            }
            return values;
        }

        @Override
        public Object toLua(Object value) {
            return null;
        }
    }

    private static LuaException mismatch(String expected, Object value, String argument) {
        return new LuaException(
            "Expected " + expected
                + " for argument '"
                + argument
                + "', got "
                + value.getClass()
                    .getSimpleName());
    }

    private static final class IndexConverter implements ITypeConverter {

        @Override
        public boolean canConvertFromLua(Class<?> type) {
            return type == Index.class;
        }

        @Override
        public Object fromLua(Object value, Class<?> type, String argument, boolean nullable) throws LuaException {
            if (!(value instanceof Number)) {
                throw new LuaException("Expected an integer for argument '" + argument + "'");
            }
            Number number = (Number) value;
            int index = number.intValue();
            if (number.doubleValue() != index) {
                throw new LuaException("Expected an integer for argument '" + argument + "'");
            }
            return Index.toJava(index, 1);
        }

        @Override
        public Object toLua(Object value) {
            return value instanceof Index ? ((Index) value).intValue() : null;
        }
    }
}
