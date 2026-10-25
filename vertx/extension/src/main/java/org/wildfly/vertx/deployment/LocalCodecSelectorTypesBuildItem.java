/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.deployment;

import java.util.Set;

/**
 * Carries all types for which the LocalEventBusCodec should be selected automatically.
 *
 * REFERENCE ONLY: This class is a copy of io.quarkus.vertx.deployment.LocalCodecSelectorTypesBuildItem.
 * Kept temporarily as a reference for understanding Quarkus architecture.
 * Event bus features are not part of WildFly HTTP server infrastructure.
 *
 * TODO: Delete
 *
 * @author Flavia Rainone
 */
public final class LocalCodecSelectorTypesBuildItem {

    private final Set<String> types;

    public LocalCodecSelectorTypesBuildItem(Set<String> types) {
        this.types = types;
    }

    public Set<String> getTypes() {
        return types;
    }

}
