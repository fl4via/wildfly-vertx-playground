/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.deployment;

import java.util.List;
import io.quarkus.deployment.annotations.BuildProducer;
import io.quarkus.deployment.annotations.BuildStep;
import io.quarkus.deployment.builditem.nativeimage.RuntimeInitializedClassBuildItem;
import io.quarkus.deployment.builditem.nativeimage.ServiceProviderBuildItem;
import io.quarkus.jackson.spi.JacksonModuleBuildItem;
import io.quarkus.vertx.runtime.jackson.JsonArrayDeserializer;
import io.quarkus.vertx.runtime.jackson.JsonArraySerializer;
import io.quarkus.vertx.runtime.jackson.JsonObjectDeserializer;
import io.quarkus.vertx.runtime.jackson.JsonObjectSerializer;
import io.vertx.core.json.Json;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.core.spi.JsonFactory;

/**
 * REFERENCE ONLY
 *
 * This class is from Quarkus VertX and configures Jackson JSON handling.
 * Kept as reference for future adaptation to WildFly.
 *
 * @author Flavia Rainone
 */
public class VertxJsonProcessor {
    @BuildStep
    void runtimeInitVertxJson(BuildProducer<RuntimeInitializedClassBuildItem> runtimeReinitializedClassProducer) {
        // Needs to be made unconditionally in Vert.x 5.1.x
        runtimeReinitializedClassProducer
                .produce(new RuntimeInitializedClassBuildItem(Json.class.getName()));
    }
    @BuildStep
    void nativeSupport(List<ReinitializeVertxJsonBuildItem> reinitializeVertxJson,
            BuildProducer<ServiceProviderBuildItem> serviceProviderBuildItemBuildProducer) {
        if (reinitializeVertxJson.isEmpty()) {
            return;
        }
        serviceProviderBuildItemBuildProducer
                .produce(ServiceProviderBuildItem.allProvidersFromClassPath(JsonFactory.class.getName()));
    }
    @BuildStep
    JacksonModuleBuildItem registerJacksonSerDeser() {
        return new JacksonModuleBuildItem.Builder("VertxTypes")
                .add(JsonArraySerializer.class.getName(),
                        JsonArrayDeserializer.class.getName(),
                        JsonArray.class.getName())
                .add(JsonObjectSerializer.class.getName(),
                        JsonObjectDeserializer.class.getName(),
                        JsonObject.class.getName())
                .build();
    }
}
