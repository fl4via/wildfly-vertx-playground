/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.vertx.core.runtime;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.jboss.logging.Logger;

import io.netty.channel.EventLoopGroup;
import io.netty.util.concurrent.FastThreadLocal;
import org.wildfly.vertx.core.runtime.config.NativeTransportMode;
import org.wildfly.vertx.core.runtime.config.NativeTransportType;
import org.wildfly.vertx.mdc.provider.LateBoundMDCProvider;
import io.smallrye.common.cpu.ProcessorInfo;
import io.vertx.core.AsyncResult;
import io.vertx.core.Context;
import io.vertx.core.Handler;
import io.vertx.core.Vertx;
import io.vertx.core.VertxOptions;
import io.vertx.core.file.FileSystemOptions;
import io.vertx.core.impl.SysProps;
import io.vertx.core.impl.VertxImpl;
import io.vertx.core.impl.VertxThread;
import io.vertx.core.internal.VertxBootstrap;
import io.vertx.core.spi.VerticleFactory;
import io.vertx.core.spi.VertxServiceProvider;
import io.vertx.core.spi.VertxThreadFactory;
import io.vertx.core.transport.Transport;

/**
 * Core Vert.x instance creation and configuration.
 * Contains the essential logic for creating and configuring a Vert.x instance in WildFly.
 *
 * POC Notes: Adapted from io.quarkus.vertx.core.runtime.VertxCoreRecorder.
 * Changes from original Quarkus version:
 * - Removed @Recorder annotation (Quarkus bytecode recording framework - not needed in WildFly)
 * - Replaced Quarkus RuntimeValue/LaunchMode/ShutdownContext with WildFly adapter types
 * - Removed Arc/CDI container lookups (will adapt to Weld in the future)
 * - Removed VertxContextSafetyToggle (Quarkus-specific context safety - not applicable to WildFly)
 * - Removed QuarkusJacksonFactory (Quarkus-specific - WildFly has its own Jackson integration)
 * - Removed VertxCurrentContextFactory (Arc-specific - will use Weld equivalent in the future)
 * - Removed VertxContext.localContextData (requires newer smallrye-common-vertx API)
 * - Removed dev mode hot replacement logic (WildFly doesn't have Quarkus dev mode)
 * - Kept all core Vert.x initialization logic intact for future extraction to shared library
 *
 * The static initialize() method contains the core Vert.x setup logic that will be shared
 * between Quarkus and WildFly via the future quarkus-http library.
 *
 * @author Flavia Rainone
 */
// POC: Removed @Recorder annotation
public class VertxCoreRecorder {

    private static final String LOGGER_FACTORY_NAME_SYS_PROP = "vertx.logger-delegate-factory-class-name";

    static {
        System.setProperty("vertx.disableTCCL", "true");
    }

    private static final Logger LOGGER = Logger.getLogger(VertxCoreRecorder.class.getName());
    public static final String VERTX_CACHE = "vertx-cache";

    static volatile VertxSupplier vertx;

    static volatile int blockingThreadPoolSize;

    /**
     * Store the set of native transports found in the classpath at build time.
     * This is used to check if the required native transport (if any) is available.
     */
    static volatile Set<String> detectedNativeTransports = Set.of();

    /**
     * Sets the list of native transports found in the classpath at build time.
     *
     * @param transports the set of transport, empty if none.
     */
    public void setDetectedNativeTransports(Set<String> transports) {
        detectedNativeTransports = transports;
    }

    /**
     * This is a bit of a hack. In dev mode we undeploy all the verticles on restart, except
     * for this one
     */
    private static volatile String webDeploymentId;

    /**
     * All current dev mode threads, accessed under lock
     * <p>
     * This allows them to have their TCCL updated on restart
     */
    private static final Set<Thread> devModeThreads = new HashSet<>();
    /**
     * The class loader to use for new threads in dev mode. On dev mode restart this must be updated under the
     * {@link #devModeThreads} lock, to
     * avoid race conditions.
     */
    private static volatile ClassLoader currentDevModeNewThreadCreationClassLoader;

    private final RuntimeValue<VertxRuntimeConfiguration> vertxConfig;
    private final RuntimeValue<VertxThreadPoolConfig> threadPoolConfig;
    private final RuntimeValue<VertxShutdownConfig> shutdownConfig;

    /**
     * We keep a static reference on the build time config as we need to pass it for the Vert.x creation after failures.
     */
    static VertxBuildTimeConfiguration buildTimeConfig;

    public VertxCoreRecorder(VertxBuildTimeConfiguration btConfig, RuntimeValue<VertxRuntimeConfiguration> vertxConfig,
            RuntimeValue<VertxThreadPoolConfig> threadPoolConfig,
            RuntimeValue<VertxShutdownConfig> shutdownConfig) {
        buildTimeConfig = btConfig;
        this.vertxConfig = vertxConfig;
        this.threadPoolConfig = threadPoolConfig;
        this.shutdownConfig = shutdownConfig;
    }

