/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.undertow.runtime;

import java.util.List;

/**
 * Minimal description of a servlet to be registered in a servlet-on-Vert.x deployment.
 *
 * <p>This is a transport-neutral value carrier produced by the WildFly deployment processor
 * (from {@code @WebServlet} annotations or {@code web.xml}) and consumed by
 * {@link ServletDeploymentBootstrap} when it assembles the {@code DeploymentInfo}. The servlet
 * class is carried by name so it is loaded lazily from the deployment class loader at boot time,
 * rather than being resolved during deployment processing.
 *
 * <p><strong>POC Notes:</strong> This captures only the subset of servlet metadata needed for the
 * initial vertical slice (name, class, mappings, async support, load-on-startup). Init parameters,
 * multipart config, security constraints, filters and listeners are future enhancements, mirroring
 * the richer handling in the original Quarkus {@code UndertowBuildStep}.
 *
 * @param name the servlet name
 * @param servletClassName the fully qualified servlet class name, loaded from the deployment class loader
 * @param mappings the URL patterns the servlet is mapped to
 * @param asyncSupported whether the servlet supports asynchronous processing
 * @param loadOnStartup the load-on-startup order, or a value {@code <= 0} for lazy initialization
 *
 * @author Flavia Rainone
 */
public record ServletMetadata(String name,
        String servletClassName,
        List<String> mappings,
        boolean asyncSupported,
        int loadOnStartup) {
}
