/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.core.runtime;

import java.time.Duration;
import java.util.OptionalInt;

/**
 * Thread pool configuration for Vert.x.
 *
 * POC Notes: Simplified version of io.quarkus.runtime.ThreadPoolConfig for WildFly.
 * In Quarkus, this is a SmallRye Config interface with @ConfigMapping annotations.
 * For WildFly POC, we use a simple POJO with sensible defaults.
 *
 * @author Flavia Rainone
 */
public class VertxThreadPoolConfig {

    private final int coreThreads;
    private final boolean prefill;
    private final OptionalInt maxThreads;
    private final OptionalInt queueSize;
    private final float growthResistance;
    private final Duration shutdownTimeout;
    private final Duration shutdownInterrupt;
    private final Duration shutdownCheckInterval;

    /**
     * Create thread pool config with default values.
     */
    public VertxThreadPoolConfig() {
        this.coreThreads = 1;
        this.prefill = true;
        this.maxThreads = OptionalInt.empty(); // Will be auto-sized
        this.queueSize = OptionalInt.empty(); // Unbounded
        this.growthResistance = 0.0f;
        this.shutdownTimeout = Duration.ofMinutes(1);
        this.shutdownInterrupt = Duration.ofMinutes(10);
        this.shutdownCheckInterval = Duration.ofSeconds(5);
    }

    /**
     * Create thread pool config with specified values.
     */
    public VertxThreadPoolConfig(int coreThreads, boolean prefill, OptionalInt maxThreads,
                                  OptionalInt queueSize, float growthResistance,
                                  Duration shutdownTimeout, Duration shutdownInterrupt,
                                  Duration shutdownCheckInterval) {
        this.coreThreads = coreThreads;
        this.prefill = prefill;
        this.maxThreads = maxThreads;
        this.queueSize = queueSize;
        this.growthResistance = growthResistance;
        this.shutdownTimeout = shutdownTimeout;
        this.shutdownInterrupt = shutdownInterrupt;
        this.shutdownCheckInterval = shutdownCheckInterval;
    }

    public int coreThreads() {
        return coreThreads;
    }

    public boolean prefill() {
        return prefill;
    }

    public OptionalInt maxThreads() {
        return maxThreads;
    }

    public OptionalInt queueSize() {
        return queueSize;
    }

    public float growthResistance() {
        return growthResistance;
    }

    public Duration shutdownTimeout() {
        return shutdownTimeout;
    }

    public Duration shutdownInterrupt() {
        return shutdownInterrupt;
    }

    public Duration shutdownCheckInterval() {
        return shutdownCheckInterval;
    }
}
