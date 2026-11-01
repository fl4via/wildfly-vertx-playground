/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.extension.undertow.vertx;

import java.util.Collections;

import org.jboss.as.controller.AttributeDefinition;
import org.jboss.as.controller.PersistentResourceDefinition;
import org.jboss.as.controller.ReloadRequiredRemoveStepHandler;
import org.jboss.as.controller.SimpleResourceDefinition;
import org.jboss.as.controller.capability.RuntimeCapability;

import java.util.Collection;

/**
 * Resource definition for the undertow-vertx servlet bridge subsystem.
 *
 * <p>The subsystem carries no configuration attributes in this POC; it exists so its add handler can
 * register the deployment processor that boots servlet deployments onto the Vert.x transport. It
 * requires the {@code org.wildfly.vertx.http} capability (the shared Vert.x router / HTTP server) at
 * runtime.
 *
 * <p><strong>POC Notes:</strong> Modeled on {@code VertxHttpSubsystemDefinition}. Servlet runtime
 * configuration attributes are a future enhancement.
 *
 * @author Flavia Rainone
 */
public class UndertowVertxSubsystemDefinition extends PersistentResourceDefinition {

    /**
     * Capability representing the undertow-vertx servlet bridge; requires the Vert.x HTTP server.
     */
    static final RuntimeCapability<Void> UNDERTOW_VERTX_CAPABILITY =
            RuntimeCapability.Builder.of("org.wildfly.undertow.vertx", Void.class)
                    .addRequirements("org.wildfly.vertx.http")
                    .build();

    public static final UndertowVertxSubsystemDefinition INSTANCE = new UndertowVertxSubsystemDefinition();

    private UndertowVertxSubsystemDefinition() {
        super(new SimpleResourceDefinition.Parameters(
                UndertowVertxExtension.SUBSYSTEM_PATH,
                UndertowVertxExtension.getResourceDescriptionResolver())
                .setAddHandler(UndertowVertxSubsystemAdd.INSTANCE)
                .setRemoveHandler(ReloadRequiredRemoveStepHandler.INSTANCE)
                .setCapabilities(UNDERTOW_VERTX_CAPABILITY)
        );
    }

    @Override
    public Collection<AttributeDefinition> getAttributes() {
        return Collections.emptyList();
    }
}
