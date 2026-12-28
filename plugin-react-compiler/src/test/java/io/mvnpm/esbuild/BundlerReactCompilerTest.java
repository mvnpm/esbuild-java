package io.mvnpm.esbuild;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import io.mvnpm.esbuild.model.BundleOptions;
import io.mvnpm.esbuild.model.DevResult;
import io.mvnpm.esbuild.model.EsBuildConfig;
import io.mvnpm.esbuild.plugin.EsBuildPluginReactCompiler;

class BundlerReactCompilerTest {
    @TempDir
    Path root;

    private BundleOptions options() {
        return BundleOptions.builder().withWorkDir(root)
                .withEsConfig(EsBuildConfig.builder().entryNames("[name]").addExternal("react").build())
                .addPlugin(new EsBuildPluginReactCompiler())
                .addEntryPoint("app.jsx").build();
    }

    @Test
    void rebuildsJsxInDevMode() throws IOException {
        Path source = root.resolve("app.jsx");
        Files.writeString(source, "export function Greeting() { return <strong>First</strong>; }");
        try (DevResult dev = Bundler.dev(options(), true)) {
            dev.process().build();
            Path bundle = root.resolve("dist/app.js");
            assertTrue(Files.readString(bundle).contains("First"));
            Files.writeString(source, "export function Greeting() { return <strong>Second</strong>; }");
            dev.process().build();
            String updated = Files.readString(bundle);
            assertTrue(updated.contains("Second"));
            assertFalse(updated.contains("First"));
            assertTrue(updated.contains("react/compiler-runtime"));
        }
    }

    @Test
    void reportsMissingBabel() throws IOException {
        Files.writeString(root.resolve("app.jsx"), "export function Greeting() { return <strong>Hello</strong>; }");
        Path modules = root.resolve("node_modules");
        Bundler.install(modules, java.util.List.of());
        Files.move(modules.resolve("@babel/core"), root.resolve("excluded-core"));
        BundlingException failure = assertThrows(BundlingException.class, () -> Bundler.bundle(options(), false));
        assertTrue(failure.logs().toString().contains("@babel/core"), failure.logs()::toString);
    }

    @Test
    void skipsDependencies() throws IOException {
        Files.writeString(root.resolve("app.jsx"), "export { Greeting } from './vendor/node_modules/example/Greeting.jsx';");
        Path dependency = Files.createDirectories(root.resolve("vendor/node_modules/example"));
        Files.writeString(dependency.resolve("Greeting.jsx"), "export function Greeting() { return <strong>Hello</strong>; }");
        Bundler.bundle(options(), true);
        String bundle = Files.readString(root.resolve("dist/app.js"));
        assertTrue(bundle.contains("Hello"));
        assertFalse(bundle.contains("react/compiler-runtime"));
    }
}
