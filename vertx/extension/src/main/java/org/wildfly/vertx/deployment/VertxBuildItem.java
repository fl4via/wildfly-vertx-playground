/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.deployment;

import io.vertx.core.Vertx;

/**
 * Holds a reference to the VertX instance.
 *
 * REFERENCE ONLY: This class is a copy of io.quarkus.vertx.deployment.VertxBuildItem.
 * Kept temporarily as a reference for understanding Quarkus architecture.
 * Quarkus BuildItems are replaced by WildFly MSC Services at runtime.
 *
 * TODO: Delete
 *
 * @author Flavia Rainone
 */
public final class VertxBuildItem {

    private final Vertx vertx;

    public VertxBuildItem(Vertx vertx) {
        this.vertx = vertx;
    }

    public Vertx getVertx() {
        return vertx;
    }

}
