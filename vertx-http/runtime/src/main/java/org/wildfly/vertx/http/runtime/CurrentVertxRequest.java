/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.http.runtime;

import jakarta.enterprise.context.RequestScoped;
import jakarta.enterprise.inject.Produces;

import io.vertx.ext.web.RoutingContext;

/**
 * CDI producer for making the current Vert.x {@link RoutingContext} available for injection.
 * Provides request-scoped access to the current HTTP request context.
 *
 * POC Notes: Adapted from io.quarkus.vertx.http.runtime.CurrentVertxRequest.
 * Unchanged from Quarkus - standard Jakarta EE CDI, compatible with WildFly's Weld.
 *
 * @author Flavia Rainone
 */
@RequestScoped
public class CurrentVertxRequest {

    private RoutingContext current;
    private Object otherHttpContextObject;

    @Produces
    @RequestScoped
    public RoutingContext getCurrent() {
        return current;
    }

    public CurrentVertxRequest setCurrent(RoutingContext current) {
        this.current = current;
        return this;
    }

    public CurrentVertxRequest setCurrent(RoutingContext current, Object otherHttpContextObject) {
        this.current = current;
        this.otherHttpContextObject = otherHttpContextObject;
        return this;
    }

    public Object getOtherHttpContextObject() {
        return otherHttpContextObject;
    }

    public void setOtherHttpContextObject(Object otherHttpContextObject) {
        this.otherHttpContextObject = otherHttpContextObject;
    }
}
