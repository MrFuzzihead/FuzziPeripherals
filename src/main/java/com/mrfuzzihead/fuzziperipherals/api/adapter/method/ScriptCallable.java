package com.mrfuzzihead.fuzziperipherals.api.adapter.method;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Supplies the Lua-visible name of a callable method.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface ScriptCallable {

    /** Sentinel used by OpenPeripheral for "use the Java method name". */
    String USE_METHOD_NAME = "[none set]";

    /** Lua-visible name; defaults to the Java method name. */
    String name() default USE_METHOD_NAME;

    /** Human-readable description, used by {@code getAdvancedMethodsData()} and {@code /fuzzip/docs}. */
    String description() default "";

    /** Types returned, in order. An empty array means the method returns nothing. */
    ReturnType[] returnTypes() default {};

    /** Whether the engine should validate the returned values against {@link #returnTypes()}. */
    boolean validateReturn() default true;

    /**
     * Whether the method may suspend. When true, the adapter engine runs the body through
     * {@code ILuaContext#executeMainThreadTask} and returns the resulting {@code MethodResult}.
     */
    boolean asynchronous() default false;
}
