/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.core.runtime;

import io.quarkus.dev.spi.HotReplacementContext;
import io.quarkus.dev.spi.HotReplacementSetup;

/**
 * REFERENCE ONLY
 *
 * This class is from Quarkus VertX and provides dev mode hot reload support.
 * Kept as reference for future adaptation to WildFly.
 *
 * @author Flavia Rainone
 */
public class VertxHotReplacementSetup implements HotReplacementSetup {
    @Override
    public void setupHotDeployment(HotReplacementContext context) {
    }
    @Override
    public void close() {
        VertxCoreRecorder.shutdownDevMode();
    }
}
