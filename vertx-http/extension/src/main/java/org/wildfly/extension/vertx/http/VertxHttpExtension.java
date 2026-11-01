/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.extension.vertx.http;

import org.jboss.as.controller.Extension;
import org.jboss.as.controller.ExtensionContext;
import org.jboss.as.controller.ModelVersion;
import org.jboss.as.controller.PathElement;
import org.jboss.as.controller.SubsystemRegistration;
import org.jboss.as.controller.descriptions.StandardResourceDescriptionResolver;
import org.jboss.as.controller.parsing.ExtensionParsingContext;

/**
 * WildFly Extension for Vert.x HTTP subsystem.
 *
 * <p>Registers the vertx-http subsystem which provides HTTP server capabilities
 * using Vert.x. This subsystem depends on the core vertx subsystem and provides
 * HTTP/HTTPS server functionality on configurable ports.
 *
 * @author Flavia Rainone
 */
public class VertxHttpExtension implements Extension {

    /**
     * The name of the subsystem within the model.
     */
    public static final String SUBSYSTEM_NAME = "vertx-http";

    /**
     * The namespace of the vertx-http subsystem.
     */
    public static final String NAMESPACE = "urn:wildfly:vertx-http:1.0";

    private static final String RESOURCE_NAME = VertxHttpExtension.class.getPackage().getName() + ".LocalDescriptions";

    static final PathElement SUBSYSTEM_PATH = PathElement.pathElement("subsystem", SUBSYSTEM_NAME);

    private static final ModelVersion CURRENT_MODEL_VERSION = ModelVersion.create(1, 0, 0);

    static StandardResourceDescriptionResolver getResourceDescriptionResolver() {
        return new StandardResourceDescriptionResolver(SUBSYSTEM_NAME, RESOURCE_NAME,
                VertxHttpExtension.class.getClassLoader(), true, false);
    }

    @Override
    public void initialize(ExtensionContext context) {
        final SubsystemRegistration subsystem = context.registerSubsystem(
                SUBSYSTEM_NAME,
                CURRENT_MODEL_VERSION);

        subsystem.registerSubsystemModel(VertxHttpSubsystemDefinition.INSTANCE);
        subsystem.registerXMLElementWriter(VertxHttpSubsystemParser.INSTANCE);
    }

    @Override
    public void initializeParsers(ExtensionParsingContext context) {
        context.setSubsystemXmlMapping(SUBSYSTEM_NAME, NAMESPACE, VertxHttpSubsystemParser.INSTANCE);
    }
}
