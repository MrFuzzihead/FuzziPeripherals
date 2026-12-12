package com.mrfuzzihead.fuzziperipherals.api.property;

import java.lang.reflect.Field;

/** Receives notifications for indexed field properties. */
public interface IIndexedPropertyListener {

    void onPropertySet(Field field, Object key, Object value);

    void onPropertyGet(Field field, Object key);
}
