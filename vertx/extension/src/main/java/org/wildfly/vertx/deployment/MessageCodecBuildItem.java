/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.deployment;

/**
 * Represents a message codec registration for the VertX EventBus.
 *
 * REFERENCE ONLY: This class is a copy of io.quarkus.vertx.deployment.MessageCodecBuildItem.
 * Kept temporarily as a reference for understanding Quarkus architecture.
 * Event bus features are not part of WildFly HTTP server infrastructure.
 *
 * TODO: Delete
 *
 * @author Flavia Rainone
 */
public final class MessageCodecBuildItem {

    private final String type;
    private final String codec;

    public MessageCodecBuildItem(String type, String codec) {
        this.type = type;
        this.codec = codec;
    }

    public String getType() {
        return type;
    }

    public String getCodec() {
        return codec;
    }
}
