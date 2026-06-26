package com.course.cicd.repository;

import com.course.cicd.domain.DeployTask;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeployTaskRepository extends JpaRepository<DeployTask, Long> {
    List<DeployTask> findByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<DeployTask> findByIdAndUserId(Long id, Long userId);
}
