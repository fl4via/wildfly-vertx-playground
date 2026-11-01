/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.http.deployment.spi;

import io.quarkus.builder.item.SimpleBuildItem;

/**
 * Marker to indicate that the HTTP server has been initialized.
 */
public final class HttpServerStartedBuildItem extends SimpleBuildItem {
}
