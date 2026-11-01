/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.undertow.deployment;


public final class ServletContextPathBuildItem {

    private final String servletContextPath;

    public ServletContextPathBuildItem(String servletContextPath) {
        this.servletContextPath = servletContextPath;
    }

    public String getServletContextPath() {
        return servletContextPath;
    }
}