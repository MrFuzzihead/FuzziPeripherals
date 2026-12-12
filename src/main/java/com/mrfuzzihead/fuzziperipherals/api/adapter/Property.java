package com.mrfuzzihead.fuzziperipherals.api.adapter;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ArgType;

/** Exposes a target field as Lua getX/setX accessors. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Property {

    ArgType type() default ArgType.AUTO;

    String name() default "";

    String getterDesc() default "";

    String setterDesc() default "";

    boolean readOnly() default false;

    boolean nullable() default false;
}
