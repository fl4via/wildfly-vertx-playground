/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.core.runtime;

import java.time.Duration;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Runtime configuration for Vert.x instance creation.
 *
 * POC Notes: Simplified version of io.quarkus.vertx.core.runtime.config.VertxConfiguration for WildFly.
 * In Quarkus, this is a SmallRye Config interface with @ConfigMapping and @ConfigRoot annotations.
 * For WildFly POC, we use a simple POJO with the properties actually used by VertxCoreRecorder.
 *
 * This is separate from org.wildfly.extension.vertx.VertxConfiguration which holds subsystem config.
 * This runtime config includes all the properties needed for VertxOptions configuration.
 *
 * @author Flavia Rainone
 */
public class VertxRuntimeConfiguration {

    private final boolean caching;
    private final Optional<String> cacheDirectory;
    private final boolean classpathResolving;
    private final OptionalInt eventLoopsPoolSize;
    private final Duration maxEventLoopExecuteTime;
    private final Duration warningExceptionTime;
    private final Duration maxWorkerExecuteTime;
    private final int internalBlockingPoolSize;
    private final OptionalInt queueSize;
    private final float growthResistance;
    private final Duration blockedThreadCheckInterval;
    private final boolean useAsyncDNS;

    /**
     * Create configuration with default values.
     */
    public VertxRuntimeConfiguration() {
        this.caching = true;
        this.cacheDirectory = Optional.empty();
        this.classpathResolving = true;
        this.eventLoopsPoolSize = OptionalInt.empty(); // Auto-detect
        this.maxEventLoopExecuteTime = Duration.ofSeconds(2);
        this.warningExceptionTime = Duration.ofSeconds(2);
        this.maxWorkerExecuteTime = Duration.ofSeconds(60);
        this.internalBlockingPoolSize = 20;
        this.queueSize = OptionalInt.empty(); // Unbounded
        this.growthResistance = 0.0f;
        this.blockedThreadCheckInterval = Duration.ofSeconds(1);
        this.useAsyncDNS = true;
    }

    /**
     * Create configuration from WildFly subsystem configuration.
     */
    public VertxRuntimeConfiguration(int eventLoopsPoolSize, int internalBlockingPoolSize) {
        this.caching = true;
        this.cacheDirectory = Optional.empty();
        this.classpathResolving = true;
        this.eventLoopsPoolSize = eventLoopsPoolSize > 0 ? OptionalInt.of(eventLoopsPoolSize) : OptionalInt.empty();
        this.maxEventLoopExecuteTime = Duration.ofSeconds(2);
        this.warningExceptionTime = Duration.ofSeconds(2);
        this.maxWorkerExecuteTime = Duration.ofSeconds(60);
        this.internalBlockingPoolSize = internalBlockingPoolSize;
        this.queueSize = OptionalInt.empty();
        this.growthResistance = 0.0f;
        this.blockedThreadCheckInterval = Duration.ofSeconds(1);
        this.useAsyncDNS = true;
    }

    public boolean caching() {
        return caching;
    }

    public Optional<String> cacheDirectory() {
        return cacheDirectory;
    }

    public boolean classpathResolving() {
        return classpathResolving;
    }

    public OptionalInt eventLoopsPoolSize() {
        return eventLoopsPoolSize;
    }

    public Duration maxEventLoopExecuteTime() {
        return maxEventLoopExecuteTime;
    }

    public Duration warningExceptionTime() {
        return warningExceptionTime;
    }

    public Duration maxWorkerExecuteTime() {
        return maxWorkerExecuteTime;
    }

    public int internalBlockingPoolSize() {
        return internalBlockingPoolSize;
    }

    public OptionalInt queueSize() {
        return queueSize;
    }

    public float growthResistance() {
        return growthResistance;
    }

    public Duration blockedThreadCheckInterval() {
        return blockedThreadCheckInterval;
    }

    public boolean useAsyncDNS() {
        return useAsyncDNS;
    }
}