    public Supplier<Vertx> configureVertx(VertxLaunchMode launchMode, VertxShutdownContext shutdown,
            List<Consumer<VertxBootstrap>> bootstrapCustomizers, List<Consumer<VertxOptions>> optionsCustomizers,
            List<String> vertxServiceProviderClassNames,
            List<String> verticleFactoryClassNames, ExecutorService executorProxy) {
        // The wrapper previously here to prevent the executor to be shutdown prematurely is moved to higher level to the io.quarkus.runtime.ExecutorRecorder
        QuarkusExecutorFactory.sharedExecutor = executorProxy;

        if (launchMode != VertxLaunchMode.DEVELOPMENT) {
            vertx = new VertxSupplier(launchMode, vertxConfig.getValue(), new ArrayList<>(bootstrapCustomizers),
                    new ArrayList<>(optionsCustomizers), threadPoolConfig.getValue(), shutdown,
                    vertxServiceProviderClassNames, verticleFactoryClassNames);
            // we need this to be part of the last shutdown tasks because closing it early (basically before Arc)
            // could cause problem to beans that rely on Vert.x and contain shutdown tasks
            shutdown.addLastShutdownTask(new Runnable() {
                @Override
                public void run() {
                    destroy();
                    QuarkusExecutorFactory.sharedExecutor = null;
                    currentDevModeNewThreadCreationClassLoader = null;
                }
            });
        } else {
            if (vertx == null) {
                vertx = new VertxSupplier(launchMode, vertxConfig.getValue(), new ArrayList<>(bootstrapCustomizers),
                        new ArrayList<>(optionsCustomizers),
                        threadPoolConfig.getValue(),
                        shutdown, vertxServiceProviderClassNames, verticleFactoryClassNames);
            } else if (vertx.v != null) {
                tryCleanTccl();
            }
            shutdown.addLastShutdownTask(new Runnable() {
                @Override
                public void run() {
                    List<CountDownLatch> latches = new ArrayList<>();
                    if (vertx.v != null) {
                        Set<String> ids = new HashSet<>(vertx.v.deploymentIDs());
                        for (String id : ids) {
                            if (!id.equals(webDeploymentId)) {
                                CountDownLatch latch = new CountDownLatch(1);
                                latches.add(latch);
                                vertx.v.undeploy(id).onComplete(new Handler<AsyncResult<Void>>() {
                                    @Override
                                    public void handle(AsyncResult<Void> event) {
                                        latch.countDown();
                                    }
                                });
                            }
                        }
                        for (CountDownLatch latch : latches) {
                            try {
                                latch.await();
                            } catch (InterruptedException e) {
                                LOGGER.error("Failed waiting for verticle undeploy", e);
                            }
                        }
                    }
                    QuarkusExecutorFactory.sharedExecutor = null;
                }
            });
        }
        return vertx;
    }

    private void tryCleanTccl() {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        synchronized (devModeThreads) {
            currentDevModeNewThreadCreationClassLoader = cl;
            // Collect terminated threads to remove them from the set. It will avoid iterating over them in the future.
            List<Thread> terminated = new ArrayList<>();
            for (var t : devModeThreads) {
                if (t.getState() == Thread.State.TERMINATED) {
                    terminated.add(t);
                } else {
                    t.setContextClassLoader(cl);
                }
            }
            terminated.forEach(devModeThreads::remove);
        }
    }

    public IOThreadDetector detector() {
        return new IOThreadDetector() {
            @Override
            public boolean isInIOThread() {
                return Context.isOnEventLoopThread();
            }
        };
    }

    static void shutdownDevMode() {
        if (vertx != null) {
            CountDownLatch latch = new CountDownLatch(1);
            vertx.get().close().onComplete(new Handler<AsyncResult<Void>>() {
                @Override
                public void handle(AsyncResult<Void> event) {
                    latch.countDown();
                }
            });
            try {
                latch.await();
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            } finally {
                synchronized (devModeThreads) {
                    devModeThreads.clear();
                    currentDevModeNewThreadCreationClassLoader = null;
                }
            }
        }
    }

    public static Supplier<Vertx> getVertx() {
        return vertx;
    }

