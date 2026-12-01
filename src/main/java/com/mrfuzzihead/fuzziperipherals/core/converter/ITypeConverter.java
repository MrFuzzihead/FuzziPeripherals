package com.mrfuzzihead.fuzziperipherals.core.converter;

import dan200.computercraft.api.lua.LuaException;

/**
 * Converts one class of value between Lua and Java. Converters are tried in registration order.
 */
public interface ITypeConverter {

    /**
     * @param type the Java parameter type
     * @return true when this converter can produce that type
     */
    boolean canConvertFromLua(Class<?> type);

    /**
     * @param value    the Lua-side value, already unwrapped from Cobalt
     * @param type     the Java parameter type
     * @param argument the argument name, used in error messages
     * @param nullable whether a nil value is allowed
     * @return the Java value
     * @throws LuaException when the value cannot be converted
     */
    Object fromLua(Object value, Class<?> type, String argument, boolean nullable) throws LuaException;

    /**
     * Convert a Java value into something ComputerCraft's Lua bridge understands. Returning {@code null} means
     * "not handled"; the registry then applies its generic table conversion.
     */
    Object toLua(Object value);
}
