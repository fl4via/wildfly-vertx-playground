/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.undertow.deployment;

import io.undertow.servlet.api.DeploymentManager;

public final class ServletDeploymentManagerBuildItem {

    private final DeploymentManager deploymentManager;

    public ServletDeploymentManagerBuildItem(DeploymentManager deploymentManager) {
        this.deploymentManager = deploymentManager;
    }

    public DeploymentManager getDeploymentManager() {
        return deploymentManager;
    }
}