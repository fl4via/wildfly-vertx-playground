/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.undertow.deployment;

import org.jboss.metadata.web.spec.WebMetaData;


public final class WebMetadataBuildItem {

    private final WebMetaData webMetaData;

    public WebMetadataBuildItem(WebMetaData webMetaData) {
        this.webMetaData = webMetaData;
    }

    public WebMetaData getWebMetaData() {
        return webMetaData;
    }
}