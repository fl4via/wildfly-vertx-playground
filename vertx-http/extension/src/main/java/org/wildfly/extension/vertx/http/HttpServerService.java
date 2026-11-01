/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.extension.vertx.http;

import io.vertx.core.Vertx;
import io.vertx.core.http.HttpServer;
import io.vertx.core.http.HttpServerOptions;
import io.vertx.core.net.SocketAddress;
import io.vertx.ext.web.Router;
import org.jboss.logging.Logger;
import org.jboss.msc.service.Service;
import org.jboss.msc.service.ServiceName;
import org.jboss.msc.service.StartContext;
import org.jboss.msc.service.StartException;
import org.jboss.msc.service.StopContext;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * MSC Service for managing the Vert.x HTTP server lifecycle.
 *
 * <p>This service:
 * <ul>
 *   <li>Depends on the core {@link org.wildfly.extension.vertx.VertxService}</li>
 *   <li>Creates a Vert.x {@link Router} for HTTP request routing</li>
 *   <li>Creates and starts a Vert.x {@link HttpServer}</li>
 *   <li>Configures the server based on subsystem attributes</li>
 *   <li>Manages graceful shutdown</li>
 * </ul>
 *
 * <p><strong>POC Notes:</strong> Currently creates a basic HTTP server.
 * Future implementations will:
 * <ul>
 *   <li>Integrate VertxHttpRecorder logic (1918 lines from Quarkus)</li>
 *   <li>Support SSL/TLS configuration</li>
 *   <li>Add CORS support</li>
 *   <li>Configure request body limits</li>
 *   <li>Set up compression</li>
 *   <li>Handle proxy headers (X-Forwarded-*, Forwarded)</li>
 * </ul>
 *
 * @author Flavia Rainone
 */
public class HttpServerService implements Service<HttpServer> {

    private static final Logger log = Logger.getLogger(HttpServerService.class);

    public static final ServiceName SERVICE_NAME = ServiceName.of("wildfly", "vertx", "http");

    private final VertxHttpConfiguration config;
    private volatile java.util.function.Supplier<Vertx> vertxSupplier;
    private volatile java.util.function.Supplier<Router> routerSupplier;
    private volatile Vertx vertx;
    private volatile Router router;
    private volatile HttpServer httpServer;

    public HttpServerService(VertxHttpConfiguration config) {
        this.config = config;
    }

    public void setVertxSupplier(java.util.function.Supplier<Vertx> supplier) {
        this.vertxSupplier = supplier;
    }

    public void setRouterSupplier(java.util.function.Supplier<Router> supplier) {
        this.routerSupplier = supplier;
    }

    @Override
    public void start(StartContext context) throws StartException {
        log.info("Starting Vert.x HTTP server service");

        try {
            // Get the Vertx instance from the injected supplier
            // The supplier will block until the dependency service is UP
            if (vertxSupplier == null) {
                throw new StartException("Vertx supplier not injected");
            }

            vertx = vertxSupplier.get();
            if (vertx == null) {
                throw new StartException("Vertx supplier returned null");
            }

            // Obtain the shared router from the VertxRouterService dependency
            if (routerSupplier == null) {
                throw new StartException("Router supplier not injected");
            }
            router = routerSupplier.get();
            if (router == null) {
                throw new StartException("Router supplier returned null");
            }

            // Add a simple test route for POC
            router.get("/").handler(routingContext -> routingContext.response()
                    .putHeader("content-type", "text/plain")
                    .end("Hello from WildFly Vert.x HTTP Server!"));

            // Create HTTP server options
            HttpServerOptions options = new HttpServerOptions();
            options.setPort(config.getPort());
            options.setHost(config.getHost());

            // Configure body limits
            options.setMaxHeaderSize(8192);
            // Note: body max size is handled by BodyHandler, not HttpServerOptions

            // Configure compression
            if (config.isEnableCompression()) {
                options.setCompressionSupported(true);
                options.setCompressionLevel(config.getCompressionLevel());
            }

            // Configure SSL if enabled
            if (config.isSslEnabled()) {
                // TODO: SSL configuration - implement in future
                // options.setSsl(true);
                // options.setKeyStoreOptions(...);
                log.infof("SSL enabled on port %d (SSL configuration not yet implemented)", config.getSslPort());
            }

            // Create HTTP server and route requests through the router
            httpServer = vertx.createHttpServer(options);
            httpServer.requestHandler(router);

            // Start listening - use CompletableFuture for async start
            SocketAddress address = SocketAddress.inetSocketAddress(config.getPort(), config.getHost());

            CompletableFuture<HttpServer> startFuture = new CompletableFuture<>();
            httpServer.listen(address).onComplete(ar -> {
                if (ar.succeeded()) {
                    startFuture.complete(ar.result());
                } else {
                    startFuture.completeExceptionally(ar.cause());
                }
            });

            // Wait for server to start (synchronously for MSC service start)
            try {
                HttpServer startedServer = startFuture.get(30, TimeUnit.SECONDS);
                log.infof("Vert.x HTTP server listening on http://%s:%d", config.getHost(), startedServer.actualPort());
            } catch (Exception e) {
                throw new StartException("Failed to start HTTP server within timeout", e);
            }

        } catch (StartException e) {
            throw e;
        } catch (Exception e) {
            throw new StartException("Failed to start Vert.x HTTP server", e);
        }
    }

    @Override
    public void stop(StopContext context) {
        log.info("Stopping Vert.x HTTP server service");

        if (httpServer != null) {
            CompletableFuture<Void> stopFuture = new CompletableFuture<>();
            httpServer.close().onComplete(ar -> {
                if (ar.succeeded()) {
                    log.info("Vert.x HTTP server stopped successfully");
                    stopFuture.complete(null);
                } else {
                    log.error("Error stopping Vert.x HTTP server", ar.cause());
                    stopFuture.completeExceptionally(ar.cause());
                }
            });

            try {
                stopFuture.get(30, TimeUnit.SECONDS);
            } catch (Exception e) {
                log.warn("Error or timeout waiting for HTTP server to stop", e);
            }
        }

        httpServer = null;
        router = null;
        vertx = null;
    }

    @Override
    public HttpServer getValue() throws IllegalStateException {
        if (httpServer == null) {
            throw new IllegalStateException("HTTP server not started");
        }
        return httpServer;
    }
}
