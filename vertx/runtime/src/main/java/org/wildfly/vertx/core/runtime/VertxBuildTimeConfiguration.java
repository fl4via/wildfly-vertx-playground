/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.core.runtime;

import org.wildfly.vertx.core.runtime.config.NativeTransportMode;
import org.wildfly.vertx.core.runtime.config.NativeTransportType;

/**
 * Build-time configuration for Vert.x.
 * This configuration is set when the subsystem is initialized and doesn't change at runtime.
 *
 * POC Notes: Simplified POJO version of io.quarkus.vertx.core.runtime.config.VertxBuildTimeConfig.
 * In Quarkus, this is a SmallRye Config interface with @ConfigMapping annotations.
 * For WildFly POC, we use a simple POJO with the properties needed by VertxCoreRecorder.
 *
 * @author Flavia Rainone
 */
public class VertxBuildTimeConfiguration {

    private final boolean preferNativeTransport;
    private final NativeTransportMode nativeTransport;
    private final NativeTransportType nativeTransportType;

    /**
     * Create build-time config with default values.
     */
    public VertxBuildTimeConfiguration() {
        this.preferNativeTransport = false;
        this.nativeTransport = NativeTransportMode.DISABLED;
        this.nativeTransportType = NativeTransportType.AUTO;
    }

    /**
     * Create build-time config with specified values.
     */
    public VertxBuildTimeConfiguration(boolean preferNativeTransport,
                                        NativeTransportMode nativeTransport,
                                        NativeTransportType nativeTransportType) {
        this.preferNativeTransport = preferNativeTransport;
        this.nativeTransport = nativeTransport;
        this.nativeTransportType = nativeTransportType;
    }

    /**
     * Whether to prefer native transport (epoll, kqueue, io_uring) if available.
     */
    public boolean preferNativeTransport() {
        return preferNativeTransport;
    }

    /**
     * Native transport mode configuration.
     */
    public NativeTransportMode nativeTransport() {
        return nativeTransport;
    }

    /**
     * Specific native transport type to use.
     */
    public NativeTransportType nativeTransportType() {
        return nativeTransportType;
    }
}
