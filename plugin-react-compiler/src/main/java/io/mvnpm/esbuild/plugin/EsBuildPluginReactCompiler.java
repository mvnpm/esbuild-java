package io.mvnpm.esbuild.plugin;

import io.mvnpm.esbuild.model.EsBuildPlugin;

public final class EsBuildPluginReactCompiler implements EsBuildPlugin {
    @Override
    public String name() {
        return "react-compiler";
    }

    @Override
    public String importScript() {
        // language=JavaScript
        return """
                import { createRequire as createReactRequire } from 'node:module';
                import { readFile as readReactSource } from 'node:fs/promises';
                const reactRequire = createReactRequire(import.meta.url);
                const reactBabel = reactRequire('@babel/core');
                const reactCompiler = reactRequire('babel-plugin-react-compiler').default;
                """;
    }

    @Override
    public String configurePlugin() {
        // language=JavaScript
        return """
                (function (config) {
                    config.plugins.push({
                        name: 'react-compiler',
                        setup(build) {
                            build.onLoad({namespace: 'file', filter: /\\.jsx$/}, async ({path}) => {
                                if (path.replaceAll('\\\\', '/').includes('/node_modules/')) return;
                                const result = reactBabel.transformSync(await readReactSource(path, 'utf8'), {
                                    filename: path,
                                    babelrc: false,
                                    configFile: false,
                                    parserOpts: {plugins: ['jsx']},
                                    plugins: [[reactCompiler, {target: '19'}]],
                                    sourceMaps: 'inline'
                                });
                                return {contents: result.code, loader: 'jsx'};
                            });
                        }
                    });
                    return config;
                })
                """;
    }
}
