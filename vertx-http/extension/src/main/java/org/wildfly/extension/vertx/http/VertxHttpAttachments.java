/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.extension.vertx.http;

import org.jboss.as.server.deployment.AttachmentKey;
import org.jboss.as.server.deployment.AttachmentList;

/**
 * Deployment unit attachment keys for Vert.x HTTP.
 *
 * <p>Defines attachment keys used to pass HTTP-related data between
 * {@link org.jboss.as.server.deployment.DeploymentUnitProcessor}s during
 * deployment processing.
 *
 * <p>These attachments replace Quarkus BuildItems in the WildFly architecture:
 * <ul>
 *   <li>Routes - HTTP route registrations</li>
 *   <li>Filters - HTTP filters (authentication, CORS, logging, etc.)</li>
 *   <li>Body handler configuration</li>
 *   <li>Error handlers</li>
 * </ul>
 *
 * @author Flavia Rainone
 */
public class VertxHttpAttachments {

    /**
     * List of HTTP routes to register on the router.
     * Replaces Quarkus RouteBuildItem.
     */
    public static final AttachmentKey<AttachmentList<RouteRegistration>> ROUTES =
            AttachmentKey.createList(RouteRegistration.class);

    /**
     * List of HTTP filters to apply.
     * Replaces Quarkus FilterBuildItem.
     */
    public static final AttachmentKey<AttachmentList<FilterRegistration>> FILTERS =
            AttachmentKey.createList(FilterRegistration.class);

    /**
     * Body handler configuration.
     * Replaces Quarkus BodyHandlerBuildItem.
     */
    public static final AttachmentKey<BodyHandlerConfig> BODY_HANDLER =
            AttachmentKey.create(BodyHandlerConfig.class);

    /**
     * HTTP root path configuration.
     * Replaces Quarkus HttpRootPathBuildItem.
     */
    public static final AttachmentKey<String> HTTP_ROOT_PATH =
            AttachmentKey.create(String.class);

    /**
     * Non-application root path configuration (framework endpoints).
     * Replaces Quarkus NonApplicationRootPathBuildItem.
     */
    public static final AttachmentKey<String> NON_APPLICATION_ROOT_PATH =
            AttachmentKey.create(String.class);

    private VertxHttpAttachments() {
        // Utility class
    }

    /**
     * HTTP route registration data.
     */
    public static class RouteRegistration {
        private final String path;
        private final String method; // GET, POST, etc., or null for all methods
        private final String handlerClassName;
        private final int order;

        public RouteRegistration(String path, String method, String handlerClassName, int order) {
            this.path = path;
            this.method = method;
            this.handlerClassName = handlerClassName;
            this.order = order;
        }

        public String getPath() {
            return path;
        }

        public String getMethod() {
            return method;
        }

        public String getHandlerClassName() {
            return handlerClassName;
        }

        public int getOrder() {
            return order;
        }
    }

    /**
     * HTTP filter registration data.
     */
    public static class FilterRegistration {
        private final String filterClassName;
        private final int priority;

        public FilterRegistration(String filterClassName, int priority) {
            this.filterClassName = filterClassName;
            this.priority = priority;
        }

        public String getFilterClassName() {
            return filterClassName;
        }

        public int getPriority() {
            return priority;
        }
    }

    /**
     * Body handler configuration.
     */
    public static class BodyHandlerConfig {
        private final long maxBodySize;
        private final String uploadsDirectory;
        private final boolean deleteUploadedFilesOnEnd;
        private final boolean mergeFormAttributes;
        private final boolean preallocateBodyBuffer;

        public BodyHandlerConfig(long maxBodySize, String uploadsDirectory,
                                  boolean deleteUploadedFilesOnEnd,
                                  boolean mergeFormAttributes,
                                  boolean preallocateBodyBuffer) {
            this.maxBodySize = maxBodySize;
            this.uploadsDirectory = uploadsDirectory;
            this.deleteUploadedFilesOnEnd = deleteUploadedFilesOnEnd;
            this.mergeFormAttributes = mergeFormAttributes;
            this.preallocateBodyBuffer = preallocateBodyBuffer;
        }

        public long getMaxBodySize() {
            return maxBodySize;
        }

        public String getUploadsDirectory() {
            return uploadsDirectory;
        }

        public boolean isDeleteUploadedFilesOnEnd() {
            return deleteUploadedFilesOnEnd;
        }

        public boolean isMergeFormAttributes() {
            return mergeFormAttributes;
        }

        public boolean isPreallocateBodyBuffer() {
            return preallocateBodyBuffer;
        }
    }
}
