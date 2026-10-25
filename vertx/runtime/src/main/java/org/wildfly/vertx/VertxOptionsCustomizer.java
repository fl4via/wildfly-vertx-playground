/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx;

import java.util.function.Consumer;

import io.vertx.core.VertxOptions;

/**
 * Allows customizing the {@link VertxOptions} used to create the managed {@link io.vertx.core.Vertx} instance.
 * <p>
 * Beans exposing this interface receive the {@link VertxOptions} computed from the application configuration, and
 * extensions customizing the options.
 *
 * REFERENCE ONLY: This class is a copy of io.quarkus.vertx.VertxOptionsCustomizer.
 * Kept temporarily as a reference for understanding Quarkus architecture.
 *
 * TODO: Delete
 *
 * @author Flavia Rainone
 */
public interface VertxOptionsCustomizer extends Consumer<VertxOptions> {

}
