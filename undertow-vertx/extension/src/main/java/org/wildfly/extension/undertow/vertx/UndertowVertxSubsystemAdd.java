/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.extension.undertow.vertx;

import org.jboss.as.controller.AbstractBoottimeAddStepHandler;
import org.jboss.as.controller.OperationContext;
import org.jboss.as.controller.OperationFailedException;
import org.jboss.as.server.AbstractDeploymentChainStep;
import org.jboss.as.server.DeploymentProcessorTarget;
import org.jboss.as.server.deployment.Phase;
import org.jboss.dmr.ModelNode;
import org.jboss.logging.Logger;
import org.wildfly.extension.undertow.vertx.deployment.ServletDeploymentProcessor;

/**
 * Boot-time add operation handler for the undertow-vertx subsystem.
 *
 * <p>Registers the {@link ServletDeploymentProcessor} into the deployment chain. That processor is
 * what actually brings the subsystem to life: for each servlet deployment it boots a servlet
 * container deployment and mounts it on the shared Vert.x router. Unlike the {@code vertx} /
 * {@code vertx-http} subsystems (which stand up server-wide singletons from configuration and need no
 * deployment processing to function), a servlet bridge has nothing to do until a deployment arrives,
 * so the deployment processor is mandatory rather than an optional enhancement.
 *
 * <p><strong>POC Notes:</strong> The processor runs at {@link Phase#INSTALL}, after the module and
 * annotation index are available. Modeled on {@code VertxHttpSubsystemAdd}.
 *
 * @author Flavia Rainone
 */
public class UndertowVertxSubsystemAdd extends AbstractBoottimeAddStepHandler {

    public static final UndertowVertxSubsystemAdd INSTANCE = new UndertowVertxSubsystemAdd();

    private static final Logger log = Logger.getLogger(UndertowVertxSubsystemAdd.class);

    /**
     * Deployment-chain priority for the servlet deployment processor within {@link Phase#INSTALL}.
     */
    private static final int PRIORITY_SERVLET_DEPLOYMENT = 0x4000;

    private UndertowVertxSubsystemAdd() {
    }

    @Override
    protected void performBoottime(OperationContext context, ModelNode operation, ModelNode model)
            throws OperationFailedException {

        log.info("Activating Undertow-Vert.x Subsystem");

        context.addStep(new AbstractDeploymentChainStep() {
            @Override
            protected void execute(DeploymentProcessorTarget processorTarget) {
                processorTarget.addDeploymentProcessor(
                        UndertowVertxExtension.SUBSYSTEM_NAME,
                        Phase.INSTALL,
                        PRIORITY_SERVLET_DEPLOYMENT,
                        new ServletDeploymentProcessor());
            }
        }, OperationContext.Stage.RUNTIME);

        log.info("Undertow-Vert.x Subsystem activated");
    }
}
