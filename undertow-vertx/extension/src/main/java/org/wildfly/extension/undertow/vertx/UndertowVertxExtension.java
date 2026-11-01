/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.extension.undertow.vertx;

import org.jboss.as.controller.Extension;
import org.jboss.as.controller.ExtensionContext;
import org.jboss.as.controller.ModelVersion;
import org.jboss.as.controller.PathElement;
import org.jboss.as.controller.SubsystemRegistration;
import org.jboss.as.controller.descriptions.StandardResourceDescriptionResolver;
import org.jboss.as.controller.parsing.ExtensionParsingContext;

/**
 * WildFly Extension for the undertow-vertx servlet bridge subsystem.
 *
 * <p>Registers the {@code undertow-vertx} subsystem, which deploys Jakarta Servlet applications onto
 * the Vert.x HTTP transport provided by the {@code vertx-http} subsystem (the "Undertow 3" vision:
 * servlet deployments served on Vert.x/Netty instead of XNIO). The subsystem itself is a thin shell:
 * its real work is done per deployment by the {@code ServletDeploymentProcessor} it adds to the
 * deployment chain, which boots a servlet container deployment and mounts it on the shared Vert.x
 * router.
 *
 * <p><strong>POC Notes:</strong> Modeled on the sibling {@code vertx-http} extension. The subsystem
 * currently exposes no configuration attributes; servlet runtime configuration (buffer sizes,
 * timeouts, context paths) is a future enhancement, replacing the Quarkus {@code ServletConfig} /
 * {@code ServletRuntimeConfig} SmallRye mappings.
 *
 * @author Flavia Rainone
 */
public class UndertowVertxExtension implements Extension {

    /**
     * The name of the subsystem within the model.
     */
    public static final String SUBSYSTEM_NAME = "undertow-vertx";

    /**
     * The namespace of the undertow-vertx subsystem.
     */
    public static final String NAMESPACE = "urn:wildfly:undertow-vertx:1.0";

    private static final String RESOURCE_NAME = UndertowVertxExtension.class.getPackage().getName() + ".LocalDescriptions";

    static final PathElement SUBSYSTEM_PATH = PathElement.pathElement("subsystem", SUBSYSTEM_NAME);

    private static final ModelVersion CURRENT_MODEL_VERSION = ModelVersion.create(1, 0, 0);

    static StandardResourceDescriptionResolver getResourceDescriptionResolver() {
        return new StandardResourceDescriptionResolver(SUBSYSTEM_NAME, RESOURCE_NAME,
                UndertowVertxExtension.class.getClassLoader(), true, false);
    }

    @Override
    public void initialize(ExtensionContext context) {
        final SubsystemRegistration subsystem = context.registerSubsystem(
                SUBSYSTEM_NAME,
                CURRENT_MODEL_VERSION);

        subsystem.registerSubsystemModel(UndertowVertxSubsystemDefinition.INSTANCE);
        subsystem.registerXMLElementWriter(UndertowVertxSubsystemParser.INSTANCE);
    }

    @Override
    public void initializeParsers(ExtensionParsingContext context) {
        context.setSubsystemXmlMapping(SUBSYSTEM_NAME, NAMESPACE, UndertowVertxSubsystemParser.INSTANCE);
    }
}
