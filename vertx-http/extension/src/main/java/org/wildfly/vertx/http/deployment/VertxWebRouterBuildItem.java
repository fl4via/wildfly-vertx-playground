/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.http.deployment;

import io.vertx.ext.web.Router;

/**
 * Holds references to the Vert.x web routers during deployment processing.
 *
 * <p>POC Notes: Adapted from {@code io.quarkus.vertx.http.deployment.VertxWebRouterBuildItem}.
 * In WildFly, routers will be obtained from the {@link HttpServerService} MSC service.
 * In Quarkus, this extends SimpleBuildItem and uses RuntimeValue wrappers for deferred initialization.
 *
 * <p>Contains multiple router instances for different purposes:
 * <ul>
 *   <li>HTTP router - main HTTP traffic</li>
 *   <li>Main router - application routes</li>
 *   <li>Framework router - framework endpoints (when separated from application)</li>
 *   <li>Management router - management interface (optional)</li>
 * </ul>
 *
 * <p>POC Scope: SmallRye Mutiny Router removed - Mutiny is a MicroProfile reactive framework,
 * not part of HTTP server core. Applications can use Mutiny if needed, but HTTP transport
 * only needs plain Vert.x Router (like Undertow doesn't require reactive APIs).
 *
 * @author Flavia Rainone
 */
public final class VertxWebRouterBuildItem {

    private final Router httpRouter;
    private final Router mainRouter;
    private final Router frameworkRouter;
    private final Router managementRouter;

    VertxWebRouterBuildItem(Router httpRouter, Router mainRouter,
            Router frameworkRouter,
            Router managementRouter) {
        this.httpRouter = httpRouter;
        this.mainRouter = mainRouter;
        this.frameworkRouter = frameworkRouter;
        this.managementRouter = managementRouter; // Can be null if the management interface is disabled
    }

    public Router getHttpRouter() {
        return httpRouter;
    }

    /**
     * Will be {@code null} if `${quarkus.http.root-path}` is {@literal /}.
     *
     * @return Router
     */
    public Router getMainRouter() {
        return mainRouter;
    }

    /**
     * Will be {@code null} if {@code ${quarkus.http.root-path}} is the same as
     * {@code ${quarkus.http.non-application-root-path}}.
     *
     * @return Router
     */
    public Router getFrameworkRouter() {
        return frameworkRouter;
    }

    /**
     * Will be {@code null} if the management interface is disabled.
     *
     * @return Router
     */
    public Router getManagementRouter() {
        return managementRouter;
    }
}
