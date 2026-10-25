/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.deployment.spi;

import java.util.function.Consumer;

import io.vertx.core.VertxOptions;

/**
 * REFERENCE ONLY
 *
 * This class is from Quarkus VertX and provides VertxOptions customization for build-time configuration.
 * Kept as reference for understanding Quarkus architecture.
 * <p>
 * This entire deployment-spi module is excluded from Maven build because WildFly uses
 * DeploymentUnit attachments instead of the Quarkus BuildItem pattern.
 *
 * @author Flavia Rainone
 */
public final class VertxOptionsConsumerBuildItem implements Comparable<VertxOptionsConsumerBuildItem> {
    private final Consumer<VertxOptions> consumer;
    private final int priority;
    private final String orderKey;

    /**
     * @param optionsConsumer the consumer to apply to VertxOptions
     * @param priority consumers are called from lowest to highest priority
     * @param orderKey a stable key used to order consumers with the same priority
     */
    public VertxOptionsConsumerBuildItem(Consumer<VertxOptions> consumer, int priority, String orderKey) {
        if (orderKey == null || orderKey.isEmpty()) {
            throw new IllegalArgumentException("orderKey must be present and not empty");
        }
        this.consumer = consumer;
        this.priority = priority;
        this.orderKey = orderKey;
    }

    public Consumer<VertxOptions> getConsumer() {
        return consumer;
    }

    @Override
    public int compareTo(VertxOptionsConsumerBuildItem o) {
        if (this == o) {
            return 0;
        }
        int result = Integer.compare(this.priority, o.priority);
        if (result != 0) {
            return result;
        }
        result = this.orderKey.compareTo(o.orderKey);

        if (result == 0) {
            throw new IllegalStateException(
                    "Two VertxOptionsConsumerBuildItem instances have the same priority and orderKey, which is not allowed. "
                            + "First instance: [priority: " + this.priority + ", orderKey: " + this.orderKey + "], "
                            + "second instance: [priority: " + o.priority + ", orderKey: " + o.orderKey + "]");
        }
        return result;
    }
}
