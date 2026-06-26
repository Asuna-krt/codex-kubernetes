package com.course.cicd.service;

import com.course.cicd.config.CourseProperties;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import org.springframework.stereotype.Component;

@Component
public class CommandRunner {
    private final CourseProperties properties;

    public CommandRunner(CourseProperties properties) {
        this.properties = properties;
    }

    public CommandResult run(List<String> command, Path workingDirectory) throws Exception {
        return run(command, workingDirectory, null);
    }

    public CommandResult run(List<String> command, Path workingDirectory, Consumer<String> outputConsumer) throws Exception {
        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(workingDirectory.toFile());
        builder.redirectErrorStream(true);
        Process process = builder.start();
        StringBuilder output = new StringBuilder();
        ExecutorService outputReader = Executors.newSingleThreadExecutor();
        try {
            Future<?> readerTask = outputReader.submit(() -> readOutput(process, output, outputConsumer));
            Duration timeout = Duration.ofMinutes(properties.getCommandTimeoutMinutes());
            boolean finished = process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS);
            if (!finished) {
                process.destroyForcibly();
                readerTask.cancel(true);
                appendOutput(output, "\n命令执行超时: " + timeout.toMinutes() + " 分钟", outputConsumer);
                return new CommandResult(-1, output.toString());
            }
            readerTask.get(5, TimeUnit.SECONDS);
            return new CommandResult(process.exitValue(), output.toString());
        } finally {
            outputReader.shutdownNow();
        }
    }

    private void readOutput(Process process, StringBuilder output, Consumer<String> outputConsumer) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                appendOutput(output, line + System.lineSeparator(), outputConsumer);
            }
        } catch (Exception ex) {
            appendOutput(output, "读取命令输出失败: " + ex.getMessage() + System.lineSeparator(), outputConsumer);
        }
    }

    private void appendOutput(StringBuilder output, String text, Consumer<String> outputConsumer) {
        output.append(text);
        if (outputConsumer != null) {
            outputConsumer.accept(text);
        }
    }

    public record CommandResult(int exitCode, String output) {
        public boolean success() {
            return exitCode == 0;
        }
    }
}
