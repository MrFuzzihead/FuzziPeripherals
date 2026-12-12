package com.mrfuzzihead.fuzziperipherals.api.adapter;

import java.lang.reflect.Field;

/** Callback for an {@link IndexedCallbackProperty} field. */
public interface IIndexedPropertyCallback {

    void setField(Field field, Object index, Object value);

    Object getField(Field field, Object index);
}
