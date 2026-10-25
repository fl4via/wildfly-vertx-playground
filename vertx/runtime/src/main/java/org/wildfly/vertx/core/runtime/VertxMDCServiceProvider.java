/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.core.runtime;

import java.util.concurrent.ConcurrentHashMap;

import io.vertx.core.internal.VertxBootstrap;
import io.vertx.core.spi.VertxServiceProvider;
import io.vertx.core.spi.context.storage.ContextLocal;

/**
 * Vert.x service provider that registers the MDC context local storage.
 * This allows MDC (Mapped Diagnostic Context) to work correctly with Vert.x contexts.
 *
 * POC Notes: Copied from io.quarkus.vertx.core.runtime.VertxMDCServiceProvider with no changes.
 * Used by VertxMDC for HTTP request tracing and logging context.
 *
 * @author Flavia Rainone
 */
public class VertxMDCServiceProvider implements VertxServiceProvider {

    @SuppressWarnings("unchecked")
    static final ContextLocal<ConcurrentHashMap<String, Object>> MDC_LOCAL = (ContextLocal<ConcurrentHashMap<String, Object>>) (ContextLocal<?>) ContextLocal
            .registerLocal(ConcurrentHashMap.class, ConcurrentHashMap::new);

    @Override
    public void init(VertxBootstrap builder) {
        // ContextLocal registration happens via the static field above.
    }
}
