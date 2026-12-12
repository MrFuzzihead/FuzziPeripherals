package com.mrfuzzihead.fuzziperipherals.api.adapter;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ArgType;

/** Property whose reads/writes are delegated to {@link IPropertyCallback}. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface CallbackProperty {

    ArgType type() default ArgType.AUTO;

    String name() default "";

    String getterDesc() default "";

    String setterDesc() default "";

    boolean readOnly() default false;

    boolean nullable() default false;
}
