/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.core.runtime;

import io.vertx.core.impl.VertxThread;

/**
 * Detector to check if the current thread is a Vert.x I/O thread.
 *
 * POC Notes: Simplified version of io.quarkus.runtime.IOThreadDetector for WildFly.
 * Used by VertxCoreRecorder.detector() method. In Quarkus, this is used for blocking
 * operation safety checks in dev mode. For WildFly HTTP server, uncertain if needed
 * in the future - keeping for now as part of core VertX initialization code.
 *
 * @author Flavia Rainone
 */
public class IOThreadDetector {

    /**
     * Check if the current thread is a Vert.x I/O (event loop) thread.
     *
     * @return true if on an I/O thread, false otherwise
     */
    public boolean isInIOThread() {
        Thread current = Thread.currentThread();

        // Check if it's a VertxThread and not a worker thread
        if (current instanceof VertxThread) {
            VertxThread vertxThread = (VertxThread) current;
            return !vertxThread.isWorker();
        }

        return false;
    }

    /**
     * Get the singleton instance.
     *
     * @return the detector instance
     */
    public static IOThreadDetector instance() {
        return INSTANCE;
    }

    private static final IOThreadDetector INSTANCE = new IOThreadDetector();
}
