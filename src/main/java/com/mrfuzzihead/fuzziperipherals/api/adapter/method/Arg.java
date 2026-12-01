package com.mrfuzzihead.fuzziperipherals.api.adapter.method;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Metadata for a Lua-visible argument. The annotation does not affect Java-side validation; it feeds docs and
 * argument coercion.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.PARAMETER)
public @interface Arg {

    /** Argument name shown in documentation. */
    String name();

    /** Short description shown in documentation. */
    String description() default "";

    /** Documentation hint; {@link ArgType#AUTO} infers it from the Java parameter type. */
    ArgType type() default ArgType.AUTO;

    /** Whether the Lua caller may pass {@code nil}. The Java type must not be primitive when true. */
    boolean isNullable() default false;
}
