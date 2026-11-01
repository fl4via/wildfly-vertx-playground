/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.extension.vertx.http;

import org.jboss.as.controller.AttributeDefinition;
import org.jboss.as.controller.PersistentResourceDefinition;
import org.jboss.as.controller.ReloadRequiredRemoveStepHandler;
import org.jboss.as.controller.ReloadRequiredWriteAttributeHandler;
import org.jboss.as.controller.SimpleAttributeDefinition;
import org.jboss.as.controller.SimpleAttributeDefinitionBuilder;
import org.jboss.as.controller.SimpleResourceDefinition;
import org.jboss.as.controller.capability.RuntimeCapability;
import org.jboss.as.controller.registry.ManagementResourceRegistration;
import org.jboss.dmr.ModelNode;
import org.jboss.dmr.ModelType;

import java.util.Collection;
import java.util.List;

/**
 * Resource definition for the Vert.x HTTP subsystem.
 *
 * <p>Defines the management model for the HTTP server including attributes for:
 * <ul>
 *   <li>HTTP port and host configuration</li>
 *   <li>HTTPS/SSL configuration</li>
 *   <li>Request handling parameters</li>
 *   <li>Compression settings</li>
 * </ul>
 *
 * @author Flavia Rainone
 */
public class VertxHttpSubsystemDefinition extends PersistentResourceDefinition {

    /**
     * Capability representing the Vert.x HTTP server.
     */
    static final RuntimeCapability<Void> VERTX_HTTP_CAPABILITY =
            RuntimeCapability.Builder.of("org.wildfly.vertx.http", Void.class)
                    .addRequirements("org.wildfly.vertx.core")
                    .build();

    // HTTP Server Configuration
    static final SimpleAttributeDefinition PORT =
            new SimpleAttributeDefinitionBuilder("port", ModelType.INT)
                    .setDefaultValue(new ModelNode(8081))  // Alternative HTTP port, not 8080 (Undertow conflict)
                    .setRequired(false)
                    .setAllowExpression(true)
                    .setRestartAllServices()
                    .build();

    static final SimpleAttributeDefinition HOST =
            new SimpleAttributeDefinitionBuilder("host", ModelType.STRING)
                    .setDefaultValue(new ModelNode("0.0.0.0"))
                    .setRequired(false)
                    .setAllowExpression(true)
                    .setRestartAllServices()
                    .build();

    static final SimpleAttributeDefinition TEST_PORT =
            new SimpleAttributeDefinitionBuilder("test-port", ModelType.INT)
                    .setRequired(false)
                    .setAllowExpression(true)
                    .setRestartAllServices()
                    .build();

    // SSL/TLS Configuration
    static final SimpleAttributeDefinition SSL_PORT =
            new SimpleAttributeDefinitionBuilder("ssl-port", ModelType.INT)
                    .setDefaultValue(new ModelNode(8443))
                    .setRequired(false)
                    .setAllowExpression(true)
                    .setRestartAllServices()
                    .build();

    static final SimpleAttributeDefinition SSL_ENABLED =
            new SimpleAttributeDefinitionBuilder("ssl-enabled", ModelType.BOOLEAN)
                    .setDefaultValue(ModelNode.FALSE)
                    .setRequired(false)
                    .setAllowExpression(true)
                    .setRestartAllServices()
                    .build();

    // Request Handling
    static final SimpleAttributeDefinition BODY_MAX_SIZE =
            new SimpleAttributeDefinitionBuilder("body-max-size", ModelType.LONG)
                    .setDefaultValue(new ModelNode(10485760L))  // 10MB default
                    .setRequired(false)
                    .setAllowExpression(true)
                    .setRestartAllServices()
                    .build();

    static final SimpleAttributeDefinition READ_TIMEOUT =
            new SimpleAttributeDefinitionBuilder("read-timeout", ModelType.LONG)
                    .setRequired(false)
                    .setAllowExpression(true)
                    .setRestartAllServices()
                    .build();

    // Compression
    static final SimpleAttributeDefinition ENABLE_COMPRESSION =
            new SimpleAttributeDefinitionBuilder("enable-compression", ModelType.BOOLEAN)
                    .setDefaultValue(ModelNode.FALSE)
                    .setRequired(false)
                    .setAllowExpression(true)
                    .setRestartAllServices()
                    .build();

    static final SimpleAttributeDefinition COMPRESSION_LEVEL =
            new SimpleAttributeDefinitionBuilder("compression-level", ModelType.INT)
                    .setDefaultValue(new ModelNode(6))
                    .setRequired(false)
                    .setAllowExpression(true)
                    .setRestartAllServices()
                    .build();

    // Proxy Configuration
    static final SimpleAttributeDefinition PROXY_ENABLE_FORWARDED =
            new SimpleAttributeDefinitionBuilder("proxy-enable-forwarded", ModelType.BOOLEAN)
                    .setDefaultValue(ModelNode.FALSE)
                    .setRequired(false)
                    .setAllowExpression(true)
                    .setRestartAllServices()
                    .build();

    static final SimpleAttributeDefinition PROXY_ALLOW_X_FORWARDED =
            new SimpleAttributeDefinitionBuilder("proxy-allow-x-forwarded", ModelType.BOOLEAN)
                    .setDefaultValue(ModelNode.TRUE)
                    .setRequired(false)
                    .setAllowExpression(true)
                    .setRestartAllServices()
                    .build();

    // CORS Configuration
    static final SimpleAttributeDefinition CORS_ENABLED =
            new SimpleAttributeDefinitionBuilder("cors-enabled", ModelType.BOOLEAN)
                    .setDefaultValue(ModelNode.FALSE)
                    .setRequired(false)
                    .setAllowExpression(true)
                    .setRestartAllServices()
                    .build();

    // IMPORTANT: ATTRIBUTES must be defined BEFORE INSTANCE to avoid NPE in static initialization
    static final List<SimpleAttributeDefinition> ATTRIBUTES = List.of(
            PORT, HOST, TEST_PORT,
            SSL_PORT, SSL_ENABLED,
            BODY_MAX_SIZE, READ_TIMEOUT,
            ENABLE_COMPRESSION, COMPRESSION_LEVEL,
            PROXY_ENABLE_FORWARDED, PROXY_ALLOW_X_FORWARDED,
            CORS_ENABLED
    );

    public static final VertxHttpSubsystemDefinition INSTANCE = new VertxHttpSubsystemDefinition();

    private VertxHttpSubsystemDefinition() {
        super(new SimpleResourceDefinition.Parameters(
                VertxHttpExtension.SUBSYSTEM_PATH,
                VertxHttpExtension.getResourceDescriptionResolver())
                .setAddHandler(VertxHttpSubsystemAdd.INSTANCE)
                .setRemoveHandler(ReloadRequiredRemoveStepHandler.INSTANCE)
                .setCapabilities(VERTX_HTTP_CAPABILITY)
        );
    }

    @Override
    public Collection<AttributeDefinition> getAttributes() {
        return List.copyOf(ATTRIBUTES);
    }

    @Override
    public void registerAttributes(ManagementResourceRegistration resourceRegistration) {
        for (AttributeDefinition attr : ATTRIBUTES) {
            resourceRegistration.registerReadWriteAttribute(attr, null, new ReloadRequiredWriteAttributeHandler(attr));
        }
    }
}
