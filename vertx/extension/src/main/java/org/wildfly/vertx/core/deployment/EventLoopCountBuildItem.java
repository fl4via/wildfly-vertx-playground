/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.core.deployment;

import java.util.function.Supplier;

/**
 * Holds the number of event loops that have been configured/calculated.
 *
 * REFERENCE ONLY: This class is a copy of io.quarkus.vertx.core.deployment.EventLoopCountBuildItem.
 * Kept temporarily as a reference for understanding Quarkus architecture.
 * Quarkus BuildItems are replaced by WildFly MSC Services at runtime.
 *
 * TODO: Delete
 *
 * @author Flavia Rainone
 */
public final class EventLoopCountBuildItem {

    private final Supplier<Integer> eventLoopCount;

    public EventLoopCountBuildItem(Supplier<Integer> eventLoopCount) {
        this.eventLoopCount = eventLoopCount;
    }

    public Supplier<Integer> getEventLoopCount() {
        return eventLoopCount;
    }
}
