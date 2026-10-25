/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.core.runtime;

import java.io.IOException;
import java.io.OutputStream;

import io.vertx.core.buffer.Buffer;

/**
 * Simple {@link OutputStream} implementation that appends content written in given {@link Buffer} instance.
 * Used in Quarkus by application features (SmallRye Health, OpenTelemetry) for JSON response serialization.
 *
 * REFERENCE ONLY: This class is a copy of io.quarkus.vertx.core.runtime.BufferOutputStream.
 * Kept temporarily as a reference for understanding Quarkus architecture.
 *
 * TODO: Delete
 *
 * @author Flavia Rainone
 */
public class BufferOutputStream extends OutputStream {

    private final Buffer buffer;

    public BufferOutputStream(Buffer buffer) {
        this.buffer = buffer;
    }

    @Override
    public void write(byte[] b, int off, int len) throws IOException {
        buffer.appendBytes(b, off, len);
    }

    @Override
    public void write(int b) throws IOException {
        buffer.appendInt(b);
    }
}
