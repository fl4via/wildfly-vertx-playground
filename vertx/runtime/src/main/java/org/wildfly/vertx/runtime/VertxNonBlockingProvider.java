/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.runtime;

import java.util.function.Supplier;

import io.quarkus.arc.spi.NonBlockingProvider;
import io.quarkus.vertx.VertxContextSupport;
import io.smallrye.mutiny.Uni;

/**
 * REFERENCE ONLY
 *
 * This class is from Quarkus VertX and provides Arc non-blocking support for VertX contexts.
 * Kept as reference for future adaptation to WildFly.
 *
 * @author Flavia Rainone
 */
public class VertxNonBlockingProvider implements NonBlockingProvider {
    @Override
    public <T> T subscribeAndAwait(Supplier<Uni<T>> uniSupplier) throws Throwable {
        return VertxContextSupport.subscribeAndAwait(uniSupplier);
    }
}
