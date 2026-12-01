package com.mrfuzzihead.fuzziperipherals.api.peripheral;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declares the peripheral type an adapter exposes. The adapter wins over the target class's annotation and over
 * the default snake_case class name.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface PeripheralTypeId {

    String value();
}
