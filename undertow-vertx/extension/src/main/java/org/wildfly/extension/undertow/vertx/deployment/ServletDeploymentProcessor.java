/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.extension.undertow.vertx.deployment;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.function.Supplier;

import jakarta.servlet.annotation.WebServlet;

import io.vertx.ext.web.Router;
import org.jboss.as.server.Services;
import org.jboss.as.server.deployment.Attachments;
import org.jboss.as.server.deployment.DeploymentPhaseContext;
import org.jboss.as.server.deployment.DeploymentUnit;
import org.jboss.as.server.deployment.DeploymentUnitProcessingException;
import org.jboss.as.server.deployment.DeploymentUnitProcessor;
import org.jboss.as.server.deployment.annotation.CompositeIndex;
import org.jboss.jandex.AnnotationInstance;
import org.jboss.jandex.AnnotationTarget;
import org.jboss.jandex.AnnotationValue;
import org.jboss.jandex.ClassInfo;
import org.jboss.jandex.DotName;
import org.jboss.logging.Logger;
import org.jboss.modules.Module;
import org.jboss.msc.service.ServiceBuilder;
import org.jboss.msc.service.ServiceController;
import org.jboss.msc.service.ServiceName;
import org.wildfly.undertow.runtime.ServletMetadata;

/**
 * Deployment unit processor that bridges a servlet deployment onto the Vert.x transport.
 *
 * <p>For each WAR it scans the WildFly-provided annotation index for {@code @WebServlet} classes,
 * builds minimal {@link ServletMetadata}, and installs a {@link ServletDeploymentService} (depending
 * on the shared Vert.x router and the server executor) that boots the deployment and mounts it on the
 * router.
 *
 * <p>This is the WildFly analog of the Quarkus {@code UndertowBuildStep.build()} {@code @BuildStep}:
 * per-deployment scanning that in Quarkus happens at augmentation time happens here as a deployment
 * processor. Metadata is read from standard WildFly attachments
 * ({@link Attachments#COMPOSITE_ANNOTATION_INDEX}, {@link Attachments#MODULE}) rather than a custom
 * Jandex scanner.
 *
 * <p><strong>POC Notes:</strong> Minimal vertical slice — only {@code @WebServlet} annotation scanning.
 * {@code web.xml} parsing (via {@code jboss-metadata-web-spec}), filters, listeners, SCIs, security
 * constraints and context-root resolution are future enhancements (all handled in the original Quarkus
 * build step). WARs are detected by name suffix to avoid a dependency on the EE structure module; a
 * richer {@code DeploymentTypeMarker} check can replace it when this subsystem is provisioned alongside
 * the EE layer.
 *
 * @author Flavia Rainone
 */
public class ServletDeploymentProcessor implements DeploymentUnitProcessor {

    private static final Logger log = Logger.getLogger(ServletDeploymentProcessor.class);

    private static final DotName WEB_SERVLET = DotName.createSimple(WebServlet.class.getName());

    /**
     * Service name of the shared Vert.x {@link Router}, published by the {@code vertx-http} subsystem's
     * {@code VertxRouterService}. Referenced by value to keep the two subsystem modules decoupled.
     */
    private static final ServiceName ROUTER_SERVICE_NAME = ServiceName.of("wildfly", "vertx", "http", "router");

    @Override
    public void deploy(DeploymentPhaseContext phaseContext) throws DeploymentUnitProcessingException {
        final DeploymentUnit deploymentUnit = phaseContext.getDeploymentUnit();

        if (!deploymentUnit.getName().endsWith(".war")) {
            return;
        }

        final CompositeIndex index = deploymentUnit.getAttachment(Attachments.COMPOSITE_ANNOTATION_INDEX);
        if (index == null) {
            return;
        }
        final Module module = deploymentUnit.getAttachment(Attachments.MODULE);
        if (module == null) {
            return;
        }

        final List<ServletMetadata> servlets = scanWebServlets(index);
        if (servlets.isEmpty()) {
            log.debugf("No @WebServlet classes found in '%s'; skipping undertow-vertx bridge", deploymentUnit.getName());
            return;
        }

        final String contextPath = contextPath(deploymentUnit.getName());
        installService(phaseContext, deploymentUnit, contextPath, servlets, module.getClassLoader());
        log.infof("Registered undertow-vertx servlet deployment for '%s' at '%s' (%d servlet(s))",
                deploymentUnit.getName(), contextPath, servlets.size());
    }

    private List<ServletMetadata> scanWebServlets(CompositeIndex index) {
        final Collection<AnnotationInstance> annotations = index.getAnnotations(WEB_SERVLET);
        if (annotations == null || annotations.isEmpty()) {
            return Collections.emptyList();
        }
        final List<ServletMetadata> servlets = new ArrayList<>();
        for (AnnotationInstance annotation : annotations) {
            if (annotation.target().kind() != AnnotationTarget.Kind.CLASS) {
                continue;
            }
            final ClassInfo classInfo = annotation.target().asClass();
            final String className = classInfo.name().toString();

            final AnnotationValue nameValue = annotation.value("name");
            final String name = (nameValue == null || nameValue.asString().isEmpty())
                    ? className : nameValue.asString();

            final List<String> urlPatterns = new ArrayList<>();
            addStrings(urlPatterns, annotation.value("urlPatterns"));
            addStrings(urlPatterns, annotation.value());
            if (urlPatterns.isEmpty()) {
                log.debugf("@WebServlet %s has no URL patterns; skipping", className);
                continue;
            }

            final AnnotationValue asyncValue = annotation.value("asyncSupported");
            final boolean asyncSupported = asyncValue != null && asyncValue.asBoolean();
            final AnnotationValue loadOnStartupValue = annotation.value("loadOnStartup");
            final int loadOnStartup = loadOnStartupValue != null ? loadOnStartupValue.asInt() : -1;

            servlets.add(new ServletMetadata(name, className, urlPatterns, asyncSupported, loadOnStartup));
        }
        return servlets;
    }

    private static void addStrings(List<String> target, AnnotationValue value) {
        if (value != null) {
            Collections.addAll(target, value.asStringArray());
        }
    }

    private void installService(DeploymentPhaseContext phaseContext,
            DeploymentUnit deploymentUnit,
            String contextPath,
            List<ServletMetadata> servlets,
            ClassLoader classLoader) {

        final ServiceName serviceName = deploymentUnit.getServiceName().append("undertow-vertx");
        final ServletDeploymentService service =
                new ServletDeploymentService(deploymentUnit.getName(), contextPath, servlets, classLoader);

        final ServiceBuilder<?> builder = phaseContext.getServiceTarget().addService(serviceName, service);
        final Supplier<Router> routerSupplier = builder.requires(ROUTER_SERVICE_NAME);
        final Supplier<ExecutorService> executorSupplier = builder.requires(Services.JBOSS_SERVER_EXECUTOR);
        service.setRouterSupplier(routerSupplier);
        service.setExecutorSupplier(executorSupplier);
        builder.setInitialMode(ServiceController.Mode.ACTIVE);
        builder.install();
    }

    private static String contextPath(String deploymentName) {
        String base = deploymentName;
        if (base.endsWith(".war")) {
            base = base.substring(0, base.length() - ".war".length());
        }
        if (base.isEmpty() || base.equals("ROOT")) {
            return "/";
        }
        return "/" + base;
    }
}
