package com.mrfuzzihead.fuzziperipherals.api.property;

import java.lang.reflect.Field;

/** Receives notifications for single field properties. */
public interface ISinglePropertyListener {

    void onPropertySet(Field field, Object value);

    void onPropertyGet(Field field);
}
