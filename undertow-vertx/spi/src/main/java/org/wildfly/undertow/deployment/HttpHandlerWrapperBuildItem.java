/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.undertow.deployment;

import io.undertow.server.HandlerWrapper;

public final class HttpHandlerWrapperBuildItem {

    private final HandlerWrapper value;

    public HttpHandlerWrapperBuildItem(HandlerWrapper value) {
        this.value = value;
    }

    public HandlerWrapper getValue() {
        return value;
    }
}