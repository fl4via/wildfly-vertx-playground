/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.http;

import io.vertx.core.http.HttpServerConfig;
import io.vertx.core.net.ServerSSLOptions;

/**
 * Interface exposed by CDI beans willing to customize the HTTP server configuration.
 *
 * POC Notes: Adapted from io.quarkus.vertx.http.HttpServerConfigCustomizer.
 * Unchanged from Quarkus - configuration customization hook for Vert.x HTTP server.
 *
 * @author Flavia Rainone
 */
public interface HttpServerConfigCustomizer {

    /**
     * Allows customizing the HTTP server configuration.
     */
    default void customizeHttpServer(HttpServerConfig config) {
        // NO-OP
    }

    /**
     * Allows customizing the HTTPS server configuration.
     */
    default void customizeHttpsServer(HttpServerConfig config, ServerSSLOptions sslOptions) {
        // NO-OP
    }

    /**
     * Allows customizing the server listening on a domain socket if any.
     */
    default void customizeDomainSocketServer(HttpServerConfig config) {
        // NO-OP
    }

}
