/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.http;

import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;

/**
 * This annotation can be used to disable the compression of an HTTP response for a particular method.
 *
 * POC Notes: Adapted from io.quarkus.vertx.http.Uncompressed.
 * Unchanged from Quarkus - HTTP compression control annotation.
 *
 * @see Compressed
 * @author Flavia Rainone
 */
@Retention(RUNTIME)
@Target(METHOD)
public @interface Uncompressed {

}
