/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.core.runtime;

import java.time.Duration;
import java.util.Optional;

/**
 * Configuration for shutdown behavior.
 *
 * POC Notes: Simplified version of io.quarkus.runtime.shutdown.ShutdownConfig for WildFly.
 * In Quarkus, this configures application shutdown timeouts and delays.
 * For WildFly POC, we provide sensible defaults.
 *
 * @author Flavia Rainone
 */
public class VertxShutdownConfig {

    private final Optional<Duration> timeout;
    private final Duration delay;

    /**
     * Create shutdown config with default values.
     * Default timeout: 10 seconds
     * Default delay: none
     */
    public VertxShutdownConfig() {
        this.timeout = Optional.of(Duration.ofSeconds(10));
        this.delay = Duration.ZERO;
    }

    /**
     * Create shutdown config with specified values.
     *
     * @param timeout the shutdown timeout
     * @param delay the delay before shutdown starts
     */
    public VertxShutdownConfig(Optional<Duration> timeout, Duration delay) {
        this.timeout = timeout;
        this.delay = delay;
    }

    /**
     * Get the shutdown timeout.
     * The amount of time to wait for the application to shutdown.
     *
     * @return the timeout
     */
    public Optional<Duration> timeout() {
        return timeout;
    }

    /**
     * Get the shutdown delay.
     * Delays the shutdown to give time to external systems to detect the shutdown.
     *
     * @return the delay
     */
    public Duration delay() {
        return delay;
    }
}
