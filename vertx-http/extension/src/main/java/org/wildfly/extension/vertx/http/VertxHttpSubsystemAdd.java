/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.extension.vertx.http;

import org.jboss.as.controller.AbstractBoottimeAddStepHandler;
import org.jboss.as.controller.OperationContext;
import org.jboss.as.controller.OperationFailedException;
import org.jboss.dmr.ModelNode;
import org.jboss.logging.Logger;
import org.jboss.msc.service.ServiceController;
import org.jboss.msc.service.ServiceName;

/**
 * Boot-time add operation handler for the Vert.x HTTP subsystem.
 *
 * <p>Reads the subsystem configuration from the management model and:
 * <ul>
 *   <li>Creates a {@link VertxHttpConfiguration} from the parsed attributes</li>
 *   <li>Installs the {@link HttpServerService} MSC service</li>
 *   <li>Adds DeploymentUnitProcessors to the deployment chain (future)</li>
 * </ul>
 *
 * @author Flavia Rainone
 */
public class VertxHttpSubsystemAdd extends AbstractBoottimeAddStepHandler {

    public static final VertxHttpSubsystemAdd INSTANCE = new VertxHttpSubsystemAdd();

    private static final Logger log = Logger.getLogger(VertxHttpSubsystemAdd.class);

    private VertxHttpSubsystemAdd() {
        super(VertxHttpSubsystemDefinition.ATTRIBUTES);
    }

    @Override
    protected void performBoottime(OperationContext context, ModelNode operation, ModelNode model)
            throws OperationFailedException {

        log.info("Activating Vert.x HTTP Subsystem");

        // Parse configuration from model
        VertxHttpConfiguration config = parseConfiguration(context, model);

        // Install the shared Vert.x Router service (owns the Router used by the HTTP server
        // and by deployment bridges such as undertow-vertx)
        installRouterService(context);

        // Install HTTP Server Service
        installHttpServerService(context, config);

        // Add DeploymentUnitProcessors (future implementation)
        // context.addStep(new AbstractDeploymentChainStep() {
        //     @Override
        //     protected void execute(DeploymentProcessorTarget processorTarget) {
        //         // TODO: Add HTTP-specific DeploymentUnitProcessors
        //         // processorTarget.addDeploymentProcessor(
        //         //     VertxHttpExtension.SUBSYSTEM_NAME,
        //         //     Phase.POST_MODULE,
        //         //     Phase.POST_MODULE_VERTX_HTTP,
        //         //     new VertxHttpDependencyProcessor());
        //     }
        // }, OperationContext.Stage.RUNTIME);

        log.info("Vert.x HTTP Subsystem activated");
    }

    private VertxHttpConfiguration parseConfiguration(OperationContext context, ModelNode model)
            throws OperationFailedException {

        // HTTP Server Configuration
        int port = VertxHttpSubsystemDefinition.PORT.resolveModelAttribute(context, model).asInt();
        String host = VertxHttpSubsystemDefinition.HOST.resolveModelAttribute(context, model).asString();
        Integer testPort = null;
        ModelNode testPortNode = VertxHttpSubsystemDefinition.TEST_PORT.resolveModelAttribute(context, model);
        if (testPortNode.isDefined()) {
            testPort = testPortNode.asInt();
        }

        // SSL/TLS Configuration
        int sslPort = VertxHttpSubsystemDefinition.SSL_PORT.resolveModelAttribute(context, model).asInt();
        boolean sslEnabled = VertxHttpSubsystemDefinition.SSL_ENABLED.resolveModelAttribute(context, model).asBoolean();

        // Request Handling
        long bodyMaxSize = VertxHttpSubsystemDefinition.BODY_MAX_SIZE.resolveModelAttribute(context, model).asLong();
        Long readTimeout = null;
        ModelNode readTimeoutNode = VertxHttpSubsystemDefinition.READ_TIMEOUT.resolveModelAttribute(context, model);
        if (readTimeoutNode.isDefined()) {
            readTimeout = readTimeoutNode.asLong();
        }

        // Compression
        boolean enableCompression = VertxHttpSubsystemDefinition.ENABLE_COMPRESSION.resolveModelAttribute(context, model).asBoolean();
        int compressionLevel = VertxHttpSubsystemDefinition.COMPRESSION_LEVEL.resolveModelAttribute(context, model).asInt();

        // Proxy Configuration
        boolean proxyEnableForwarded = VertxHttpSubsystemDefinition.PROXY_ENABLE_FORWARDED.resolveModelAttribute(context, model).asBoolean();
        boolean proxyAllowXForwarded = VertxHttpSubsystemDefinition.PROXY_ALLOW_X_FORWARDED.resolveModelAttribute(context, model).asBoolean();

        // CORS Configuration
        boolean corsEnabled = VertxHttpSubsystemDefinition.CORS_ENABLED.resolveModelAttribute(context, model).asBoolean();

        return new VertxHttpConfiguration(
                port, host, testPort,
                sslPort, sslEnabled,
                bodyMaxSize, readTimeout,
                enableCompression, compressionLevel,
                proxyEnableForwarded, proxyAllowXForwarded,
                corsEnabled
        );
    }

    private void installRouterService(OperationContext context) {
        // Add dependency on VertxService
        ServiceName vertxServiceName = ServiceName.of("wildfly", "vertx", "core");

        VertxRouterService service = new VertxRouterService();

        org.jboss.msc.service.ServiceBuilder<?> builder =
                context.getServiceTarget().addService(VertxRouterService.ROUTER_SERVICE_NAME, service);

        java.util.function.Supplier<io.vertx.core.Vertx> vertxSupplier = builder.requires(vertxServiceName);
        service.setVertxSupplier(vertxSupplier);

        builder.setInitialMode(ServiceController.Mode.ACTIVE);
        builder.install();
    }

    private void installHttpServerService(OperationContext context, VertxHttpConfiguration config) {
        ServiceName serviceName = HttpServerService.SERVICE_NAME;

        // Add dependency on VertxService
        // Use the actual service name from VertxService.SERVICE_NAME
        ServiceName vertxServiceName = ServiceName.of("wildfly", "vertx", "core");

        HttpServerService service = new HttpServerService(config);

        // Use ServiceBuilder to properly inject the Vertx dependency via Supplier
        org.jboss.msc.service.ServiceBuilder<?> builder = context.getServiceTarget().addService(serviceName, service);

        // requires() returns a Supplier that will block until the dependency is UP
        java.util.function.Supplier<io.vertx.core.Vertx> vertxSupplier = builder.requires(vertxServiceName);
        // Depend on the shared router service so the Router is created before the server binds it
        java.util.function.Supplier<io.vertx.ext.web.Router> routerSupplier =
                builder.requires(VertxRouterService.ROUTER_SERVICE_NAME);

        // Inject the suppliers into the service
        service.setVertxSupplier(vertxSupplier);
        service.setRouterSupplier(routerSupplier);

        builder.setInitialMode(ServiceController.Mode.ACTIVE);
        builder.install();
    }
}