    public static Vertx initialize(VertxRuntimeConfiguration conf, VertxCustomizer customizer,
            VertxThreadPoolConfig threadPoolConfig, VertxShutdownContext shutdown,
            VertxLaunchMode launchMode, List<String> vertxServiceProviderClassNames,
            List<String> verticleFactoryClassNames) {

        VertxOptions options = new VertxOptions();

        if (conf != null) {
            convertToVertxOptions(conf, options, threadPoolConfig, shutdown);
        }

        if (customizer != null) {
            customizer.customize(options);
        }

        Vertx vertx;

        Optional<ClassLoader> nonDevModeTccl = setupThreadFactoryTccl(launchMode);
        VertxThreadFactory vertxThreadFactory = new VertxThreadFactory() {
            @Override
            public VertxThread newVertxThread(Runnable target, String name, boolean worker, long maxExecTime,
                    TimeUnit maxExecTimeUnit) {
                return createVertxThread(target, name, worker, maxExecTime, maxExecTimeUnit, launchMode, nonDevModeTccl);
            }
        };
        if (vertxServiceProviderClassNames == null) {
            vertxServiceProviderClassNames = Collections.emptyList();
        }
        if (verticleFactoryClassNames == null) {
            verticleFactoryClassNames = Collections.emptyList();
        }

        var bootstrap = VertxBootstrap.create()
                .options(options.setDisableTCCL(true))
                .executorServiceFactory(new QuarkusExecutorFactory(conf, launchMode))
                .threadFactory(vertxThreadFactory);

        if (launchMode != VertxLaunchMode.DEVELOPMENT) {
            List<VertxServiceProvider> vertxServiceProviders = instantiateServices(vertxServiceProviderClassNames,
                    VertxServiceProvider.class);
            bootstrap.serviceProviders(vertxServiceProviders);
        }

        List<VerticleFactory> verticleFactories = instantiateServices(verticleFactoryClassNames, VerticleFactory.class);
        bootstrap.verticleFactories(verticleFactories);

        if (customizer != null) {
            customizer.customize(bootstrap);
        }

        if (buildTimeConfig != null) {
            NativeTransportType transportType = buildTimeConfig.nativeTransportType();
            if (transportType != NativeTransportType.AUTO) {
                io.vertx.core.transport.Transport requested = switch (transportType) {
                    case EPOLL -> Transport.EPOLL;
                    case KQUEUE -> Transport.KQUEUE;
                    case IO_URING -> Transport.IO_URING;
                    default -> null;
                };
                if (requested != null && requested.available()) {
                    bootstrap.transport(requested.implementation());
                }
            } else if (buildTimeConfig.nativeTransport() != NativeTransportMode.DISABLED) {
                // VertxBootstrap does not check VertxOptions.setPreferNativeTransport,
                // so we mirror what VertxBuilder does: auto-detect the best transport.
                Transport nativeTransport = Transport.nativeTransport();
                if (nativeTransport != null && nativeTransport.available()) {
                    bootstrap.transport(nativeTransport.implementation());
                }
            }
        }

        vertx = bootstrap.init().vertx();

        for (VerticleFactory verticleFactory : verticleFactories) {
            vertx.registerVerticleFactory(verticleFactory);
        }

        vertx.exceptionHandler(new Handler<Throwable>() {
            @Override
            public void handle(Throwable error) {
                LOGGER.error("Uncaught exception received by Vert.x", error);
            }
        });

        LateBoundMDCProvider.setMDCProviderDelegate(VertxMDC.INSTANCE);

        return logVertxInitialization(vertx);
    }

    private static <T> List<T> instantiateServices(List<String> classNames, Class<T> serviceClass) {
        List<T> services = new ArrayList<>();
        for (String className : classNames) {
            try {
                Class<?> clazz = Thread.currentThread().getContextClassLoader().loadClass(className);
                services.add(serviceClass.cast(clazz.getDeclaredConstructor().newInstance()));
            } catch (Exception e) {
                throw new IllegalStateException(
                        "Failed to instantiate " + serviceClass.getSimpleName() + " class: " + className, e);
            }
        }
        return services;
    }

    /**
     * Depending on the launch mode we may need to handle the TCCL differently.
     * <p>
     * For dev mode it can change, so we don't want to capture the original TCCL (as this would be a leak). For other modes we
     * just want a fixed TCCL, and leaks are not an issue.
     *
     * @param launchMode The launch mode
     * @return The ClassLoader if we are not running in dev mode
     */
    private static Optional<ClassLoader> setupThreadFactoryTccl(VertxLaunchMode launchMode) {
        Optional<ClassLoader> nonDevModeTccl;
        if (launchMode == VertxLaunchMode.DEVELOPMENT) {
            currentDevModeNewThreadCreationClassLoader = Thread.currentThread().getContextClassLoader();
            nonDevModeTccl = Optional.empty(); //in dev mode we don't want to capture the original TCCL to stop a leak
        } else {
            nonDevModeTccl = Optional.of(Thread.currentThread().getContextClassLoader());
        }
        return nonDevModeTccl;
    }

