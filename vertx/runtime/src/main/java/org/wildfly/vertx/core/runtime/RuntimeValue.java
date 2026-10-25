/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.core.runtime;

/**
 * A holder for a runtime value.
 *
 * POC Notes: Simplified version of io.quarkus.runtime.RuntimeValue for WildFly.
 * In Quarkus, RuntimeValue is used during bytecode recording to wrap values that will be
 * available at runtime. For WildFly, we use a simple wrapper since we don't have bytecode recording.
 *
 * @param <T> the type of the value
 * @author Flavia Rainone
 */
public class RuntimeValue<T> {

    private final T value;

    /**
     * Create a runtime value holder.
     *
     * @param value the value to hold
     */
    public RuntimeValue(T value) {
        this.value = value;
    }

    /**
     * Get the held value.
     *
     * @return the value
     */
    public T getValue() {
        return value;
    }

    /**
     * Create a RuntimeValue from a direct value.
     *
     * @param value the value
     * @param <T> the value type
     * @return the RuntimeValue wrapper
     */
    public static <T> RuntimeValue<T> of(T value) {
        return new RuntimeValue<>(value);
    }
}
