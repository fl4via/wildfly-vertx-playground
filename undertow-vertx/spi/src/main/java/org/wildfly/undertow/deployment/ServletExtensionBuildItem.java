/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.undertow.deployment;

import io.undertow.servlet.ServletExtension;

public final class ServletExtensionBuildItem {

    private final ServletExtension value;

    public ServletExtensionBuildItem(ServletExtension value) {
        this.value = value;
    }

    public ServletExtension getValue() {
        return value;
    }
}