/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.undertow.runtime;

import jakarta.servlet.ServletException;

import io.undertow.servlet.api.DeploymentManager;
import io.vertx.core.Handler;
import io.vertx.ext.web.RoutingContext;
import org.jboss.logging.Logger;

/**
 * Handle to a booted servlet-on-Vert.x deployment.
 *
 * <p>Bundles the live {@link DeploymentManager} (the running servlet container deployment) with the
 * {@link Handler Vert.x request handler} that bridges incoming {@link RoutingContext} events into
 * the Undertow-on-Vert.x exchange pipeline. The WildFly MSC service mounts {@link #handler()} on the
 * shared Vert.x router while the deployment is up, and calls {@link #stop()} to tear the deployment
 * down when the service stops.
 *
 * <p><strong>POC Notes:</strong> Produced by {@link ServletDeploymentBootstrap}. In Quarkus the
 * equivalent state lived as static fields on {@code UndertowDeploymentRecorder}; here it is an
 * explicit per-deployment handle so multiple deployments can coexist.
 *
 * @author Flavia Rainone
 */
public final class ServletDeployment {

    private static final Logger log = Logger.getLogger(ServletDeployment.class);

    private final DeploymentManager deploymentManager;
    private final Handler<RoutingContext> handler;

    ServletDeployment(DeploymentManager deploymentManager, Handler<RoutingContext> handler) {
        this.deploymentManager = deploymentManager;
        this.handler = handler;
    }

    /**
     * @return the Vert.x request handler that dispatches requests into this servlet deployment
     */
    public Handler<RoutingContext> handler() {
        return handler;
    }

    /**
     * @return the underlying servlet container deployment manager
     */
    public DeploymentManager deploymentManager() {
        return deploymentManager;
    }

    /**
     * Stops and undeploys the servlet container deployment. Errors are logged rather than propagated
     * so that shutdown of the owning MSC service always completes.
     */
    public void stop() {
        try {
            deploymentManager.stop();
        } catch (ServletException e) {
            log.error("Failed to stop servlet deployment", e);
        }
        deploymentManager.undeploy();
    }
}
