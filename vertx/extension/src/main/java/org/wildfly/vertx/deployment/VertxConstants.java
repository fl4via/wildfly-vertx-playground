/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.deployment;

import java.util.concurrent.CompletionStage;
import org.jboss.jandex.DotName;
import io.quarkus.vertx.ConsumeEvent;
import io.quarkus.vertx.LocalEventBusCodec;
import io.smallrye.mutiny.Uni;
import io.vertx.core.eventbus.Message;

/**
 * REFERENCE ONLY
 *
 * This class is from Quarkus VertX and defines constants.
 * Kept as reference for future adaptation to WildFly.
 *
 * @author Flavia Rainone
 */
public class VertxConstants {
    static final DotName MESSAGE = DotName.createSimple(Message.class.getName());
    static final DotName MESSAGE_HEADERS = DotName.createSimple(io.vertx.core.MultiMap.class.getName());
    static final DotName MUTINY_MESSAGE = DotName
            .createSimple(io.vertx.mutiny.core.eventbus.Message.class.getName());
    static final DotName COMPLETION_STAGE = DotName.createSimple(CompletionStage.class.getName());
    static final DotName UNI = DotName.createSimple(Uni.class.getName());
    static final DotName LOCAL_EVENT_BUS_CODEC = DotName.createSimple(LocalEventBusCodec.class.getName());
    static final DotName CONSUME_EVENT = DotName.createSimple(ConsumeEvent.class.getName());
    static boolean isMessage(DotName name) {
        return MESSAGE.equals(name) || MUTINY_MESSAGE.equals(name);
    }
    static boolean isMessageHeaders(DotName name) {
        return MESSAGE_HEADERS.equals(name);
    }
}
