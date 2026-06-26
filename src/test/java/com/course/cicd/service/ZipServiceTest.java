package com.course.cicd.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ZipServiceTest {
    private final ZipService zipService = new ZipService();

    @TempDir
    Path tempDir;

    @Test
    void extractAllowsZipWithTopLevelDirectory() throws Exception {
        Path archive = tempDir.resolve("source.zip");
        writeZip(archive,
                new ZipEntryContent("codex-kubernetes/", null),
                new ZipEntryContent("codex-kubernetes/Dockerfile", "FROM nginx:alpine\n"));

        Path targetDirectory = tempDir.resolve("workspace").resolve("source");
        zipService.extract(archive, targetDirectory);

        assertThat(targetDirectory.resolve("codex-kubernetes").resolve("Dockerfile"))
                .hasContent("FROM nginx:alpine\n");
    }

    @Test
    void extractRejectsEntryOutsideTargetDirectory() throws Exception {
        Path archive = tempDir.resolve("source.zip");
        writeZip(archive, new ZipEntryContent("../evil.txt", "bad"));

        Path targetDirectory = tempDir.resolve("workspace").resolve("source");

        assertThatThrownBy(() -> zipService.extract(archive, targetDirectory))
                .isInstanceOf(IOException.class)
                .hasMessageContaining("压缩包包含非法路径");
    }

    private void writeZip(Path archive, ZipEntryContent... contents) throws IOException {
        try (ZipOutputStream outputStream = new ZipOutputStream(Files.newOutputStream(archive))) {
            for (ZipEntryContent content : contents) {
                outputStream.putNextEntry(new ZipEntry(content.name()));
                if (content.value() != null) {
                    outputStream.write(content.value().getBytes(StandardCharsets.UTF_8));
                }
                outputStream.closeEntry();
            }
        }
    }

    private record ZipEntryContent(String name, String value) {
    }
}
