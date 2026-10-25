/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.core.deployment;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import org.jboss.threads.ContextHandler;

/**
 * Declares which keys should not be propagated before a task is executed in
 * the {@link ContextHandler#runWith(Runnable, Object)} method.
 *
 * REFERENCE ONLY: This class is a copy of io.quarkus.vertx.core.deployment.IgnoredContextLocalDataKeysBuildItem.
 * Kept temporarily as a reference for understanding Quarkus architecture.
 * Quarkus BuildItems are replaced by WildFly MSC Services at runtime.
 *
 * TODO: Delete
 *
 * @author Flavia Rainone
 */
public final class IgnoredContextLocalDataKeysBuildItem {

    private final Supplier<List<String>> ignoredKeysSupplier;

    public IgnoredContextLocalDataKeysBuildItem(Supplier<List<String>> ignoredKeysSupplier) {
        this.ignoredKeysSupplier = Objects.requireNonNull(ignoredKeysSupplier);
    }

    public Supplier<List<String>> getIgnoredKeysSupplier() {
        return ignoredKeysSupplier;
    }
}
