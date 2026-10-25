/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.extension.vertx;

/**
 * Configuration holder for Vertx subsystem.
 * This is passed to the VertxService to configure the Vertx instance.
 *
 * @author Flavia Rainone
 */
public class VertxConfiguration {

    private final boolean preferNativeTransport;
    private final int eventLoopPoolSize;
    private final int workerPoolSize;
    private final int internalBlockingPoolSize;
    private final boolean clusterMode;
    private final String clusterHost;
    private final Integer clusterPort;

    public VertxConfiguration(
            boolean preferNativeTransport,
            int eventLoopPoolSize,
            int workerPoolSize,
            int internalBlockingPoolSize,
            boolean clusterMode,
            String clusterHost,
            Integer clusterPort) {
        this.preferNativeTransport = preferNativeTransport;
        this.eventLoopPoolSize = eventLoopPoolSize;
        this.workerPoolSize = workerPoolSize;
        this.internalBlockingPoolSize = internalBlockingPoolSize;
        this.clusterMode = clusterMode;
        this.clusterHost = clusterHost;
        this.clusterPort = clusterPort;
    }

    public boolean isPreferNativeTransport() {
        return preferNativeTransport;
    }

    public int getEventLoopPoolSize() {
        return eventLoopPoolSize;
    }

    public int getWorkerPoolSize() {
        return workerPoolSize;
    }

    public int getInternalBlockingPoolSize() {
        return internalBlockingPoolSize;
    }

    public boolean isClusterMode() {
        return clusterMode;
    }

    public String getClusterHost() {
        return clusterHost;
    }

    public Integer getClusterPort() {
        return clusterPort;
    }
}
