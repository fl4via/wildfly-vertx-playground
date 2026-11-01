/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.undertow.runtime;

import io.undertow.httpcore.StatusCodes;
import io.undertow.security.api.AuthenticationMechanism;
import io.undertow.security.api.SecurityContext;
import io.undertow.server.HttpServerExchange;

/**
 * No-op authentication mechanism for the unauthenticated POC.
 *
 * <p>Undertow's servlet security handler chain always runs, even when a deployment defines no security
 * constraints. If the deployment registers no authentication mechanism and no login config, that chain
 * does not terminate cleanly and the request is abandoned (no servlet dispatch, no response). Quarkus
 * avoids this by registering its own mechanism plus a {@code LoginConfig}; this class is the
 * security-free equivalent: it never authenticates (so for unconstrained resources the chain proceeds
 * straight to the servlet) and, on the unreachable challenge path, simply returns {@code 401}.
 *
 * <p><strong>POC Notes:</strong> Real authentication (Elytron integration) is a future enhancement;
 * see the {@code UNDERTOW-VERTX} conversion backlog. This mirrors the role of Quarkus's
 * {@code QuarkusAuthMechanism} without any Quarkus/CDI/security dependency.
 *
 * @author Flavia Rainone
 */
public final class NoopAuthenticationMechanism implements AuthenticationMechanism {

    public static final NoopAuthenticationMechanism INSTANCE = new NoopAuthenticationMechanism();

    private NoopAuthenticationMechanism() {
    }

    @Override
    public AuthenticationMechanismOutcome authenticate(HttpServerExchange exchange, SecurityContext securityContext) {
        return AuthenticationMechanismOutcome.NOT_ATTEMPTED;
    }

    @Override
    public ChallengeResult sendChallenge(HttpServerExchange exchange, SecurityContext securityContext) {
        exchange.setStatusCode(StatusCodes.UNAUTHORIZED);
        exchange.endExchange();
        return new ChallengeResult(true, exchange.getStatusCode());
    }
}
