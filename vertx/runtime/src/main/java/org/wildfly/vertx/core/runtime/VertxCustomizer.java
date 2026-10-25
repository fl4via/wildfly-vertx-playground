/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.core.runtime;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import io.vertx.core.VertxOptions;
import io.vertx.core.internal.VertxBootstrap;

/**
 * Customizer for VertxOptions and VertxBootstrap.
 * Allows programmatic customization of Vert.x configuration before instance creation.
 *
 * POC Notes: Adapted from nested class io.quarkus.vertx.core.runtime.VertxCoreRecorder.VertxCustomizer.
 * In Quarkus, this also queries Arc container for VertxOptionsCustomizer beans.
 * For WildFly POC, we removed Arc integration - customizers must be passed explicitly.
 *
 * @author Flavia Rainone
 */
public class VertxCustomizer {
    private final List<Consumer<VertxBootstrap>> bootstrapCustomizers;
    private final List<Consumer<VertxOptions>> optionCustomizers;

    /**
     * Create a customizer with the given consumers.
     *
     * @param bootstrapCustomizers consumers to customize VertxBootstrap
     * @param optionCustomizers consumers to customize VertxOptions
     */
    public VertxCustomizer(List<Consumer<VertxBootstrap>> bootstrapCustomizers,
                           List<Consumer<VertxOptions>> optionCustomizers) {
        this.bootstrapCustomizers = new ArrayList<>(bootstrapCustomizers);
        this.optionCustomizers = new ArrayList<>(optionCustomizers);

        // POC Note: Removed Arc container lookup for runtime customizers
        // In Quarkus: queries Arc.container().listAll(VertxOptionsCustomizer.class)
        // In WildFly: customizers must be passed explicitly or registered via deployment processors
    }

    /**
     * Apply all option customizers to the given VertxOptions.
     *
     * @param options the options to customize
     * @return the customized options
     */
    public VertxOptions customize(VertxOptions options) {
        for (Consumer<VertxOptions> customizer : optionCustomizers) {
            customizer.accept(options);
        }
        return options;
    }

    /**
     * Apply all bootstrap customizers to the given VertxBootstrap.
     *
     * @param bootstrap the bootstrap to customize
     * @return the customized bootstrap
     */
    public VertxBootstrap customize(VertxBootstrap bootstrap) {
        for (Consumer<VertxBootstrap> customizer : bootstrapCustomizers) {
            customizer.accept(bootstrap);
        }
        return bootstrap;
    }
}
