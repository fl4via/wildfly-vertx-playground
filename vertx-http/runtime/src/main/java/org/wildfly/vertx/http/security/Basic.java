/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.http.security;

import io.quarkus.vertx.http.runtime.AuthRuntimeConfig;
import io.quarkus.vertx.http.runtime.security.BasicAuthenticationMechanism;
import io.quarkus.vertx.http.runtime.security.HttpAuthenticationMechanism;
import io.smallrye.common.annotation.Experimental;

/**
 * This class provides a way to create a basic authentication mechanism. The {@link HttpAuthenticationMechanism} created
 * with this class can be registered using the {@link HttpSecurity#mechanism(HttpAuthenticationMechanism)} method.
 *
 * REFERENCE ONLY: This class is a copy of io.quarkus.vertx.http.security.Basic.
 * Kept temporarily as a reference for understanding Quarkus architecture.
 * Application-level authentication - WildFly uses Elytron for security.
 *
 * TODO: Delete
 *
 * @author Flavia Rainone
 */
@Experimental("This API is currently experimental and might get changed")
public interface Basic {

    /**
     * Creates a new basic authentication mechanism.
     *
     * @return HttpAuthenticationMechanism
     */
    static HttpAuthenticationMechanism create() {
        return realm(null);
    }

    /**
     * Creates a new basic authentication mechanism with given authentication realm.
     *
     * @param authenticationRealm {@link AuthRuntimeConfig#realm()}
     * @return HttpAuthenticationMechanism
     */
    static HttpAuthenticationMechanism realm(String authenticationRealm) {
        return new BasicAuthenticationMechanism(authenticationRealm, true);
    }

    /**
     * Creates a new basic authentication mechanism with given {@link HttpAuthenticationMechanism#getPriority()}.
     *
     * @param priority {@link AuthRuntimeConfig#basicPriority()}
     * @return HttpAuthenticationMechanism
     */
    static HttpAuthenticationMechanism priority(int priority) {
        return new BasicAuthenticationMechanism(null, true, priority);
    }

}
