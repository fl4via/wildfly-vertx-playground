/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.deployment;

import java.util.Comparator;

import org.jboss.jandex.AnnotationInstance;
import org.jboss.jandex.MethodInfo;

/**
 * Holds information about an event consumer business method.
 * In WildFly, these are discovered during deployment and registered with the EventBus.
 * Stored in VertxAttachments.EVENT_CONSUMERS.
 *
 * REFERENCE ONLY: This class is a copy of io.quarkus.vertx.deployment.EventConsumerBusinessMethodItem.
 * Kept temporarily as a reference for understanding Quarkus architecture.
 * Event bus features are not part of WildFly HTTP server infrastructure.
 *
 * Modified to remove Quarkus {@code MultiBuildItem} parent class and replaced Quarkus Arc-specific types
 * ({@code BeanInfo} and {@code InvokerInfo}) with a simple {@code String beanClassName} field. The {@code MethodInfo}
 * and {@code AnnotationInstance} fields from Jandex remain unchanged.
 *
 * TODO: Delete
 *
 * @author Flavia Rainone
 */
public final class EventConsumerBusinessMethodItem implements Comparable<EventConsumerBusinessMethodItem> {

    private static final Comparator<EventConsumerBusinessMethodItem> COMPARATOR = Comparator
            .comparing((EventConsumerBusinessMethodItem item) -> item.getBeanClassName())
            .thenComparing(EventConsumerBusinessMethodItem::getMethod,
                    Comparator.comparing(MethodInfo::name)
                            .thenComparing(m -> m.parametersCount()));

    private final String beanClassName;
    private final MethodInfo method;
    private final AnnotationInstance consumeEvent;
    private final boolean blockingAnnotation;
    private final boolean runOnVirtualThreadAnnotation;
    private final boolean splitHeadersBodyParams;

    public EventConsumerBusinessMethodItem(String beanClassName, MethodInfo method, AnnotationInstance consumeEvent,
            boolean blockingAnnotation, boolean runOnVirtualThreadAnnotation,
            boolean splitHeadersBodyParams) {
        this.beanClassName = beanClassName;
        this.method = method;
        this.consumeEvent = consumeEvent;
        this.blockingAnnotation = blockingAnnotation;
        this.runOnVirtualThreadAnnotation = runOnVirtualThreadAnnotation;
        this.splitHeadersBodyParams = splitHeadersBodyParams;
    }

    /**
     * Returns the bean class name that declares this event consumer method.
     */
    public String getBeanClassName() {
        return beanClassName;
    }

    /**
     * Returns the ConsumeEvent annotation declared on this event consumer method.
     */
    public AnnotationInstance getConsumeEvent() {
        return consumeEvent;
    }

    /**
     * Returns the event consumer method.
     */
    public MethodInfo getMethod() {
        return method;
    }

    /**
     * Returns whether this event consumer method declares the Blocking annotation.
     */
    public boolean isBlockingAnnotation() {
        return blockingAnnotation;
    }

    /**
     * Returns whether this event consumer method declares the RunOnVirtualThread annotation.
     */
    public boolean isRunOnVirtualThreadAnnotation() {
        return runOnVirtualThreadAnnotation;
    }

    /**
     * Returns whether this event consumer method declares 2 parameters,
     * where the first is the event headers and the second is the event body.
     */
    public boolean isSplitHeadersBodyParams() {
        return splitHeadersBodyParams;
    }

    @Override
    public int compareTo(EventConsumerBusinessMethodItem o) {
        return COMPARATOR.compare(this, o);
    }

}
