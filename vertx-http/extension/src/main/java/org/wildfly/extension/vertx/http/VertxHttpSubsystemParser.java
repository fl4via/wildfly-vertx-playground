/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.extension.vertx.http;

import org.jboss.as.controller.AttributeDefinition;
import org.jboss.as.controller.PersistentResourceXMLDescription;
import org.jboss.as.controller.PersistentResourceXMLParser;

/**
 * XML parser for the Vert.x HTTP subsystem configuration.
 *
 * <p>Parses the subsystem XML from standalone.xml and transforms it into
 * the management model. Uses {@link PersistentResourceXMLDescription} for
 * declarative XML parsing.
 *
 * @author Flavia Rainone
 */
public class VertxHttpSubsystemParser extends PersistentResourceXMLParser {

    public static final VertxHttpSubsystemParser INSTANCE = new VertxHttpSubsystemParser();

    private final PersistentResourceXMLDescription xmlDescription;

    private VertxHttpSubsystemParser() {
        xmlDescription = PersistentResourceXMLDescription.builder(VertxHttpExtension.SUBSYSTEM_PATH, VertxHttpExtension.NAMESPACE)
                .addAttributes(VertxHttpSubsystemDefinition.ATTRIBUTES.toArray(new AttributeDefinition[0]))
                .build();
    }

    @Override
    public PersistentResourceXMLDescription getParserDescription() {
        return xmlDescription;
    }
}
