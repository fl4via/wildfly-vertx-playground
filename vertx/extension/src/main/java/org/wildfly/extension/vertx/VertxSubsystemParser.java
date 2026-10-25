/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.extension.vertx;

import org.jboss.as.controller.PathAddress;
import org.jboss.as.controller.PersistentResourceXMLDescription;

import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import java.util.List;

import org.jboss.dmr.ModelNode;
import org.jboss.staxmapper.XMLElementReader;
import org.jboss.staxmapper.XMLElementWriter;
import org.jboss.staxmapper.XMLExtendedStreamReader;
import org.jboss.staxmapper.XMLExtendedStreamWriter;

import static org.jboss.as.controller.PersistentResourceXMLDescription.builder;

/**
 * Parser for the vertx subsystem XML configuration.
 *
 * @author Flavia Rainone
 */
public class VertxSubsystemParser implements XMLStreamConstants, XMLElementReader<List<ModelNode>>, XMLElementWriter<org.jboss.as.controller.persistence.SubsystemMarshallingContext> {

    public static final VertxSubsystemParser INSTANCE = new VertxSubsystemParser();

    private final PersistentResourceXMLDescription xmlDescription;

    private VertxSubsystemParser() {
        xmlDescription = builder(VertxExtension.SUBSYSTEM_PATH, VertxExtension.NAMESPACE_1_0)
                .addAttributes(
                        VertxSubsystemDefinition.PREFER_NATIVE_TRANSPORT,
                        VertxSubsystemDefinition.EVENT_LOOPS_POOL_SIZE,
                        VertxSubsystemDefinition.WORKER_POOL_SIZE,
                        VertxSubsystemDefinition.INTERNAL_BLOCKING_POOL_SIZE,
                        VertxSubsystemDefinition.CLUSTER_MODE,
                        VertxSubsystemDefinition.CLUSTER_HOST,
                        VertxSubsystemDefinition.CLUSTER_PORT
                )
                .build();
    }

    @Override
    public void readElement(XMLExtendedStreamReader reader, List<ModelNode> list) throws XMLStreamException {
        xmlDescription.parse(reader, PathAddress.EMPTY_ADDRESS, list);
    }

    @Override
    public void writeContent(XMLExtendedStreamWriter writer, org.jboss.as.controller.persistence.SubsystemMarshallingContext context) throws XMLStreamException {
        ModelNode model = new ModelNode();
        model.get(VertxExtension.SUBSYSTEM_PATH.getKeyValuePair()).set(context.getModelNode());
        xmlDescription.persist(writer, model);
    }
}