    private static VertxThread createVertxThread(Runnable target, String name, boolean worker, long maxExecTime,
            TimeUnit maxExecTimeUnit, VertxLaunchMode launchMode, Optional<ClassLoader> nonDevModeTccl) {
        var thread = VertxThreadFactory.INSTANCE.newVertxThread(target, name, worker, maxExecTime, maxExecTimeUnit);
        if (launchMode == VertxLaunchMode.DEVELOPMENT) {
            synchronized (devModeThreads) {
                setNewThreadTccl(thread);
                devModeThreads.add(thread);
            }
        } else {
            thread.setContextClassLoader(nonDevModeTccl.get());
        }
        return thread;
    }

    /**
     * Validate and Log native transport selection.
     * <p>
     * The validation depends on the value of native-transport and native-transport-type:
     *
     * <ol>
     * <li>If native-transport is set to disabled, it will use NIO.</li>
     * <li>If native-transport is set to if-available (or a specific type is selected), and native-transport-type is set to
     * auto, it will pick the most appropriate one. If no native transport is found on the classpath, it will use NIO</li>
     * <li>If native-transport is set to required and native-transport-type selects an explicit transport, it will use
     * this transport. If not found, an exception is thrown.</li>
     * </ol>
     *
     * @param vertx the vert.x instance
     * @return the vert.x instance
     */
    private static Vertx logVertxInitialization(Vertx vertx) {
        if (buildTimeConfig == null) {
            LOGGER.debugf("Vertx has Native Transport Enabled: %s", vertx.isNativeTransportEnabled());
            return vertx;
        }

        NativeTransportType requestedType = buildTimeConfig.nativeTransportType();
        NativeTransportMode mode = buildTimeConfig.nativeTransport();
        boolean preferNative = mode != NativeTransportMode.DISABLED || requestedType != NativeTransportType.AUTO;
        boolean required = mode == NativeTransportMode.REQUIRED;

        if (!preferNative) {
            LOGGER.debugf("Vertx has Native Transport Enabled: %s", vertx.isNativeTransportEnabled());
            return vertx;
        }

        if (vertx.isNativeTransportEnabled()) {
            if (requestedType != NativeTransportType.AUTO) {
                Transport requestedTransport = switch (requestedType) {
                    case EPOLL -> Transport.EPOLL;
                    case KQUEUE -> Transport.KQUEUE;
                    case IO_URING -> Transport.IO_URING;
                    default -> null;
                };
                if (requestedTransport != null && requestedTransport.available()) {
                    LOGGER.infof("Native transport enabled: %s", requestedType.transportName);
                } else if (requestedTransport != null) {
                    // We have an explicit request for a given transport, but it's not available
                    String activeTransport = detectActiveTransportName();
                    String msg = String.format(
                            "Requested native transport '%s' but '%s' was loaded instead.",
                            requestedType.transportName, activeTransport);
                    if (required) {
                        throw new IllegalStateException(msg);
                    }
                    LOGGER.warnf(msg);
                }
            } else {
                // auto
                String activeTransport = detectActiveTransportName();
                LOGGER.infof("Native transport enabled: %s", activeTransport);
            }
        } else {
            Set<String> detected = detectedNativeTransports;
            String msg;
            if (detected.isEmpty()) {
                msg = "Native transport was requested but no native transport dependency was found. "
                        + "Add io.netty:netty-transport-native-epoll (Linux) or "
                        + "io.netty:netty-transport-native-kqueue (macOS) to your project. "
                        + "See the Native Transport Reference guide for details.";
            } else {
                Transport requestedTransport = null;
                if (requestedType != NativeTransportType.AUTO) {
                    requestedTransport = switch (requestedType) {
                        case EPOLL -> Transport.EPOLL;
                        case KQUEUE -> Transport.KQUEUE;
                        case IO_URING -> Transport.IO_URING;
                        default -> null;
                    };
                } else {
                    if (detected.contains("epoll")) {
                        requestedTransport = Transport.EPOLL;
                    } else if (detected.contains("io_uring")) {
                        requestedTransport = Transport.IO_URING;
                    }
                }

                // Prefer the transport-specific cause (more precise), fall back to Vert.x-level cause
                Throwable cause = null;
                if (requestedTransport != null) {
                    cause = requestedTransport.unavailabilityCause();
                }
                if (cause == null) {
                    cause = vertx.unavailableNativeTransportCause();
                }

                if (cause != null) {
                    msg = String.format(
                            "Native transport was requested and %s was found on the classpath, "
                                    + "but it failed to load on this platform. Cause: %s",
                            detected, cause.getMessage());
                } else {
                    msg = String.format(
                            "Native transport was requested and %s was found on the classpath, "
                                    + "but it failed to load on this platform.",
                            detected);
                }

                if (required) {
                    if (requestedTransport != null && requestedTransport.unavailabilityCause() != null) {
                        LOGGER.errorf("Unable to load native transport: " + requestedTransport.name(),
                                requestedTransport.unavailabilityCause());
                    }
                    throw new IllegalStateException(msg, cause);
                }
            }
            LOGGER.warn(msg);
        }

        return vertx;
    }

