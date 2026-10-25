/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.core.runtime;

import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

import org.jboss.logging.Logger;
import org.jboss.threads.EnhancedQueueExecutor;
import org.jboss.threads.JBossExecutors;

import io.vertx.core.spi.ExecutorServiceFactory;

/**
 * Executor service factory for Vert.x worker pools.
 * Creates JBoss EnhancedQueueExecutor instances configured for Vert.x.
 *
 * POC Notes: Adapted from io.quarkus.vertx.core.runtime.QuarkusExecutorFactory.
 * Changes from original Quarkus version:
 * - Replaced LaunchMode with VertxLaunchMode
 * - Replaced VertxConfiguration with VertxRuntimeConfiguration
 * - Removed DevModeExecutorService usage (POC excludes dev mode)
 * - Removed ExecutorRecorder dependency, inlined calculateMaxThreads()
 * - Simplified to production mode only for POC
 *
 * @author Flavia Rainone
 */
public class QuarkusExecutorFactory implements ExecutorServiceFactory {
    static volatile ExecutorService sharedExecutor;
    // POC: DevModeExecutorService excluded for production POC
    // static volatile DevModeExecutorService devModeExecutor;
    private static final AtomicInteger executorCount = new AtomicInteger(0);
    private static final Logger log = Logger.getLogger(QuarkusExecutorFactory.class);

    private final VertxRuntimeConfiguration conf;
    private final VertxLaunchMode launchMode;

    public QuarkusExecutorFactory(VertxRuntimeConfiguration conf, VertxLaunchMode launchMode) {
        this.conf = conf;
        this.launchMode = launchMode;
    }

    @Override
    public ExecutorService createExecutor(ThreadFactory threadFactory, Integer concurrency, Integer maxConcurrency) {
        // The current Vertx impl creates two external executors during initialization
        // The first one is used for the worker thread pool, the second one is used internally,
        // and additional executors may be created on demand
        // Unfortunately, there is no way to distinguish the particular executor types
        // Therefore, we only consider the first one as the worker thread pool
        // Note that in future versions of Vertx this may change!
        if (executorCount.incrementAndGet() == 1) {
            // The first executor should be the worker thread pool
            // POC: Simplified for production mode only (no dev mode support)
            if (launchMode != VertxLaunchMode.DEVELOPMENT) {
                if (sharedExecutor == null) {
                    log.warn("Shared executor not set. Unshared executor will be created for blocking work");
                    // This should only happen in tests using Vert.x directly in a unit test
                    sharedExecutor = internalCreateExecutor(threadFactory, concurrency, maxConcurrency);
                }
                return sharedExecutor;
            } else {
                // POC: Dev mode support excluded for POC
                log.warn("Development mode not supported in WildFly POC, creating unshared executor");
                return internalCreateExecutor(threadFactory, concurrency, maxConcurrency);
            }
        }
        return internalCreateExecutor(threadFactory, concurrency, maxConcurrency);
    }

    /**
     * In dev mode, shut down the underlying executor and then initialize a new one.
     * POC: Dev mode not supported, method is a no-op.
     */
    public static void reinitializeDevModeExecutor() {
        // POC: Dev mode support excluded
        log.warn("reinitializeDevModeExecutor called but dev mode not supported in WildFly POC");
    }

    private ExecutorService internalCreateExecutor(ThreadFactory threadFactory, Integer concurrency, Integer maxConcurrency) {
        final EnhancedQueueExecutor.Builder builder = new EnhancedQueueExecutor.Builder()
                .setRegisterMBean(false)
                .setHandoffExecutor(JBossExecutors.rejectingExecutor())
                .setThreadFactory(JBossExecutors.resettingThreadFactory(threadFactory));
        // run time config variables
        builder.setCorePoolSize(concurrency);
        // POC: Inline calculateMaxThreads() from ExecutorRecorder
        int maxThreads = maxConcurrency != null ? maxConcurrency : calculateMaxThreads();
        builder.setMaximumPoolSize(maxThreads);

        if (conf != null) {
            if (conf.queueSize().isPresent()) {
                if (conf.queueSize().getAsInt() < 0) {
                    builder.setMaximumQueueSize(Integer.MAX_VALUE);
                    builder.setQueueLimited(false);
                } else {
                    builder.setMaximumQueueSize(conf.queueSize().getAsInt());
                }
            } else {
                builder.setQueueLimited(false);
            }
            builder.setGrowthResistance(conf.growthResistance());
            // POC: VertxRuntimeConfiguration doesn't have keepAliveTime, use default
            // builder.setKeepAliveTime(conf.keepAliveTime());
            builder.setKeepAliveTime(Duration.ofSeconds(30));
        }

        final EnhancedQueueExecutor eqe = builder.build();

        // POC: VertxRuntimeConfiguration doesn't have prefill, always prestart
        // if (conf != null && conf.prefill()) {
        eqe.prestartAllCoreThreads();
        // }

        return eqe;
    }

    /**
     * Calculate maximum thread pool size.
     * POC: Inlined from io.quarkus.runtime.ExecutorRecorder.calculateMaxThreads()
     */
    private static int calculateMaxThreads() {
        int cpus = Runtime.getRuntime().availableProcessors();
        // max of (8 * cores, 200)
        // e.g., 4 cores → 200, 48 cores → 384
        return Math.max(8 * cpus, 200);
    }
}
