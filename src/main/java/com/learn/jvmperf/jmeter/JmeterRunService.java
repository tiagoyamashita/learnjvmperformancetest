package com.learn.jvmperf.jmeter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class JmeterRunService implements JmeterRunner {

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());

    private final Path projectRoot = Path.of(System.getProperty("user.dir"));
    private final Path testPlan;
    private final Path resultsDir;
    private final String jmeterCommand;
    private final boolean windows = System.getProperty("os.name", "").toLowerCase().contains("win");

    private final AtomicReference<JmeterRunState> state = new AtomicReference<>(JmeterRunState.idle());

    public JmeterRunService(
            @Value("${app.jmeter.command}") String jmeterCommand,
            @Value("${app.jmeter.test-plan}") String testPlan,
            @Value("${app.jmeter.results-dir}") String resultsDir) {
        this.jmeterCommand = jmeterCommand;
        this.testPlan = projectRoot.resolve(testPlan);
        this.resultsDir = projectRoot.resolve(resultsDir);
    }

    @Override
    public JmeterRunState getState() {
        return state.get();
    }

    @Override
    public synchronized JmeterRunState startRun() {
        JmeterRunState current = state.get();
        if (current.status() == JmeterRunStatus.RUNNING) {
            return current;
        }

        if (!Files.exists(testPlan)) {
            JmeterRunState failed = new JmeterRunState(
                    JmeterRunStatus.FAILED,
                    null,
                    TIME_FORMAT.format(Instant.now()),
                    -1,
                    "Test plan not found: " + testPlan,
                    "",
                    false
            );
            state.set(failed);
            return failed;
        }

        String startedAt = TIME_FORMAT.format(Instant.now());
        state.set(new JmeterRunState(
                JmeterRunStatus.RUNNING,
                startedAt,
                null,
                -1,
                "JMeter is running…",
                "",
                false
        ));

        Thread.ofVirtual().name("jmeter-runner").start(this::executeJmeter);
        return state.get();
    }

    private void executeJmeter() {
        StringBuilder log = new StringBuilder();
        Path jtlFile = resultsDir.resolve("results.jtl");
        Path htmlReportDir = resultsDir.resolve("html-report");

        try {
            Files.createDirectories(resultsDir);
            Files.deleteIfExists(jtlFile);
            cleanDirectory(htmlReportDir);

            List<String> command = buildCommand(jtlFile, htmlReportDir);
            log.append("Command: ").append(String.join(" ", command)).append('\n');

            ProcessBuilder processBuilder = new ProcessBuilder(command);
            processBuilder.directory(projectRoot.toFile());
            processBuilder.redirectErrorStream(true);

            Process process = processBuilder.start();
            appendProcessOutput(process, log);

            int exitCode = process.waitFor();
            boolean reportReady = Files.exists(htmlReportDir.resolve("index.html"));
            String finishedAt = TIME_FORMAT.format(Instant.now());

            JmeterRunStatus status = exitCode == 0 ? JmeterRunStatus.COMPLETED : JmeterRunStatus.FAILED;
            String message = switch (status) {
                case COMPLETED -> "Load test finished successfully";
                case FAILED -> "JMeter exited with code " + exitCode;
                case IDLE, RUNNING -> throw new IllegalStateException("Unexpected status: " + status);
            };

            state.set(new JmeterRunState(
                    status,
                    state.get().startedAt(),
                    finishedAt,
                    exitCode,
                    message,
                    log.toString(),
                    reportReady
            ));
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            log.append("\nError: interrupted");
            state.set(failedState(log, "JMeter run was interrupted"));
        } catch (IOException exception) {
            log.append("\nError: ").append(exception.getMessage());
            state.set(failedState(log, "Failed to start JMeter. Is it installed and on PATH?"));
        }
    }

    private JmeterRunState failedState(StringBuilder log, String message) {
        return new JmeterRunState(
                JmeterRunStatus.FAILED,
                state.get().startedAt(),
                TIME_FORMAT.format(Instant.now()),
                -1,
                message,
                log.toString(),
                false
        );
    }

    private List<String> buildCommand(Path jtlFile, Path htmlReportDir) {
        List<String> jmeterArgs = List.of(
                jmeterCommand,
                "-n",
                "-t", testPlan.toString(),
                "-l", jtlFile.toString(),
                "-e",
                "-o", htmlReportDir.toString()
        );

        if (windows) {
            List<String> command = new ArrayList<>();
            command.add("cmd.exe");
            command.add("/c");
            command.addAll(jmeterArgs);
            return command;
        }
        return jmeterArgs;
    }

    private void appendProcessOutput(Process process, StringBuilder log) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                log.append(line).append('\n');
                updateRunningLog(log.toString());
            }
        }
    }

    private void updateRunningLog(String log) {
        JmeterRunState current = state.get();
        if (current.status() != JmeterRunStatus.RUNNING) {
            return;
        }
        state.set(new JmeterRunState(
                current.status(),
                current.startedAt(),
                current.finishedAt(),
                current.exitCode(),
                current.message(),
                log,
                current.reportReady()
        ));
    }

    private void cleanDirectory(Path directory) throws IOException {
        if (!Files.exists(directory)) {
            return;
        }
        try (var paths = Files.walk(directory)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.delete(path);
                } catch (IOException ignored) {
                    // Best effort cleanup before JMeter regenerates the report.
                }
            });
        }
    }
}
