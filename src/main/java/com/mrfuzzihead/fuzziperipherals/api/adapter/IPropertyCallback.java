package com.mrfuzzihead.fuzziperipherals.api.adapter;

import java.lang.reflect.Field;

/** Callback for a {@link CallbackProperty} field. */
public interface IPropertyCallback {

    void setField(Field field, Object value);

    Object getField(Field field);
}
