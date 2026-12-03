package io.mvnpm.esbuild.model;

import java.nio.file.Path;
import java.util.List;

public record BundleOptions(
        List<EntryPoint> entries,
        List<WebDependency> dependencies,
        EsBuildConfig esBuildConfig,
        List<EsBuildPlugin> plugins,
        boolean debugBuild,
        long timeoutSeconds,
        long exitTimeoutMillis,
        Path workDir,
        Path nodeModulesDir) {

    public static final String NODE_MODULES = "node_modules";

    /**
     * Default time to wait for the Deno process to exit once its output has ended.
     * The wait returns as soon as the process exits, so this only matters on slow or busy machines.
     */
    public static final long DEFAULT_EXIT_TIMEOUT_MILLIS = 30000;

    public BundleOptions(BundleOptionsBuilder builder) {
        this(builder.entries, builder.dependencies, builder.esBuildConfig, builder.plugins, builder.debugBuild,
                builder.timeoutSeconds,
                builder.exitTimeoutMillis,
                builder.workDir,
                builder.nodeModulesDir);
    }

    public boolean hasWorkDir() {
        return workDir == null;
    }

    public static BundleOptionsBuilder builder() {
        return new BundleOptionsBuilder();
    }

    public BundleOptionsBuilder edit() {
        return builder()
                .withEntries(entries)
                .withDependencies(dependencies)
                .withEsConfig(esBuildConfig)
                .withPlugins(plugins)
                .debugBuild(debugBuild)
                .withTimeout(timeoutSeconds)
                .withExitTimeout(exitTimeoutMillis)
                .withWorkDir(workDir)
                .withNodeModulesDir(nodeModulesDir);

    }

}
