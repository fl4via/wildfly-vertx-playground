/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.extension.vertx.deployment;

import org.jboss.as.server.deployment.AttachmentKey;
import org.jboss.as.server.deployment.AttachmentList;

/**
 * Deployment attachment keys for VertX-related data.
 * These are used to pass data between DeploymentUnitProcessors.
 *
 * @author Flavia Rainone
 */
public class VertxAttachments {

    /**
     * List of message codecs to register with the EventBus.
     * Each entry contains the type class name and codec class name.
     */
    public static final AttachmentKey<AttachmentList<MessageCodecRegistration>> MESSAGE_CODECS =
            AttachmentKey.createList(MessageCodecRegistration.class);

    /**
     * List of event consumer methods discovered in the deployment.
     */
    public static final AttachmentKey<AttachmentList<EventConsumerInfo>> EVENT_CONSUMERS =
            AttachmentKey.createList(EventConsumerInfo.class);

    /**
     * Marker indicating that VertX Json should be reinitialized for this deployment.
     */
    public static final AttachmentKey<Boolean> REINITIALIZE_VERTX_JSON =
            AttachmentKey.create(Boolean.class);

    /**
     * List of context local data keys to ignore during context propagation.
     */
    public static final AttachmentKey<AttachmentList<String>> IGNORED_CONTEXT_KEYS =
            AttachmentKey.createList(String.class);

    /**
     * List of types that should use local codec selector.
     */
    public static final AttachmentKey<AttachmentList<String>> LOCAL_CODEC_SELECTOR_TYPES =
            AttachmentKey.createList(String.class);

    /**
     * Marker indicating whether to copy VertX context data.
     */
    public static final AttachmentKey<Boolean> COPY_VERTX_CONTEXT_DATA =
            AttachmentKey.create(Boolean.class);

    private VertxAttachments() {
        // Utility class
    }

    /**
     * Information about a message codec registration.
     */
    public static class MessageCodecRegistration {
        private final String typeClassName;
        private final String codecClassName;

        public MessageCodecRegistration(String typeClassName, String codecClassName) {
            this.typeClassName = typeClassName;
            this.codecClassName = codecClassName;
        }

        public String getTypeClassName() {
            return typeClassName;
        }

        public String getCodecClassName() {
            return codecClassName;
        }
    }

    /**
     * Information about an event consumer method.
     */
    public static class EventConsumerInfo {
        private final String beanClass;
        private final String methodName;
        private final String eventAddress;
        private final String eventType;

        public EventConsumerInfo(String beanClass, String methodName, String eventAddress, String eventType) {
            this.beanClass = beanClass;
            this.methodName = methodName;
            this.eventAddress = eventAddress;
            this.eventType = eventType;
        }

        public String getBeanClass() {
            return beanClass;
        }

        public String getMethodName() {
            return methodName;
        }

        public String getEventAddress() {
            return eventAddress;
        }

        public String getEventType() {
            return eventType;
        }
    }
}
