/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.undertow.deployment;

import java.util.Set;


public final class KnownPathsBuildItem {

    public final Set<String> knownFiles;
    public final Set<String> knownDirectories;

    KnownPathsBuildItem(Set<String> knownFiles, Set<String> knownDirectories) {
        this.knownFiles = knownFiles;
        this.knownDirectories = knownDirectories;
    }
}