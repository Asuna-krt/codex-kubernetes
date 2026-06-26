package com.course.cicd.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.course.cicd.config.CourseProperties;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CommandRunnerTest {
    @TempDir
    Path tempDir;

    @Test
    void runStreamsCommandOutputToConsumer() throws Exception {
        CourseProperties properties = new CourseProperties();
        properties.setCommandTimeoutMinutes(1);
        CommandRunner commandRunner = new CommandRunner(properties);
        StringBuilder streamedOutput = new StringBuilder();

        CommandRunner.CommandResult result = commandRunner.run(
                List.of("cmd", "/c", "echo hello"),
                tempDir,
                streamedOutput::append
        );

        assertThat(result.success()).isTrue();
        assertThat(result.output()).contains("hello");
        assertThat(streamedOutput).hasToString(result.output());
    }
}
