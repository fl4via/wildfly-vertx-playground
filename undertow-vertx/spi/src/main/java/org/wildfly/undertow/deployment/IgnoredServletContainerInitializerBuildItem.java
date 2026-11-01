/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.undertow.deployment;


public final class IgnoredServletContainerInitializerBuildItem {

    final String sciClass;

    public IgnoredServletContainerInitializerBuildItem(String sciClass) {
        this.sciClass = sciClass;
    }

    public String getSciClass() {
        return sciClass;
    }
}