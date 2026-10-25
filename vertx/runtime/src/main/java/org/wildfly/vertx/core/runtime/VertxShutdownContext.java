/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.core.runtime;

import java.util.ArrayList;
import java.util.List;

/**
 * Shutdown context for Vert.x lifecycle management.
 *
 * POC Notes: Simplified version of io.quarkus.runtime.ShutdownContext for WildFly.
 * In Quarkus, ShutdownContext manages shutdown tasks at different priority levels.
 * For WildFly POC, we provide a simple implementation that can be invoked by MSC Service.stop().
 *
 * @author Flavia Rainone
 */
public class VertxShutdownContext {

    private final List<Runnable> shutdownTasks = new ArrayList<>();
    private final List<Runnable> lastShutdownTasks = new ArrayList<>();

    /**
     * Add a shutdown task to be executed when Vert.x stops.
     *
     * @param task the shutdown task
     */
    public void addShutdownTask(Runnable task) {
        shutdownTasks.add(task);
    }

    /**
     * Add a last shutdown task to be executed after all regular shutdown tasks.
     * This is used for cleanup that must happen after all other shutdowns.
     *
     * @param task the last shutdown task
     */
    public void addLastShutdownTask(Runnable task) {
        lastShutdownTasks.add(task);
    }

    /**
     * Execute all shutdown tasks.
     * Called by the MSC Service when stopping Vert.x.
     */
    public void executeShutdown() {
        // Execute regular shutdown tasks first
        for (Runnable task : shutdownTasks) {
            try {
                task.run();
            } catch (Exception e) {
                // Log but don't fail shutdown
                org.jboss.logging.Logger.getLogger(VertxShutdownContext.class).error("Error during shutdown task", e);
            }
        }

        // Execute last shutdown tasks
        for (Runnable task : lastShutdownTasks) {
            try {
                task.run();
            } catch (Exception e) {
                org.jboss.logging.Logger.getLogger(VertxShutdownContext.class).error("Error during last shutdown task", e);
            }
        }
    }
}
