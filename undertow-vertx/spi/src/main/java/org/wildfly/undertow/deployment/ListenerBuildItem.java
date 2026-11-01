/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.undertow.deployment;


public final class ListenerBuildItem {

    private final String listenerClass;

    public ListenerBuildItem(String listenerClass) {
        this.listenerClass = listenerClass;
    }

    public String getListenerClass() {
        return listenerClass;
    }

}