    private static String detectActiveTransportName() {
        try {
            var epoll = Transport.EPOLL;
            if (epoll != null && epoll.available()) {
                return NativeTransportType.EPOLL.transportName;
            }
        } catch (Throwable ignored) {
        }
        try {
            var kqueue = Transport.KQUEUE;
            if (kqueue != null && kqueue.available()) {
                return NativeTransportType.KQUEUE.transportName;
            }
        } catch (Throwable ignored) {
        }
        try {
            var iouring = Transport.IO_URING;
            if (iouring != null && iouring.available()) {
                return NativeTransportType.IO_URING.transportName;
            }
        } catch (Throwable ignored) {
            // Ignore the loading issue, it will be made available using `unavailableNativeTransportCause`
        }
        return "unknown";
    }

    private static VertxOptions convertToVertxOptions(VertxRuntimeConfiguration conf, VertxOptions options,
            VertxThreadPoolConfig threadPoolConfig,
            VertxShutdownContext shutdown) {

        if (!conf.useAsyncDNS()) {
            System.setProperty(SysProps.DISABLE_DNS_RESOLVER.name, "true");
        }

        // POC: AddressResolverConfiguration excluded - SmallRye Config interface
        // Will convert to subsystem config in the future
        // setAddressResolverOptions(conf, options);

        FileSystemOptions fileSystemOptions = new FileSystemOptions()
                .setFileCachingEnabled(conf.caching())
                .setClassPathResolvingEnabled(conf.classpathResolving());

        String fileCacheDir = System.getProperty(SysProps.FILE_CACHE_DIR.name);
        if (fileCacheDir == null) {
            fileCacheDir = conf.cacheDirectory().orElse(null);
        }

        if (fileCacheDir == null) {
            // If not set, make sure we can create a directory in the temp directory.
            File tmp = new File(System.getProperty("java.io.tmpdir", ".") + File.separator + VERTX_CACHE);
            boolean cacheDirRequired = conf.caching() || conf.classpathResolving();
            if (!tmp.isDirectory() && cacheDirRequired) {
                if (!tmp.mkdirs()) {
                    LOGGER.warnf("Unable to create Vert.x cache directory : %s", tmp.getAbsolutePath());
                }
                String os = System.getProperty("os.name").toLowerCase(Locale.ENGLISH);
                if (!os.contains("windows")) {
                    // Do not execute the following on Windows.
                    if (!(tmp.setReadable(true, false) && tmp.setWritable(true, false))) {
                        LOGGER.warnf("Unable to make the Vert.x cache directory (%s) world readable and writable",
                                tmp.getAbsolutePath());
                    }
                }
            }

            if (cacheDirRequired) {
                File cache = getRandomDirectory(tmp);
                LOGGER.debugf("Vert.x Cache configured to: %s", cache.getAbsolutePath());
                fileSystemOptions.setFileCacheDir(cache.getAbsolutePath());
                fileSystemOptions.setFileCacheDirAsExactPath(true);
                if (shutdown != null) {
                    shutdown.addLastShutdownTask(new Runnable() {
                        @Override
                        public void run() {
                            // Recursively delete the created directory and all the files
                            deleteDirectory(cache);
                            // We do not delete the vertx-cache directory on purpose, as it could be used concurrently by
                            // another application. In the worse case, it's just an empty directory.
                        }
                    });
                }
            }
        } else {
            fileSystemOptions.setFileCacheDir(fileCacheDir);
            fileSystemOptions.setFileCacheDirAsExactPath(true);
        }

        options.setFileSystemOptions(fileSystemOptions);
        options.setWorkerPoolSize(ExecutorRecorder.getMaxSize(threadPoolConfig));
        options.setInternalBlockingPoolSize(conf.internalBlockingPoolSize());
        blockingThreadPoolSize = conf.internalBlockingPoolSize();

        options.setBlockedThreadCheckInterval(conf.blockedThreadCheckInterval().toMillis());
        if (conf.eventLoopsPoolSize().isPresent()) {
            options.setEventLoopPoolSize(conf.eventLoopsPoolSize().getAsInt());
        } else {
            options.setEventLoopPoolSize(calculateDefaultIOThreads());
        }

        options.setMaxEventLoopExecuteTime(conf.maxEventLoopExecuteTime().toMillis());
        options.setMaxEventLoopExecuteTimeUnit(TimeUnit.MILLISECONDS);

        options.setMaxWorkerExecuteTime(conf.maxWorkerExecuteTime().toMillis());
        options.setMaxWorkerExecuteTimeUnit(TimeUnit.MILLISECONDS);

        options.setWarningExceptionTime(conf.warningExceptionTime().toNanos());

        boolean preferNative = buildTimeConfig != null
                && (buildTimeConfig.nativeTransport() != NativeTransportMode.DISABLED
                        || buildTimeConfig.nativeTransportType() != NativeTransportType.AUTO);
        options.setPreferNativeTransport(preferNative);

        options.setDisableTCCL(true);
        options.setUseDaemonThread(false);

        return options;
    }

