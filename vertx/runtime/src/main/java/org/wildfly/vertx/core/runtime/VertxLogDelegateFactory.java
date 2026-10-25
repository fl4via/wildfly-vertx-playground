/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.core.runtime;

import io.vertx.core.spi.logging.LogDelegate;
import io.vertx.core.spi.logging.LogDelegateFactory;

/**
 * Factory for creating Vert.x log delegates that bridge to JBoss LogManager.
 * This integrates Vert.x logging with the WildFly logging subsystem.
 *
 * POC Notes: Copied from io.quarkus.vertx.core.runtime.VertxLogDelegateFactory with no changes.
 * Used by VertxCoreRecorder to configure VertX logging for HTTP server.
 *
 * @author Flavia Rainone
 */
public class VertxLogDelegateFactory implements LogDelegateFactory {
    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public LogDelegate createDelegate(String name) {
        return new VertxLogDelegate(name);
    }
}
