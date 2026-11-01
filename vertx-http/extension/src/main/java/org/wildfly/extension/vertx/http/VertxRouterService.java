/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.extension.vertx.http;

import java.util.function.Supplier;

import io.vertx.core.Vertx;
import io.vertx.ext.web.Router;
import org.jboss.logging.Logger;
import org.jboss.msc.service.Service;
import org.jboss.msc.service.ServiceName;
import org.jboss.msc.service.StartContext;
import org.jboss.msc.service.StartException;
import org.jboss.msc.service.StopContext;

/**
 * MSC service that owns the shared Vert.x {@link Router} for the HTTP transport.
 *
 * <p>The router is created once per server from the {@link org.wildfly.extension.vertx.VertxService
 * core Vert.x instance} and shared by every component that needs to mount routes onto the HTTP
 * server: the {@link HttpServerService} binds it as the server request handler, and deployment
 * bridges (such as the undertow-vertx servlet container) depend on this service to register their
 * own {@code Handler<RoutingContext>} at runtime. Vert.x routers accept route additions after the
 * server has started, so deployments can mount and unmount handlers throughout the server lifetime.
 *
 * <p><strong>POC Notes:</strong> Extracting router ownership into its own service gives a stable
 * integration contract ({@link #ROUTER_SERVICE_NAME}) for other subsystems. In Quarkus the router
 * is produced as a {@code VertxWebRouterBuildItem}; here it is an MSC service value.
 *
 * @author Flavia Rainone
 */
public class VertxRouterService implements Service<Router> {

    private static final Logger log = Logger.getLogger(VertxRouterService.class);

    /**
     * Service name under which the shared Vert.x {@link Router} is published.
     */
    public static final ServiceName ROUTER_SERVICE_NAME = ServiceName.of("wildfly", "vertx", "http", "router");

    private volatile Supplier<Vertx> vertxSupplier;
    private volatile Router router;

    public void setVertxSupplier(Supplier<Vertx> vertxSupplier) {
        this.vertxSupplier = vertxSupplier;
    }

    @Override
    public void start(StartContext context) throws StartException {
        if (vertxSupplier == null) {
            throw new StartException("Vertx supplier not injected");
        }
        Vertx vertx = vertxSupplier.get();
        if (vertx == null) {
            throw new StartException("Vertx supplier returned null");
        }
        router = Router.router(vertx);
        log.debug("Vert.x HTTP router created");
    }

    @Override
    public void stop(StopContext context) {
        router = null;
    }

    @Override
    public Router getValue() throws IllegalStateException {
        Router current = router;
        if (current == null) {
            throw new IllegalStateException("Router not available");
        }
        return current;
    }
}
