/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.undertow.runtime;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.net.URL;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.concurrent.Executor;

import jakarta.servlet.Servlet;
import jakarta.servlet.ServletException;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufAllocator;
import io.undertow.httpcore.BufferAllocator;
import io.undertow.security.api.AuthenticationMode;
import io.undertow.server.DefaultExchangeHandler;
import io.undertow.server.HttpHandler;
import io.undertow.server.handlers.CanonicalPathHandler;
import io.undertow.server.handlers.PathHandler;
import io.undertow.server.handlers.resource.ClassPathResourceManager;
import io.undertow.servlet.Servlets;
import io.undertow.servlet.api.DeploymentInfo;
import io.undertow.servlet.api.DeploymentManager;
import io.undertow.servlet.api.LoginConfig;
import io.undertow.servlet.api.ServletContainer;
import io.undertow.servlet.api.ServletInfo;
import io.undertow.servlet.handlers.DefaultServlet;
import io.undertow.servlet.handlers.ServletPathMatches;
import io.undertow.servlet.util.ConstructorInstanceFactory;
import io.undertow.util.ImmediateAuthenticationMechanismFactory;
import io.undertow.vertx.VertxHttpExchange;
import io.vertx.core.Handler;
import io.vertx.ext.web.RoutingContext;
import org.jboss.logging.Logger;

/**
 * Builds and boots a servlet-container-on-Vert.x deployment from a minimal set of servlet metadata.
 *
 * <p>This is the transport-neutral, reusable core of the bridge: it assembles an Undertow(-fork)
 * {@code DeploymentInfo}, deploys and starts it in the shared servlet container, and wraps the
 * resulting {@code HttpHandler} in a Vert.x {@code Handler<RoutingContext>} that adapts each Vert.x
 * request into a {@link VertxHttpExchange} and dispatches it onto a worker executor (servlet
 * processing is blocking).
 *
 * <p>It is intentionally free of WildFly, CDI and security dependencies so it can migrate to the
 * shared {@code quarkus-http} library in the future. It is the de-coupled descendant of the Quarkus
 * {@code UndertowDeploymentRecorder}: the {@code createDeployment} / {@code bootServletContainer} /
 * {@code startUndertow} logic is preserved, while the Arc ({@code BeanContainer}, CDI request scope),
 * Quarkus security ({@code IdentityManager}, auth mechanism) and SmallRye config couplings are
 * dropped. Servlets are instantiated reflectively via {@link ConstructorInstanceFactory} instead of
 * through a CDI {@code BeanContainer}.
 *
 * <p><strong>POC Notes:</strong> The initial vertical slice registers servlets and the default
 * servlet only. Filters, listeners, servlet-container initializers, session configuration, security
 * constraints, error pages, compression, request-size and read-timeout handling are future
 * enhancements (all present in the original Quarkus recorder/build step).
 *
 * @author Flavia Rainone
 */
public final class ServletDeploymentBootstrap {

    private static final Logger log = Logger.getLogger(ServletDeploymentBootstrap.class);

    // Buffer sizing heuristics preserved from the Quarkus UndertowDeploymentRecorder.
    private static final int DEFAULT_BUFFER_SIZE;
    private static final boolean DEFAULT_DIRECT_BUFFERS;

    static {
        long maxMemory = Runtime.getRuntime().maxMemory();
        if (maxMemory < 64 * 1024 * 1024) {
            // smaller than 64mb of ram we use 512b buffers
            DEFAULT_DIRECT_BUFFERS = false;
            DEFAULT_BUFFER_SIZE = 512;
        } else if (maxMemory < 128 * 1024 * 1024) {
            // use 1k buffers
            DEFAULT_DIRECT_BUFFERS = true;
            DEFAULT_BUFFER_SIZE = 1024;
        } else {
            // use 16k buffers for best performance
            // as 16k is generally the max amount of data that can be sent in a single write() call
            DEFAULT_DIRECT_BUFFERS = true;
            DEFAULT_BUFFER_SIZE = 1024 * 16 - 20; // the 20 is to allow some space for protocol headers, see UNDERTOW-1209
        }
    }

    private ServletDeploymentBootstrap() {
    }

