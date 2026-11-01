/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.extension.undertow.vertx;

import org.jboss.as.controller.PersistentResourceXMLDescription;
import org.jboss.as.controller.PersistentResourceXMLParser;

/**
 * XML parser for the undertow-vertx subsystem configuration.
 *
 * <p>Parses the (attribute-less) subsystem element from {@code standalone.xml} into the management
 * model using a declarative {@link PersistentResourceXMLDescription}.
 *
 * <p><strong>POC Notes:</strong> Modeled on {@code VertxHttpSubsystemParser}; gains attributes as the
 * subsystem configuration grows.
 *
 * @author Flavia Rainone
 */
public class UndertowVertxSubsystemParser extends PersistentResourceXMLParser {

    public static final UndertowVertxSubsystemParser INSTANCE = new UndertowVertxSubsystemParser();

    private final PersistentResourceXMLDescription xmlDescription;

    private UndertowVertxSubsystemParser() {
        xmlDescription = PersistentResourceXMLDescription
                .builder(UndertowVertxExtension.SUBSYSTEM_PATH, UndertowVertxExtension.NAMESPACE)
                .build();
    }

    @Override
    public PersistentResourceXMLDescription getParserDescription() {
        return xmlDescription;
    }
}
