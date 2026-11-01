/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.extension.vertx.http;

/**
 * Immutable configuration holder for Vert.x HTTP subsystem.
 *
 * <p>Contains all configuration parameters parsed from the subsystem XML
 * and passed to the {@link HttpServerService} for HTTP server initialization.
 *
 * @author Flavia Rainone
 */
public class VertxHttpConfiguration {

    // HTTP Server Configuration
    private final int port;
    private final String host;
    private final Integer testPort;

    // SSL/TLS Configuration
    private final int sslPort;
    private final boolean sslEnabled;

    // Request Handling
    private final long bodyMaxSize;
    private final Long readTimeout;

    // Compression
    private final boolean enableCompression;
    private final int compressionLevel;

    // Proxy Configuration
    private final boolean proxyEnableForwarded;
    private final boolean proxyAllowXForwarded;

    // CORS Configuration
    private final boolean corsEnabled;

    public VertxHttpConfiguration(
            int port, String host, Integer testPort,
            int sslPort, boolean sslEnabled,
            long bodyMaxSize, Long readTimeout,
            boolean enableCompression, int compressionLevel,
            boolean proxyEnableForwarded, boolean proxyAllowXForwarded,
            boolean corsEnabled) {
        this.port = port;
        this.host = host;
        this.testPort = testPort;
        this.sslPort = sslPort;
        this.sslEnabled = sslEnabled;
        this.bodyMaxSize = bodyMaxSize;
        this.readTimeout = readTimeout;
        this.enableCompression = enableCompression;
        this.compressionLevel = compressionLevel;
        this.proxyEnableForwarded = proxyEnableForwarded;
        this.proxyAllowXForwarded = proxyAllowXForwarded;
        this.corsEnabled = corsEnabled;
    }

    public int getPort() {
        return port;
    }

    public String getHost() {
        return host;
    }

    public Integer getTestPort() {
        return testPort;
    }

    public int getSslPort() {
        return sslPort;
    }

    public boolean isSslEnabled() {
        return sslEnabled;
    }

    public long getBodyMaxSize() {
        return bodyMaxSize;
    }

    public Long getReadTimeout() {
        return readTimeout;
    }

    public boolean isEnableCompression() {
        return enableCompression;
    }

    public int getCompressionLevel() {
        return compressionLevel;
    }

    public boolean isProxyEnableForwarded() {
        return proxyEnableForwarded;
    }

    public boolean isProxyAllowXForwarded() {
        return proxyAllowXForwarded;
    }

    public boolean isCorsEnabled() {
        return corsEnabled;
    }
}
