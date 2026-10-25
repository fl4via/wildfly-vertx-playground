/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.deployment;

/**
 * Indicates that the current Vertx request context data needs
 * to be copied into the connection context.
 *
 * REFERENCE ONLY: This class is a copy of io.quarkus.vertx.deployment.CopyVertxContextDataBuildItem.
 * Kept temporarily as a reference for understanding Quarkus architecture.
 * Quarkus BuildItems are replaced by WildFly MSC Services at runtime.
 *
 * TODO: Delete
 *
 * @deprecated currently has no impact: it seems we might be able to remove this.
 * @author Flavia Rainone
 */
@Deprecated
public final class CopyVertxContextDataBuildItem {

    private final String property;

    public CopyVertxContextDataBuildItem(String property) {
        this.property = property;
    }

    public String getProperty() {
        return property;
    }
}
