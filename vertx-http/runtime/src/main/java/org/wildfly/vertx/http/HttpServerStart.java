/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.http;

import io.vertx.core.http.HttpServerConfig;

/**
 * CDI event fired asynchronously when the HTTP server starts listening on the configured host and port.
 *
 * <pre>
 * &#064;ApplicationScoped
 * public class MyListener {
 *
 *     void httpStarted(&#064;ObservesAsync HttpServerStart start) {
 *         // ...notified when the HTTP server starts listening
 *     }
 * }
 * </pre>
 *
 * POC Notes: Adapted from io.quarkus.vertx.http.HttpServerStart.
 * Unchanged from Quarkus - CDI event marker for HTTP server startup.
 *
 * @author Flavia Rainone
 */
public record HttpServerStart(HttpServerConfig config) {

}
