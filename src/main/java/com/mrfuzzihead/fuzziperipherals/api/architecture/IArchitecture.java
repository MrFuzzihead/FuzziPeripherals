package com.mrfuzzihead.fuzziperipherals.api.architecture;

import com.mrfuzzihead.fuzziperipherals.api.helpers.Index;

/** Architecture-independent access passed through {@code @Env("architecture")}. */
public interface IArchitecture {

    String architecture();

    Object wrapObject(Object target);

    Index createIndex(int value);

    Object getConverter();
}
