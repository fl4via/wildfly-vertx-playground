/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.extension.vertx;

import org.jboss.as.controller.AbstractBoottimeAddStepHandler;
import org.jboss.as.controller.OperationContext;
import org.jboss.as.controller.OperationFailedException;
import org.jboss.as.server.AbstractDeploymentChainStep;
import org.jboss.as.server.DeploymentProcessorTarget;
import org.jboss.dmr.ModelNode;
import org.jboss.logging.Logger;
import org.jboss.msc.service.ServiceController;

/**
 * Handler for adding the vertx subsystem.
 *
 * @author Flavia Rainone
 */
public class VertxSubsystemAdd extends AbstractBoottimeAddStepHandler {

    public static final VertxSubsystemAdd INSTANCE = new VertxSubsystemAdd();

    private static final Logger log = Logger.getLogger(VertxSubsystemAdd.class);

    private VertxSubsystemAdd() {
        super(VertxSubsystemDefinition.INSTANCE.getAttributes());
    }

    @Override
    protected void performBoottime(OperationContext context, ModelNode operation, ModelNode model)
            throws OperationFailedException {

        log.info("Activating VertX subsystem");

        // Read configuration from the model
        boolean preferNativeTransport = VertxSubsystemDefinition.PREFER_NATIVE_TRANSPORT.resolveModelAttribute(context, model).asBoolean();
        int eventLoopPoolSize = VertxSubsystemDefinition.EVENT_LOOPS_POOL_SIZE.resolveModelAttribute(context, model).asInt();
        int workerPoolSize = VertxSubsystemDefinition.WORKER_POOL_SIZE.resolveModelAttribute(context, model).asInt();
        int internalBlockingPoolSize = VertxSubsystemDefinition.INTERNAL_BLOCKING_POOL_SIZE.resolveModelAttribute(context, model).asInt();
        boolean clusterMode = VertxSubsystemDefinition.CLUSTER_MODE.resolveModelAttribute(context, model).asBoolean();

        ModelNode clusterHostNode = VertxSubsystemDefinition.CLUSTER_HOST.resolveModelAttribute(context, model);
        String clusterHost = clusterHostNode.isDefined() ? clusterHostNode.asString() : null;

        ModelNode clusterPortNode = VertxSubsystemDefinition.CLUSTER_PORT.resolveModelAttribute(context, model);
        Integer clusterPort = clusterPortNode.isDefined() ? clusterPortNode.asInt() : null;

        // Install the VertX core service
        VertxConfiguration config = new VertxConfiguration(
                preferNativeTransport,
                eventLoopPoolSize,
                workerPoolSize,
                internalBlockingPoolSize,
                clusterMode,
                clusterHost,
                clusterPort
        );

        VertxService vertxService = new VertxService(config);
        context.getServiceTarget()
                .addService(VertxService.SERVICE_NAME, vertxService)
                .setInitialMode(ServiceController.Mode.ACTIVE)
                .install();

        // Add deployment processors
        context.addStep(new AbstractDeploymentChainStep() {
            @Override
            protected void execute(DeploymentProcessorTarget processorTarget) {
                // TODO Add deployment unit processors in the next task:
                // processorTarget.addDeploymentProcessor(
                //     VertxExtension.SUBSYSTEM_NAME,
                //     Phase.DEPENDENCIES,
                //     priority,
                //     new VertxDependencyProcessor()
                // );
                log.debug("VertX deployment processors registered");
            }
        }, OperationContext.Stage.RUNTIME);

        log.info("VertX subsystem activated successfully");
    }
}
