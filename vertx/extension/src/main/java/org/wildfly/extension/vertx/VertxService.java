/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.extension.vertx;

import io.vertx.core.Vertx;
import io.vertx.core.VertxOptions;
import org.jboss.logging.Logger;
import org.jboss.msc.service.Service;
import org.jboss.msc.service.ServiceName;
import org.jboss.msc.service.StartContext;
import org.jboss.msc.service.StartException;
import org.jboss.msc.service.StopContext;

/**
 * MSC Service that manages the Vertx instance lifecycle.
 * This service creates and configures a Vertx instance based on subsystem configuration.
 *
 * POC Notes: Based on io.quarkus.vertx.core.runtime.VertxCoreRecorder
 * VertX 5.x uses SLF4J for logging (not the old VertxLogDelegateFactory pattern).
 * WildFly's SLF4J is already configured to use JBoss LogManager, so no additional
 * logging configuration is needed.
 *
 * @author Flavia Rainone
 */
public class VertxService implements Service<Vertx> {

    public static final ServiceName SERVICE_NAME = ServiceName.of("wildfly", "vertx", "core");

    private static final Logger log = Logger.getLogger(VertxService.class);

    static {
        // Disable Thread Context ClassLoader checks in VertX
        // This matches what Quarkus does in VertxCoreRecorder static initializer
        System.setProperty("vertx.disableTCCL", "true");
    }

    private final VertxConfiguration configuration;
    private volatile Vertx vertx;

    public VertxService(VertxConfiguration configuration) {
        this.configuration = configuration;
    }

    @Override
    public void start(StartContext context) throws StartException {
        log.info("Starting Vert.x core service");

        try {
            VertxOptions options = new VertxOptions();

            // Configure event loop pool size
            if (configuration.getEventLoopPoolSize() > 0) {
                options.setEventLoopPoolSize(configuration.getEventLoopPoolSize());
            }

            // Configure worker pool size
            if (configuration.getWorkerPoolSize() > 0) {
                options.setWorkerPoolSize(configuration.getWorkerPoolSize());
            }

            // Configure internal blocking pool size
            if (configuration.getInternalBlockingPoolSize() > 0) {
                options.setInternalBlockingPoolSize(configuration.getInternalBlockingPoolSize());
            }

            // TODO: Configure native transport based on preferNativeTransport
            // TODO: Configure clustering if clusterMode is enabled
            // This will be implemented when we convert VertxCoreRecorder logic

            vertx = Vertx.vertx(options);

            log.infof("Vert.x core instance created (event-loops: %d, worker-pool: %d, internal-blocking-pool: %d)",
                    options.getEventLoopPoolSize(),
                    options.getWorkerPoolSize(),
                    options.getInternalBlockingPoolSize());
        } catch (Exception e) {
            throw new StartException("Failed to start VertX instance", e);
        }
    }

    @Override
    public void stop(StopContext context) {
        log.info("Stopping VertX service");

        if (vertx != null) {
            try {
                // Close VertX instance synchronously
                vertx.close().toCompletionStage().toCompletableFuture().join();
                log.info("Vert.x core instance stopped");
            } catch (Exception e) {
                log.error("Error stopping VertX instance", e);
            } finally {
                vertx = null;
            }
        }
    }

    @Override
    public Vertx getValue() throws IllegalStateException {
        if (vertx == null) {
            throw new IllegalStateException("VertX service not started");
        }
        return vertx;
    }
}
