package com.mrfuzzihead.fuzziperipherals.api.adapter;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a method as synchronous or asynchronous.
 *
 * <p>
 * A synchronous method is called on the computer thread and must not touch the world. An asynchronous method may
 * wait for an event or a main-thread task; the adapter engine returns the resulting {@code MethodResult} to the Lua
 * bridge. The annotation may also be placed on an adapter class, where it applies to every callable method that does
 * not declare its own value.
 * </p>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ ElementType.METHOD, ElementType.TYPE })
public @interface Asynchronous {

    boolean value() default true;
}