    /**
     * Assembles, deploys and starts a servlet deployment, returning a handle that mounts onto the
     * Vert.x router.
     *
     * @param deploymentName the servlet deployment name
     * @param contextPath the context path the deployment is served under (leading {@code /})
     * @param classLoader the deployment class loader, used both for the deployment and to load servlets
     * @param servlets the servlets to register
     * @param blockingExecutor the executor Undertow dispatches blocking servlet processing to
     * @return a handle bundling the started deployment manager and its Vert.x request handler
     * @throws ServletException if the deployment fails to deploy or start
     */
    public static ServletDeployment boot(String deploymentName,
            String contextPath,
            ClassLoader classLoader,
            List<ServletMetadata> servlets,
            Executor blockingExecutor) throws ServletException {

        // The deployment module also depends on WildFly's own Undertow (the WAR is a normal servlet
        // deployment too), so its class loader exposes WildFly's META-INF/services/io.undertow.*
        // service files. The quarkus-http fork and WildFly's Undertow share the io.undertow.* package
        // namespace but are different implementations, so a ServiceLoader scan for our fork's
        // io.undertow.servlet.ServletExtension would pick up WildFly's providers and fail with
        // "not a subtype". Hide those service files from the deployment the fork boots; class loading
        // still delegates to the real module loader, so servlet/filter classes load normally.
        final ClassLoader deploymentCl = new ForkServiceFilteringClassLoader(classLoader);

        final ClassLoader previous = Thread.currentThread().getContextClassLoader();
        Thread.currentThread().setContextClassLoader(deploymentCl);
        try {
            DeploymentInfo deploymentInfo = createDeployment(deploymentName, contextPath, deploymentCl, servlets);
            DeploymentManager manager = bootServletContainer(deploymentInfo);
            HttpHandler servletHandler = manager.start();
            Handler<RoutingContext> vertxHandler = createVertxHandler(contextPath, servletHandler, blockingExecutor);
            log.debugf("Booted servlet deployment '%s' at context path '%s' with %d servlet(s)",
                    deploymentName, contextPath, servlets.size());
            return new ServletDeployment(manager, vertxHandler);
        } finally {
            Thread.currentThread().setContextClassLoader(previous);
        }
    }

    private static DeploymentInfo createDeployment(String deploymentName,
            String contextPath,
            ClassLoader classLoader,
            List<ServletMetadata> servlets) throws ServletException {

        DeploymentInfo d = new DeploymentInfo();
        d.setDeploymentName(deploymentName);
        d.setContextPath(contextPath);
        d.setClassLoader(classLoader);
        d.setEagerFilterInit(true);
        d.setResourceManager(new ClassPathResourceManager(classLoader, "META-INF/resources"));
        d.addWelcomePages("index.html", "index.htm");

        d.addServlet(new ServletInfo(ServletPathMatches.DEFAULT_SERVLET_NAME, DefaultServlet.class)
                .setAsyncSupported(true));

        // Undertow's servlet security handler chain always runs. Register a no-op mechanism + login
        // config and constraint-driven auth so the chain is well-formed and passes unconstrained
        // requests straight through to the servlet (mirrors Quarkus's DeploymentInfo setup, without
        // Quarkus security). Without this, the chain abandons the request after the auth attempt.
        d.addAuthenticationMechanism("NOOP",
                new ImmediateAuthenticationMechanismFactory(NoopAuthenticationMechanism.INSTANCE));
        d.setLoginConfig(new LoginConfig("NOOP", "NOOP"));
        d.setAuthenticationMode(AuthenticationMode.CONSTRAINT_DRIVEN);

        for (ServletMetadata servlet : servlets) {
            d.addServlet(createServletInfo(classLoader, servlet));
        }
        return d;
    }

    private static ServletInfo createServletInfo(ClassLoader classLoader, ServletMetadata servlet)
            throws ServletException {
        try {
            Class<? extends Servlet> servletClass =
                    classLoader.loadClass(servlet.servletClassName()).asSubclass(Servlet.class);
            return buildServletInfo(servlet, servletClass);
        } catch (ClassNotFoundException | NoSuchMethodException e) {
            throw new ServletException("Unable to register servlet " + servlet.servletClassName(), e);
        }
    }

    private static <S extends Servlet> ServletInfo buildServletInfo(ServletMetadata servlet, Class<S> servletClass)
            throws NoSuchMethodException {
        Constructor<S> constructor = servletClass.getDeclaredConstructor();
        constructor.setAccessible(true);
        ServletInfo servletInfo = new ServletInfo(servlet.name(), servletClass,
                new ConstructorInstanceFactory<>(constructor));
        servletInfo.setAsyncSupported(servlet.asyncSupported());
        if (servlet.loadOnStartup() > 0) {
            servletInfo.setLoadOnStartup(servlet.loadOnStartup());
        }
        for (String mapping : servlet.mappings()) {
            servletInfo.addMapping(mapping);
        }
        return servletInfo;
    }

