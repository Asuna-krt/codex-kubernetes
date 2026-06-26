package com.course.cicd.dto;

import com.course.cicd.domain.DeployTask;
import com.course.cicd.domain.TaskStatus;
import java.time.Instant;

public final class TaskDtos {
    private TaskDtos() {
    }

    public record TaskResponse(
            Long id,
            String originalFilename,
            String imageName,
            String k8sResourceName,
            TaskStatus status,
            String serviceUrl,
            String buildLog,
            String deployLog,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static TaskResponse from(DeployTask task) {
            return new TaskResponse(
                    task.getId(),
                    task.getOriginalFilename(),
                    task.getImageName(),
                    task.getK8sResourceName(),
                    task.getStatus(),
                    task.getServiceUrl(),
                    task.getBuildLog(),
                    task.getDeployLog(),
                    task.getCreatedAt(),
                    task.getUpdatedAt()
            );
        }
    }
}
