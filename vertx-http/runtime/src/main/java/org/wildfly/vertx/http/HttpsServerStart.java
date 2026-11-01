/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.http;

import io.vertx.core.http.HttpServerConfig;
import io.vertx.core.net.ServerSSLOptions;

/**
 * CDI event fired asynchronously when the HTTPS server starts listening on the configured host and port.
 *
 * <pre>
 * &#064;ApplicationScoped
 * public class MyListener {
 *
 *     void httpsStarted(&#064;ObservesAsync HttpsServerStart start) {
 *         // ...notified when the HTTPS server starts listening
 *     }
 * }
 * </pre>
 *
 * POC Notes: Adapted from io.quarkus.vertx.http.HttpsServerStart.
 * Unchanged from Quarkus - CDI event marker for HTTPS server startup.
 *
 * @author Flavia Rainone
 */
public record HttpsServerStart(HttpServerConfig config, ServerSSLOptions sslOptions) {

}
