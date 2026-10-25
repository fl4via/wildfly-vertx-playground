/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.core.runtime.config;

import java.util.Optional;
import io.quarkus.runtime.annotations.ConfigGroup;
import io.smallrye.config.WithDefault;
import io.smallrye.config.WithParentName;

/**
 * REFERENCE ONLY
 *
 * This class is from Quarkus VertX and provides SmallRye Config integration.
 * Kept as reference for future adaptation to WildFly.
 *
 * @author Flavia Rainone
 */
@ConfigGroup
public interface PfxConfiguration {
    /**
     * PFX config is disabled by default.
     */
    @WithParentName
    @WithDefault("false")
    boolean enabled();
    /**
     * Path to the key file (PFX format).
     */
    Optional<String> path();
    /**
     * Password of the key.
     */
    Optional<String> password();
}
