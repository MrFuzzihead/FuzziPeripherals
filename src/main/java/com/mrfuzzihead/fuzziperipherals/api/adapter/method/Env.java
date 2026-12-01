package com.mrfuzzihead.fuzziperipherals.api.adapter.method;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Injects a value the adapter engine owns instead of taking it from the Lua call.
 *
 * <p>
 * Supported names: {@code computer} ({@code IComputerAccess}), {@code context} ({@code ILuaContext}),
 * {@code target} (the adapted object) and {@code side} ({@code int}, the side the peripheral was resolved from).
 * </p>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.PARAMETER)
public @interface Env {

    String value();
}
