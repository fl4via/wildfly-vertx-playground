/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.undertow.deployment;


/**
 * A generated static resource that will be served by the web container
 *
 * This is automatically registered in native mode
 */
public final class GeneratedWebResourceBuildItem {
    final String name;
    final byte[] classData;

    public GeneratedWebResourceBuildItem(String name, byte[] classData) {
        this.name = name;
        this.classData = classData;
    }

    public String getName() {
        return name;
    }

    public byte[] getClassData() {
        return classData;
    }
}