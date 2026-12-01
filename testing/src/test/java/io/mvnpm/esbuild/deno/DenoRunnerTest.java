package io.mvnpm.esbuild.deno;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

import io.mvnpm.esbuild.BundlingException;
import io.mvnpm.esbuild.model.BundleOptions;

public class DenoRunnerTest {

    @Test
    void shouldSucceedWhenProcessExitsSlowlyWithinExitTimeout() {
        final SlowExitProcess process = new SlowExitProcess(300, 0);

        final ScriptLog log = DenoRunner.waitForExit(process, 10, 5000);

        assertTrue(log.toString().contains("done"), "log should contain the process output");
    }

    @Test
    void shouldFailWithClearMessageWhenProcessDoesNotExitWithinExitTimeout() {
        final SlowExitProcess process = new SlowExitProcess(2000, 0);

        final BundlingException e = assertThrows(BundlingException.class,
                () -> DenoRunner.waitForExit(process, 10, 50));

        assertTrue(e.getMessage().contains("did not exit within 50 ms"), e.getMessage());
        assertTrue(process.destroyed, "process should be destroyed when it did not exit in time");
    }

    @Test
    void shouldFailWhenProcessExitsWithNonZeroCode() {
        final SlowExitProcess process = new SlowExitProcess(0, 1);

        final BundlingException e = assertThrows(BundlingException.class,
                () -> DenoRunner.waitForExit(process, 10, 5000));

        assertEquals("EsBuild Bundling failed", e.getMessage());
    }

    @Test
    void shouldConfigureExitTimeoutThroughBundleOptions() {
        assertEquals(BundleOptions.DEFAULT_EXIT_TIMEOUT_MILLIS, BundleOptions.builder().build().exitTimeoutMillis());

        final BundleOptions options = BundleOptions.builder().withExitTimeout(30_000).build();
        assertEquals(30_000, options.exitTimeoutMillis());
        assertEquals(30_000, options.edit().build().exitTimeoutMillis());

        assertThrows(IllegalArgumentException.class, () -> BundleOptions.builder().withExitTimeout(-1));
    }

    /**
     * A fake process whose output ends immediately but which only exits after a delay,
     * like Deno on a busy machine.
     */
    static class SlowExitProcess extends Process {
        private final long exitAtNanos;
        private final int exitCode;
        private final InputStream out = new ByteArrayInputStream("done\n".getBytes(StandardCharsets.UTF_8));
        volatile boolean destroyed;

        SlowExitProcess(long exitDelayMillis, int exitCode) {
            this.exitAtNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(exitDelayMillis);
            this.exitCode = exitCode;
        }

        private boolean exited() {
            return destroyed || System.nanoTime() >= exitAtNanos;
        }

        @Override
        public OutputStream getOutputStream() {
            return OutputStream.nullOutputStream();
        }

        @Override
        public InputStream getInputStream() {
            return out;
        }

        @Override
        public InputStream getErrorStream() {
            return InputStream.nullInputStream();
        }

        @Override
        public int waitFor() throws InterruptedException {
            while (!exited()) {
                Thread.sleep(5);
            }
            return exitValue();
        }

        @Override
        public boolean waitFor(long timeout, TimeUnit unit) throws InterruptedException {
            final long deadline = System.nanoTime() + unit.toNanos(timeout);
            while (!exited()) {
                if (System.nanoTime() >= deadline) {
                    return false;
                }
                Thread.sleep(5);
            }
            return true;
        }

        @Override
        public int exitValue() {
            if (!exited()) {
                throw new IllegalThreadStateException("process hasn't exited");
            }
            return destroyed ? 137 : exitCode;
        }

        @Override
        public boolean isAlive() {
            return !exited();
        }

        @Override
        public void destroy() {
            destroyed = true;
        }

        @Override
        public Process destroyForcibly() {
            destroyed = true;
            return this;
        }
    }
}
