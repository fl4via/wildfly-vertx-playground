/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.deployment.spi;

import java.util.function.BiConsumer;

import org.jboss.jandex.MethodInfo;

/**
 * REFERENCE ONLY
 *
 * This class is from Quarkus VertX and provides event consumer invoker customization.
 * Kept as reference for understanding Quarkus architecture.
 * <p>
 * This entire deployment-spi module is excluded from Maven build because WildFly uses
 * DeploymentUnit attachments instead of the Quarkus BuildItem pattern.
 *
 * @author Flavia Rainone
 */
public final class EventConsumerInvokerCustomizerBuildItem {
    // Generic customizer that takes MethodInfo and a builder object (type erased for now)
    private final BiConsumer<MethodInfo, Object> invokerCustomizer;

    public EventConsumerInvokerCustomizerBuildItem(BiConsumer<MethodInfo, Object> invokerCustomizer) {
        this.invokerCustomizer = invokerCustomizer;
    }

    public BiConsumer<MethodInfo, Object> getInvokerCustomizer() {
        return invokerCustomizer;
    }
}
