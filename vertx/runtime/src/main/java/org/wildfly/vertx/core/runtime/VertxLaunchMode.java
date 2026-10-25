/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.core.runtime;

/**
 * Launch mode for Vert.x initialization.
 *
 * POC Notes: Simplified version of io.quarkus.runtime.LaunchMode for WildFly.
 * In Quarkus, this enum has DEVELOPMENT, TEST, and NORMAL modes.
 * For WildFly POC, we only need NORMAL (production) mode.
 *
 * @author Flavia Rainone
 */
public enum VertxLaunchMode {
    /**
     * Normal production mode.
     */
    NORMAL,

    /**
     * Development mode (not used in WildFly POC, kept for compatibility).
     */
    DEVELOPMENT;

    /**
     * Check if running in development mode.
     *
     * @return true if development mode
     */
    public boolean isDevMode() {
        return this == DEVELOPMENT;
    }
}
