/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.extension.undertow.vertx.deployment;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.function.Supplier;

import io.vertx.ext.web.Route;
import io.vertx.ext.web.Router;
import org.jboss.logging.Logger;
import org.jboss.msc.service.Service;
import org.jboss.msc.service.StartContext;
import org.jboss.msc.service.StartException;
import org.jboss.msc.service.StopContext;
import org.wildfly.undertow.runtime.ServletDeployment;
import org.wildfly.undertow.runtime.ServletDeploymentBootstrap;
import org.wildfly.undertow.runtime.ServletMetadata;

/**
 * MSC service that boots a single servlet deployment onto the Vert.x transport.
 *
 * <p>Installed once per servlet deployment by {@link ServletDeploymentProcessor}. On start it boots a
 * servlet container deployment (via {@link ServletDeploymentBootstrap}) and mounts the resulting
 * Vert.x request handler on the shared {@link Router} (obtained from the {@code vertx-http} subsystem);
 * on stop it unmounts the routes and tears the deployment down. Boot and teardown run on the WildFly
 * server executor rather than an MSC thread, since servlet lifecycle callbacks can block.
 *
 * <p>This is the WildFly-lifecycle counterpart to the Quarkus {@code UndertowDeploymentRecorder} +
 * {@code boot()} build step: the reusable deployment assembly lives in {@link ServletDeploymentBootstrap}
 * (runtime module), while this class supplies the MSC wiring, dependency injection and route
 * registration.
 *
 * <p><strong>POC Notes:</strong> Serves unauthenticated with reflective servlet instantiation; no CDI,
 * no Elytron (future enhancements).
 *
 * @author Flavia Rainone
 */
public class ServletDeploymentService implements Service<ServletDeployment> {

    private static final Logger log = Logger.getLogger(ServletDeploymentService.class);

    private final String deploymentName;
    private final String contextPath;
    private final List<ServletMetadata> servlets;
    private final ClassLoader deploymentClassLoader;

    private volatile Supplier<Router> routerSupplier;
    private volatile Supplier<ExecutorService> executorSupplier;

    private volatile ServletDeployment deployment;
    private final List<Route> routes = new ArrayList<>();

    public ServletDeploymentService(String deploymentName,
            String contextPath,
            List<ServletMetadata> servlets,
            ClassLoader deploymentClassLoader) {
        this.deploymentName = deploymentName;
        this.contextPath = contextPath;
        this.servlets = servlets;
        this.deploymentClassLoader = deploymentClassLoader;
    }

    public void setRouterSupplier(Supplier<Router> routerSupplier) {
        this.routerSupplier = routerSupplier;
    }

    public void setExecutorSupplier(Supplier<ExecutorService> executorSupplier) {
        this.executorSupplier = executorSupplier;
    }

    @Override
    public void start(StartContext context) throws StartException {
        final ExecutorService executor = executorSupplier.get();
        // Servlet container deployment can block (SCI lifecycles, startup servlets); do it off the MSC thread.
        context.asynchronous();
        executor.submit(() -> {
            final ClassLoader previous = Thread.currentThread().getContextClassLoader();
            Thread.currentThread().setContextClassLoader(deploymentClassLoader);
            try {
                deployment = ServletDeploymentBootstrap.boot(deploymentName, contextPath,
                        deploymentClassLoader, servlets, executor);
                mountRoutes(routerSupplier.get(), deployment.handler());
                log.infof("Mounted servlet deployment '%s' on the Vert.x router at '%s'",
                        deploymentName, contextPath);
                context.complete();
            } catch (Throwable t) {
                context.failed(new StartException("Failed to boot servlet deployment " + deploymentName, t));
            } finally {
                Thread.currentThread().setContextClassLoader(previous);
            }
        });
    }

    private void mountRoutes(Router router, io.vertx.core.Handler<io.vertx.ext.web.RoutingContext> handler) {
        // The handler builds a VertxHttpExchange over the raw request and drives the Undertow chain on
        // the event loop (no BodyHandler, no pause — the fork reads the body itself). See
        // ServletDeploymentBootstrap#createVertxHandler.
        if (contextPath.equals("/")) {
            routes.add(router.route("/*").handler(handler));
        } else {
            routes.add(router.route(contextPath + "/*").handler(handler));
            routes.add(router.route(contextPath).handler(handler));
        }
    }

    @Override
    public void stop(StopContext context) {
        final ExecutorService executor = executorSupplier.get();
        context.asynchronous();
        executor.submit(() -> {
            try {
                for (Route route : routes) {
                    route.remove();
                }
                routes.clear();
                if (deployment != null) {
                    deployment.stop();
                    deployment = null;
                }
                log.infof("Unmounted servlet deployment '%s'", deploymentName);
            } finally {
                context.complete();
            }
        });
    }

    @Override
    public ServletDeployment getValue() throws IllegalStateException {
        ServletDeployment current = deployment;
        if (current == null) {
            throw new IllegalStateException("Servlet deployment not started");
        }
        return current;
    }
}
