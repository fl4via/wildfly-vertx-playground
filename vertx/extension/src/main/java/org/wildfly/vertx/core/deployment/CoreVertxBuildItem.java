/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.core.deployment;

import java.util.function.Supplier;

import io.vertx.core.Vertx;

/**
 * Holds a reference to the vertx instance during deployment processing.
 *
 * REFERENCE ONLY: This class is a copy of io.quarkus.vertx.core.deployment.CoreVertxBuildItem.
 * Kept temporarily as a reference for understanding Quarkus architecture.
 * Quarkus BuildItems are replaced by WildFly MSC Services at runtime.
 *
 * TODO: Delete
 *
 * @author Flavia Rainone
 */
public final class CoreVertxBuildItem {

    private final Supplier<Vertx> vertx;

    public CoreVertxBuildItem(Supplier<Vertx> vertx) {
        this.vertx = vertx;
    }

    public Supplier<Vertx> getVertx() {
        return vertx;
    }

}
