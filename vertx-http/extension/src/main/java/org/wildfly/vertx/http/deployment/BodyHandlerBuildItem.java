/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.http.deployment;

import io.vertx.core.Handler;
import io.vertx.ext.web.RoutingContext;

/**
 * Holds the HTTP body handler during deployment processing.
 *
 * <p>POC Notes: Adapted from {@code io.quarkus.vertx.http.deployment.BodyHandlerBuildItem}.
 * In WildFly, this will be stored in DeploymentUnit attachments ({@link VertxHttpAttachments#BODY_HANDLER})
 * and used to configure body handling (max size, file uploads, etc.).
 * In Quarkus, this extends SimpleBuildItem for build-time data flow.
 *
 * @author Flavia Rainone
 */
public final class BodyHandlerBuildItem {
    private final Handler<RoutingContext> handler;

    public BodyHandlerBuildItem(Handler<RoutingContext> handler) {
        this.handler = handler;
    }

    public Handler<RoutingContext> getHandler() {
        return handler;
    }
}