    private static DeploymentManager bootServletContainer(DeploymentInfo deploymentInfo) {
        ServletContainer servletContainer = Servlets.defaultContainer();
        DeploymentManager manager = servletContainer.addDeployment(deploymentInfo);
        manager.deploy();
        return manager;
    }

    private static Handler<RoutingContext> createVertxHandler(String contextPath,
            HttpHandler servletHandler,
            Executor blockingExecutor) {

        HttpHandler main = servletHandler;
        if (!contextPath.equals("/")) {
            main = new PathHandler().addPrefixPath(contextPath, main);
        }
        final HttpHandler rootHandler = new CanonicalPathHandler(main);
        final DefaultExchangeHandler defaultHandler = new DefaultExchangeHandler(rootHandler);
        final BufferAllocator allocator = new UndertowBufferAllocator(DEFAULT_DIRECT_BUFFERS, DEFAULT_BUFFER_SIZE);

        // Driven on the Vert.x event loop (the route handler runs there): build the exchange over the
        // raw request and invoke the Undertow handler chain directly. Undertow detects it is on the IO
        // (event-loop) thread, dispatches the blocking servlet work to the blocking executor itself, and
        // drives response completion through its normal IO/worker cycle. This mirrors the quarkus-http
        // fork's own VertxUndertowEngine wiring; do NOT pause the request, add a BodyHandler, or invoke
        // the chain from a worker thread — those bypass the dispatch cycle and the response never flushes.
        return event -> {
            VertxHttpExchange exchange =
                    new VertxHttpExchange(event.request(), allocator, blockingExecutor, event, null);
            defaultHandler.handle(exchange);
        };
    }

    /**
     * Class loader that delegates all class and resource loading to the deployment module loader, but
     * hides {@code META-INF/services/io.undertow.*} service-provider files. This prevents the
     * quarkus-http fork's {@code ServiceLoader} scans (e.g. for {@code io.undertow.servlet.ServletExtension})
     * from discovering WildFly's own Undertow providers, which share the package namespace but are a
     * different, incompatible implementation.
     */
    private static final class ForkServiceFilteringClassLoader extends ClassLoader {

        private static final String FILTERED_SERVICE_PREFIX = "META-INF/services/io.undertow.";

        private ForkServiceFilteringClassLoader(ClassLoader parent) {
            super(parent);
        }

        @Override
        public URL getResource(String name) {
            if (name != null && name.startsWith(FILTERED_SERVICE_PREFIX)) {
                return null;
            }
            return super.getResource(name);
        }

        @Override
        public Enumeration<URL> getResources(String name) throws IOException {
            if (name != null && name.startsWith(FILTERED_SERVICE_PREFIX)) {
                return Collections.emptyEnumeration();
            }
            return super.getResources(name);
        }
    }

    /**
     * Netty-backed buffer allocator for the Vert.x exchange, preserved from the Quarkus recorder.
     */
    private static final class UndertowBufferAllocator implements BufferAllocator {

        private final boolean defaultDirectBuffers;
        private final int defaultBufferSize;

        private UndertowBufferAllocator(boolean defaultDirectBuffers, int defaultBufferSize) {
            this.defaultDirectBuffers = defaultDirectBuffers;
            this.defaultBufferSize = defaultBufferSize;
        }

        @Override
        public ByteBuf allocateBuffer() {
            return allocateBuffer(defaultDirectBuffers);
        }

        @Override
        public ByteBuf allocateBuffer(boolean direct) {
            return allocateBuffer(direct, defaultBufferSize);
        }

        @Override
        public ByteBuf allocateBuffer(int bufferSize) {
            return allocateBuffer(defaultDirectBuffers, bufferSize);
        }

        @Override
        public ByteBuf allocateBuffer(boolean direct, int bufferSize) {
            if (direct) {
                return ByteBufAllocator.DEFAULT.directBuffer(bufferSize);
            }
            return ByteBufAllocator.DEFAULT.heapBuffer(bufferSize);
        }

        @Override
        public int getBufferSize() {
            return defaultBufferSize;
        }
    }
}
