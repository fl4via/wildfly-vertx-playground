/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.undertow.deployment;

import io.undertow.Undertow;

public final class UndertowBuildItem {

    final Undertow undertow;

    public UndertowBuildItem(Undertow undertow) {
        this.undertow = undertow;
    }

    public Undertow getUndertow() {
        return undertow;
    }
}