    private static File getRandomDirectory(File tmp) {
        File cache = new File(tmp, Long.toString(new Random().nextLong()));
        if (cache.isDirectory()) {
            // Do not reuse an existing directory.
            return getRandomDirectory(tmp);
        }
        return cache;
    }

    private static int calculateDefaultIOThreads() {
        //we only allow one event loop per 10mb of ram at the most
        //it's hard to say what this number should be, but it is also obvious
        //that for constrained environments we don't want a lot of event loops
        //lets start with 10mb and adjust as needed
        //We used to recommend a default of twice the number of cores,
        //but more recent developments seem to suggest matching the number of cores 1:1
        //being a more reasonable default. It also saves memory.
        int recommended = ProcessorInfo.availableProcessors();
        long mem = Runtime.getRuntime().maxMemory();
        long memInMb = mem / (1024 * 1024);
        long maxAllowed = memInMb / 10;

        return (int) Math.max(2, Math.min(maxAllowed, recommended));
    }

    void destroy() {
        if (vertx != null && vertx.v != null) {
            // Netty attaches a ThreadLocal to the main thread that can leak the QuarkusClassLoader which can be problematic in dev or test mode
            FastThreadLocal.destroy();
            CountDownLatch latch = new CountDownLatch(1);
            AtomicReference<Throwable> problem = new AtomicReference<>();
            vertx.v.close().onComplete(new Handler<AsyncResult<Void>>() {
                @Override
                public void handle(AsyncResult<Void> ar) {
                    if (ar.failed()) {
                        problem.set(ar.cause());
                    }
                    latch.countDown();
                }
            });
            try {
                // Use configured shutdown timeout or default to 10 seconds
                long timeoutMillis = shutdownConfig.getValue().timeout()
                        .map(duration -> duration.toMillis())
                        .orElse(10000L);
                boolean completed = latch.await(timeoutMillis, TimeUnit.MILLISECONDS);
                if (!completed) {
                    LOGGER.warn("Vert.x shutdown timed out after " + timeoutMillis + "ms");
                }
                if (problem.get() != null) {
                    throw new IllegalStateException("Error when closing Vert.x instance", problem.get());
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Exception when closing Vert.x instance", e);
            }
            VertxMDC.INSTANCE.clear();
            LateBoundMDCProvider.setMDCProviderDelegate(null);
            vertx = null;
        }
    }

    // POC: AddressResolverConfiguration excluded - SmallRye Config interface
    // Method commented out, DNS resolver will use default settings for POC
    // Will convert to subsystem config in the future
    /*
    private static void setAddressResolverOptions(VertxRuntimeConfiguration conf, VertxOptions options) {
        AddressResolverConfiguration ar = conf.resolver();
        AddressResolverOptions opts = new AddressResolverOptions();
        opts.setCacheMaxTimeToLive((int) ar.cacheMaxTimeToLive().toSeconds());
        opts.setCacheMinTimeToLive((int) ar.cacheMinTimeToLive().toSeconds());
        opts.setCacheNegativeTimeToLive((int) ar.cacheNegativeTimeToLive().toSeconds());
        opts.setMaxQueries(ar.maxQueries());
        opts.setQueryTimeout(ar.queryTimeout().toMillis());
        opts.setHostsRefreshPeriod((int) ar.hostRefreshPeriod().toMillis());
        opts.setOptResourceEnabled(ar.optResourceEnabled());
        opts.setRdFlag(ar.rdFlag());
        opts.setNdots(ar.ndots());
        opts.setRoundRobinInetAddress(ar.roundRobinInetAddress());

        if (ar.hostsPath().isPresent()) {
            opts.setHostsPath(ar.hostsPath().get());
        }

        if (ar.servers().isPresent()) {
            opts.setServers(ar.servers().get());
        }

        if (ar.searchDomains().isPresent()) {
            opts.setSearchDomains(ar.searchDomains().get());
        }

        if (ar.rotateServers().isPresent()) {
            opts.setRotateServers(ar.rotateServers().get());
        }

        options.setAddressResolverOptions(opts);
    }
    */

    public Supplier<EventLoopGroup> bossSupplier() {
        return new Supplier<EventLoopGroup>() {
            @Override
            public EventLoopGroup get() {
                vertx.get();
                return ((VertxImpl) vertx.v).acceptorEventLoopGroup();
            }
        };
    }

    public Supplier<EventLoopGroup> mainSupplier() {
        return new Supplier<EventLoopGroup>() {
            @Override
            public EventLoopGroup get() {
                return ((VertxImpl) vertx.v).nettyEventLoopGroup();
            }
        };
    }

    public Supplier<Integer> calculateEventLoopThreads() {
        int threads;
        if (vertxConfig.getValue().eventLoopsPoolSize().isPresent()) {
            threads = vertxConfig.getValue().eventLoopsPoolSize().getAsInt();
        } else {
            threads = calculateDefaultIOThreads();
        }
        return new Supplier<Integer>() {
            @Override
            public Integer get() {
                return threads;
            }
        };
    }

    public ThreadFactory createThreadFactory(VertxLaunchMode launchMode) {
        Optional<ClassLoader> nonDevModeTccl = setupThreadFactoryTccl(launchMode);
        AtomicInteger threadCount = new AtomicInteger(0);
        return new ThreadFactory() {
            @Override
            public Thread newThread(Runnable runnable) {
                VertxThread thread = createVertxThread(runnable,
                        "executor-thread-" + threadCount.getAndIncrement(), true, 0, null, launchMode, nonDevModeTccl);
                thread.setDaemon(true);
                return thread;
            }
        };
    }

    // POC: QuarkusJacksonFactory removed - Quarkus-specific Jackson integration
    // WildFly has its own Jackson subsystem, doesn't need Quarkus factory
    /*
    public void resetMapper(VertxShutdownContext shutdown) {
        shutdown.addShutdownTask(new Runnable() {
            @Override
            public void run() {
                QuarkusJacksonFactory.reset();
            }
        });
    }
    */

    private static void setNewThreadTccl(VertxThread thread) {
        ClassLoader cl = VertxCoreRecorder.currentDevModeNewThreadCreationClassLoader;
        if (cl == null) {
            //can happen if a thread is created after shutdown is initiated
            //should be super rare, but might as well handle it properly
            cl = VertxCoreRecorder.class.getClassLoader();
        }
        thread.setContextClassLoader(cl);
    }

    // POC: Arc and VertxCurrentContextFactory removed - Arc-specific
    // Will use Weld's context mechanism in the future
    /*
    public RuntimeValue<List<String>> getIgnoredArcContextKeysSupplier() {
        final VertxCurrentContextFactory currentContextFactory = (VertxCurrentContextFactory) Arc.container()
                .getCurrentContextFactory();
        return new RuntimeValue<>(currentContextFactory.keys());
    }
    */

    // POC: Context handler removed - uses VertxContext.localContextData() which requires newer API
    // Current smallrye-common-vertx in WildFly doesn't have PARENT_CONTEXT_LOCAL
    // Will revisit in the future when integrating with Weld
    /*
    public ContextHandler<Object> executionContextHandler(List<RuntimeValue<List<String>>> ignoredKeysSuppliers) {
        final List<String> ignoredKeys;
        if (ignoredKeysSuppliers.isEmpty()) {
            ignoredKeys = null;
        } else {
            ignoredKeys = new ArrayList<>();
            for (RuntimeValue<List<String>> ignoredKeysSupplier : ignoredKeysSuppliers) {
                ignoredKeys.addAll(ignoredKeysSupplier.getValue());
            }
        }
        return new ContextHandler<Object>() {
            @Override
            public Object captureContext() {
                io.vertx.core.Context ctx = Vertx.currentContext();
                if (ctx == null) {
                    return null;
                }
                // Snapshot local context data and MDC at capture time (on the submitting
                // thread) so that concurrent modifications to the original context after
                // submission don't affect the dispatched task.
                ConcurrentHashMap<String, Object> localSnapshot = new ConcurrentHashMap<>(
                        VertxContext.localContextData(ctx));
                ConcurrentHashMap<String, Object> mdcSnapshot = new ConcurrentHashMap<>(
                        VertxMDC.MDC_LOCAL.get(ctx, ConcurrentHashMap::new));
                return new Object[] { ctx, localSnapshot, mdcSnapshot };
            }

            @Override
            public void runWith(Runnable task, Object context) {
                if (context == null) {
                    task.run();
                    return;
                }
                Object[] captured = (Object[]) context;
                ContextInternal vertxContext = (ContextInternal) captured[0];
                ConcurrentHashMap<String, Object> localSnapshot = (ConcurrentHashMap<String, Object>) captured[1];
                ConcurrentHashMap<String, Object> mdcSnapshot = (ConcurrentHashMap<String, Object>) captured[2];

                ContextInternal currentContext = (ContextInternal) Vertx.currentContext();
                if (vertxContext != currentContext) {
                    // Each dispatched task gets its own duplicate context to prevent
                    // concurrent threads from clobbering each other's local context data
                    ContextInternal taskContext = vertxContext.duplicate();
                    VertxContext.localContextData(taskContext).putAll(localSnapshot);
                    VertxMDC.MDC_LOCAL.get(taskContext, ConcurrentHashMap::new).putAll(mdcSnapshot);

                    if (ignoredKeys != null && containsIgnoredKey(ignoredKeys, localSnapshot)) {
                        ignoredKeys.forEach(VertxContext.localContextData(taskContext)::remove);
                    }
                    VertxContextSafetyToggle.setContextSafe(taskContext, true);
                    taskContext.beginDispatch();
                    try {
                        task.run();
                    } finally {
                        taskContext.endDispatch(currentContext);
                    }
                } else {
                    task.run();
                }
            }

            private boolean containsIgnoredKey(List<String> keys, Map<String, Object> localContextData) {
                if (keys.isEmpty()) {
                    return false;
                }
                if (keys.size() == 1) {
                    // Very often there will be only one key used
                    return localContextData.containsKey(keys.get(0));
                } else {
                    for (String key : keys) {
                        if (localContextData.containsKey(key)) {
                            return true;
                        }
                    }
                }
                return false;
            }
        };
    }
    */

    // POC: recoverFailedStart removed - used for dev mode hot reload
    // WildFly doesn't have Quarkus dev mode, not needed
    /*
    public static Supplier<Vertx> recoverFailedStart(VertxConfiguration config, ThreadPoolConfig threadPoolConfig) {
        return vertx = new VertxSupplier(VertxLaunchMode.DEVELOPMENT, config, Collections.emptyList(), Collections.emptyList(),
                threadPoolConfig, null, List.of(),
                List.of());

    }
    */

    public void configureQuarkusLoggerFactory() {
        String loggerClassName = System.getProperty(LOGGER_FACTORY_NAME_SYS_PROP);
        if (loggerClassName == null) {
            System.setProperty(LOGGER_FACTORY_NAME_SYS_PROP, VertxLogDelegateFactory.class.getName());
        }
    }

    static class VertxSupplier implements Supplier<Vertx> {
        final VertxLaunchMode launchMode;
        final VertxRuntimeConfiguration config;
        final VertxCustomizer customizer;
        final VertxThreadPoolConfig threadPoolConfig;
        final VertxShutdownContext shutdown;
        final List<String> vertxServiceProviderClassNames;
        final List<String> verticleFactoryClassNames;
        Vertx v;

        VertxSupplier(VertxLaunchMode launchMode, VertxRuntimeConfiguration config,
                List<Consumer<VertxBootstrap>> bootstrapCustomizers,
                List<Consumer<VertxOptions>> optionCustomizers,
                VertxThreadPoolConfig threadPoolConfig,
                VertxShutdownContext shutdown,
                List<String> vertxServiceProviderClassNames, List<String> verticleFactoryClassNames) {
            this.launchMode = launchMode;
            this.config = config;
            this.customizer = new VertxCustomizer(bootstrapCustomizers, optionCustomizers);
            this.threadPoolConfig = threadPoolConfig;
            this.shutdown = shutdown;
            this.vertxServiceProviderClassNames = vertxServiceProviderClassNames;
            this.verticleFactoryClassNames = verticleFactoryClassNames;
        }

        @Override
        public synchronized Vertx get() {
            if (v == null) {
                v = initialize(config, customizer, threadPoolConfig, shutdown, launchMode, vertxServiceProviderClassNames,
                        verticleFactoryClassNames);
            }
            return v;
        }
    }

    // POC Note: VertxCustomizer moved to separate class
    // See: org.wildfly.vertx.core.runtime.VertxCustomizer

    public static void setWebDeploymentId(String webDeploymentId) {
        VertxCoreRecorder.webDeploymentId = webDeploymentId;
    }

    private static void deleteDirectory(File directory) {
        File[] children = directory.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteDirectory(child);
            }
        }
        directory.delete();
    }

    // POC: VertxTimerAwareScheduledExecutorService removed - depends on excluded util class
    // May adapt if needed in the future
    /*
    public void wrapMainExecutorForMutiny(ScheduledExecutorService service) {
        VertxTimerAwareScheduledExecutorService wrapper = new VertxTimerAwareScheduledExecutorService(service);
        Infrastructure.setDefaultExecutor(wrapper, false);
    }
    */
}
