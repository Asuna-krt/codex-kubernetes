package com.course.cicd.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.springframework.stereotype.Service;

@Service
public class ZipService {
    public void extract(Path archive, Path targetDirectory) throws IOException {
        if (Files.exists(targetDirectory)) {
            try (var paths = Files.walk(targetDirectory)) {
                paths.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
            }
        }
        Path targetRoot = targetDirectory.toAbsolutePath().normalize();
        Files.createDirectories(targetRoot);
        try (ZipInputStream zipInputStream = new ZipInputStream(Files.newInputStream(archive))) {
            ZipEntry entry;
            while ((entry = zipInputStream.getNextEntry()) != null) {
                Path destination = targetRoot.resolve(entry.getName()).normalize();
                if (!destination.startsWith(targetRoot)) {
                    throw new IOException("压缩包包含非法路径: " + entry.getName());
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(destination);
                } else {
                    Files.createDirectories(destination.getParent());
                    Files.copy(zipInputStream, destination);
                }
            }
        }
    }

    public Path findDockerfile(Path sourceDirectory) throws IOException {
        try (var paths = Files.walk(sourceDirectory, 3)) {
            return paths.filter(path -> path.getFileName().toString().equals("Dockerfile"))
                    .findFirst()
                    .orElse(null);
        }
    }
}
