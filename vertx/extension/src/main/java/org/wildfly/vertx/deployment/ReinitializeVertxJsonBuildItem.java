/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.deployment;

/**
 * Marker used to force the re-initialization of Vert.x JSON handling in native-image.
 *
 * REFERENCE ONLY: This class is a copy of io.quarkus.vertx.deployment.ReinitializeVertxJsonBuildItem.
 * Kept temporarily as a reference for understanding Quarkus architecture.
 * Native image support is not relevant for WildFly's JVM target.
 *
 * TODO: Delete
 *
 * @author Flavia Rainone
 */
public final class ReinitializeVertxJsonBuildItem {
}
