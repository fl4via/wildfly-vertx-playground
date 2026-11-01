/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.http.runtime;

import java.util.function.Consumer;

import io.vertx.core.Handler;
import io.vertx.ext.web.Route;
import io.vertx.ext.web.RoutingContext;

/**
 * Consumer that configures a Vert.x {@link Route} with a request handler.
 *
 * POC Notes: Adapted from io.quarkus.vertx.http.runtime.HandlerConsumer.
 * Unchanged from Quarkus - pure Vert.x routing logic.
 *
 * @author Flavia Rainone
 */
public class HandlerConsumer implements Consumer<Route> {
    Handler<RoutingContext> handler;

    public Handler<RoutingContext> getHandler() {
        return handler;
    }

    public void setHandler(Handler<RoutingContext> handler) {
        this.handler = handler;
    }

    @Override
    public void accept(Route route) {
        route.handler(handler);
    }
}
