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
import org.springframework.stereotype.Component;

@Component
public class CommandRunner {
    private final CourseProperties properties;

    public CommandRunner(CourseProperties properties) {
        this.properties = properties;
    }

    public CommandResult run(List<String> command, Path workingDirectory) throws Exception {
        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(workingDirectory.toFile());
        builder.redirectErrorStream(true);
        Process process = builder.start();
        StringBuilder output = new StringBuilder();
        ExecutorService outputReader = Executors.newSingleThreadExecutor();
        try {
            Future<?> readerTask = outputReader.submit(() -> readOutput(process, output));
            Duration timeout = Duration.ofMinutes(properties.getCommandTimeoutMinutes());
            boolean finished = process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS);
            if (!finished) {
                process.destroyForcibly();
                readerTask.cancel(true);
                return new CommandResult(-1, output + "\n命令执行超时: " + timeout.toMinutes() + " 分钟");
            }
            readerTask.get(5, TimeUnit.SECONDS);
            return new CommandResult(process.exitValue(), output.toString());
        } finally {
            outputReader.shutdownNow();
        }
    }

    private void readOutput(Process process, StringBuilder output) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append(System.lineSeparator());
            }
        } catch (Exception ex) {
            output.append("读取命令输出失败: ").append(ex.getMessage()).append(System.lineSeparator());
        }
    }

    public record CommandResult(int exitCode, String output) {
        public boolean success() {
            return exitCode == 0;
        }
    }
}
