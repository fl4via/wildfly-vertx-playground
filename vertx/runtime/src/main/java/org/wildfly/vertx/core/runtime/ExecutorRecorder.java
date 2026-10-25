/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.core.runtime;

/**
 * Utility for calculating executor pool sizes.
 *
 * POC Notes: Simplified version of io.quarkus.runtime.ExecutorRecorder for WildFly.
 * In Quarkus, ExecutorRecorder manages the main executor service and calculates pool sizes.
 * For WildFly POC, we provide the core calculation methods needed by VertxCoreRecorder.
 *
 * @author Flavia Rainone
 */
public class ExecutorRecorder {

    private static final int CPUS = Runtime.getRuntime().availableProcessors();

    /**
     * Calculate the maximum size for an executor pool based on thread pool config.
     * This is used by Vert.x to configure the worker pool size.
     *
     * @param threadPoolConfig the thread pool configuration
     * @return the maximum pool size
     */
    public static int getMaxSize(VertxThreadPoolConfig threadPoolConfig) {
        if (threadPoolConfig.maxThreads().isPresent()) {
            return threadPoolConfig.maxThreads().getAsInt();
        }

        // Auto-calculate: max of (8 * cores, 200)
        // e.g., 4 cores → 200, 48 cores → 384
        return Math.max(8 * CPUS, 200);
    }

    /**
     * Get the number of available processors.
     *
     * @return the CPU count
     */
    public static int availableProcessors() {
        return CPUS;
    }
}
