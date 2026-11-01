/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.extension.vertx;

import org.jboss.as.controller.AttributeDefinition;
import org.jboss.as.controller.PersistentResourceDefinition;
import org.jboss.as.controller.ReloadRequiredRemoveStepHandler;
import org.jboss.as.controller.SimpleAttributeDefinition;
import org.jboss.as.controller.SimpleAttributeDefinitionBuilder;
import org.jboss.as.controller.capability.RuntimeCapability;
import org.jboss.as.controller.operations.validation.IntRangeValidator;
import org.jboss.dmr.ModelNode;
import org.jboss.dmr.ModelType;

import java.util.Arrays;
import java.util.Collection;

/**
 * Defines the vertx subsystem resource and its attributes.
 *
 * @author Flavia Rainone
 */
public class VertxSubsystemDefinition extends PersistentResourceDefinition {

    static final RuntimeCapability<Void> VERTX_CORE_CAPABILITY =
            RuntimeCapability.Builder.of("org.wildfly.vertx.core", Void.class)
                    .build();

    static final SimpleAttributeDefinition PREFER_NATIVE_TRANSPORT =
            new SimpleAttributeDefinitionBuilder("prefer-native-transport", ModelType.BOOLEAN)
                    .setDefaultValue(ModelNode.FALSE)
                    .setRequired(false)
                    .setAllowExpression(true)
                    .setRestartAllServices()
                    .build();

    static final SimpleAttributeDefinition EVENT_LOOPS_POOL_SIZE =
            new SimpleAttributeDefinitionBuilder("event-loops-pool-size", ModelType.INT)
                    .setDefaultValue(new ModelNode(0)) // 0 means auto-detect
                    .setRequired(false)
                    .setAllowExpression(true)
                    .setValidator(new IntRangeValidator(0, Integer.MAX_VALUE, true, true))
                    .setRestartAllServices()
                    .build();

    static final SimpleAttributeDefinition WORKER_POOL_SIZE =
            new SimpleAttributeDefinitionBuilder("worker-pool-size", ModelType.INT)
                    .setDefaultValue(new ModelNode(20))
                    .setRequired(false)
                    .setAllowExpression(true)
                    .setValidator(new IntRangeValidator(1, Integer.MAX_VALUE, true, true))
                    .setRestartAllServices()
                    .build();

    static final SimpleAttributeDefinition INTERNAL_BLOCKING_POOL_SIZE =
            new SimpleAttributeDefinitionBuilder("internal-blocking-pool-size", ModelType.INT)
                    .setDefaultValue(new ModelNode(20))
                    .setRequired(false)
                    .setAllowExpression(true)
                    .setValidator(new IntRangeValidator(1, Integer.MAX_VALUE, true, true))
                    .setRestartAllServices()
                    .build();

    static final SimpleAttributeDefinition CLUSTER_MODE =
            new SimpleAttributeDefinitionBuilder("cluster-mode", ModelType.BOOLEAN)
                    .setDefaultValue(ModelNode.FALSE)
                    .setRequired(false)
                    .setAllowExpression(true)
                    .setRestartAllServices()
                    .build();

    static final SimpleAttributeDefinition CLUSTER_HOST =
            new SimpleAttributeDefinitionBuilder("cluster-host", ModelType.STRING)
                    .setRequired(false)
                    .setAllowExpression(true)
                    .setRestartAllServices()
                    .build();

    static final SimpleAttributeDefinition CLUSTER_PORT =
            new SimpleAttributeDefinitionBuilder("cluster-port", ModelType.INT)
                    .setRequired(false)
                    .setAllowExpression(true)
                    .setValidator(new IntRangeValidator(1, 65535, true, true))
                    .setRestartAllServices()
                    .build();

    static final AttributeDefinition[] ATTRIBUTES = {
            PREFER_NATIVE_TRANSPORT,
            EVENT_LOOPS_POOL_SIZE,
            WORKER_POOL_SIZE,
            INTERNAL_BLOCKING_POOL_SIZE,
            CLUSTER_MODE,
            CLUSTER_HOST,
            CLUSTER_PORT
    };

    public static final VertxSubsystemDefinition INSTANCE = new VertxSubsystemDefinition();

    private VertxSubsystemDefinition() {
        super(new Parameters(
                VertxExtension.SUBSYSTEM_PATH,
                VertxExtension.getResourceDescriptionResolver())
                .setAddHandler(VertxSubsystemAdd.INSTANCE)
                .setRemoveHandler(ReloadRequiredRemoveStepHandler.INSTANCE)
                .setCapabilities(VERTX_CORE_CAPABILITY)
        );
    }

    @Override
    public Collection<AttributeDefinition> getAttributes() {
        return Arrays.asList(ATTRIBUTES);
    }
}
