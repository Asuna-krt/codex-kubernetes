package com.course.cicd.service;

import com.course.cicd.config.CourseProperties;
import com.course.cicd.domain.DeployTask;
import com.course.cicd.domain.User;
import com.course.cicd.repository.DeployTaskRepository;
import com.course.cicd.repository.UserRepository;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@Service
public class TaskService {
    private final DeployTaskRepository taskRepository;
    private final UserRepository userRepository;
    private final CourseProperties properties;
    private final TaskProcessor taskProcessor;

    public TaskService(
            DeployTaskRepository taskRepository,
            UserRepository userRepository,
            CourseProperties properties,
            TaskProcessor taskProcessor
    ) {
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.properties = properties;
        this.taskProcessor = taskProcessor;
    }

    @Transactional
    public DeployTask createTask(Long userId, MultipartFile file) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("上传文件不能为空");
        }
        String filename = file.getOriginalFilename() == null ? "source.zip" : file.getOriginalFilename();
        if (!filename.toLowerCase().endsWith(".zip")) {
            throw new IllegalArgumentException("仅支持上传 .zip 压缩包");
        }
        User user = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("用户不存在"));
        DeployTask task = new DeployTask();
        task.setUser(user);
        task.setOriginalFilename(filename);
        taskRepository.save(task);
        String resourceName = "user-" + user.getId() + "-task-" + task.getId();
        task.setK8sResourceName(resourceName);
        task.setImageName(properties.getRegistry() + "/" + properties.getImagePrefix() + ":" + task.getId());
        taskRepository.save(task);
        Path archive = saveArchive(task.getId(), file);
        runAfterCommit(() -> taskProcessor.processTask(task.getId(), archive));
        return task;
    }

    @Transactional(readOnly = true)
    public List<DeployTask> listUserTasks(Long userId) {
        return taskRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public DeployTask getUserTask(Long userId, Long taskId) {
        return taskRepository.findByIdAndUserId(taskId, userId)
                .orElseThrow(() -> new IllegalArgumentException("任务不存在"));
    }

    private Path saveArchive(Long taskId, MultipartFile file) {
        try {
            Path taskRoot = Path.of(properties.getUploadRoot(), String.valueOf(taskId));
            Files.createDirectories(taskRoot);
            Path archive = taskRoot.resolve("source.zip");
            file.transferTo(archive);
            return archive;
        } catch (IOException ex) {
            throw new IllegalArgumentException("保存上传文件失败: " + ex.getMessage());
        }
    }

    private void runAfterCommit(Runnable action) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            action.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                action.run();
            }
        });
    }
}
