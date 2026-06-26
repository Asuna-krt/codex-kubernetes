package com.course.cicd.service;

import com.course.cicd.domain.DeployTask;
import com.course.cicd.domain.TaskStatus;
import com.course.cicd.repository.DeployTaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaskLogService {
    private final DeployTaskRepository taskRepository;

    public TaskLogService(DeployTaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    @Transactional
    public void updateStatus(Long taskId, TaskStatus status, String buildLog, String deployLog, String serviceUrl) {
        DeployTask task = taskRepository.findById(taskId).orElseThrow();
        task.setStatus(status);
        if (buildLog != null) {
            task.setBuildLog(task.getBuildLog() + buildLog);
        }
        if (deployLog != null) {
            task.setDeployLog(task.getDeployLog() + deployLog);
        }
        if (serviceUrl != null) {
            task.setServiceUrl(serviceUrl);
        }
    }

    @Transactional
    public void appendBuildLog(Long taskId, String log) {
        DeployTask task = taskRepository.findById(taskId).orElseThrow();
        task.setBuildLog(task.getBuildLog() + log);
    }

    @Transactional
    public void appendDeployLog(Long taskId, String log) {
        DeployTask task = taskRepository.findById(taskId).orElseThrow();
        task.setDeployLog(task.getDeployLog() + log);
    }
}
