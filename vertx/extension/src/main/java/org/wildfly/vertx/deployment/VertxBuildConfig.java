/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.deployment;

import io.quarkus.runtime.annotations.ConfigDocIgnore;
import io.quarkus.runtime.annotations.ConfigPhase;
import io.quarkus.runtime.annotations.ConfigRoot;
import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

/**
 * REFERENCE ONLY
 *
 * This class is from Quarkus VertX and provides build-time configuration.
 * Kept as reference for future adaptation to WildFly.
 *
 * @author Flavia Rainone
 */
@ConfigMapping(prefix = "quarkus.vertx")
@ConfigRoot(phase = ConfigPhase.BUILD_TIME)
public interface VertxBuildConfig {
    /**
     * If set to {@code true} then a customized current context factory (backed by a Vert.x duplicated local context) is used
     * for normal scopes in ArC.
     */
    @ConfigDocIgnore
    @WithDefault("true")
    public boolean customizeArcContext();
}
