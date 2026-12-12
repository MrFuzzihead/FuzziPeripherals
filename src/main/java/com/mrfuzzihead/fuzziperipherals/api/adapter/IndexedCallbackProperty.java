package com.mrfuzzihead.fuzziperipherals.api.adapter;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import com.mrfuzzihead.fuzziperipherals.api.adapter.method.ArgType;

/** Indexed property whose reads/writes are delegated to {@link IIndexedPropertyCallback}. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface IndexedCallbackProperty {

    String name() default "";

    String getterDesc() default "";

    String setterDesc() default "";

    boolean readOnly() default false;

    boolean nullable() default false;

    boolean expandable() default true;

    ArgType keyDocType() default ArgType.AUTO;

    ArgType valueDocType() default ArgType.AUTO;
}
