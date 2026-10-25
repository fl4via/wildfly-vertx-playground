/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.deployment;

import java.util.function.Predicate;
import org.jboss.jandex.MethodInfo;
import io.quarkus.deployment.annotations.BuildStep;
import io.quarkus.deployment.execannotations.ExecutionModelAnnotationsAllowedBuildItem;

/**
 * REFERENCE ONLY
 *
 * This class is from Quarkus VertX and processes @ConsumeEvent methods.
 * Kept as reference for future adaptation to WildFly.
 *
 * @author Flavia Rainone
 */
public class EventConsumerMethodsProcessor {
    @BuildStep
    ExecutionModelAnnotationsAllowedBuildItem eventConsumerMethods() {
        return new ExecutionModelAnnotationsAllowedBuildItem(new Predicate<MethodInfo>() {
            @Override
            public boolean test(MethodInfo method) {
                return method.hasDeclaredAnnotation(VertxConstants.CONSUME_EVENT);
            }
        });
    }
}
