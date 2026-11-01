/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.http;

import io.vertx.core.http.HttpServerConfig;

/**
 * CDI event fired asynchronously when the Unix Domain Socket server starts listening on the configured socket path.
 *
 * <pre>
 * &#064;ApplicationScoped
 * public class MyListener {
 *
 *     void domainSocketStarted(&#064;ObservesAsync DomainSocketServerStart start) {
 *         // ...notified when the Unix Domain Socket server starts listening
 *     }
 * }
 * </pre>
 *
 * POC Notes: Adapted from io.quarkus.vertx.http.DomainSocketServerStart.
 * Unchanged from Quarkus - CDI event marker for Unix Domain Socket server startup.
 *
 * @author Flavia Rainone
 */
public record DomainSocketServerStart(HttpServerConfig config) {

}
