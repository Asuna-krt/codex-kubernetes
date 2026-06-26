package com.course.cicd.controller;

import com.course.cicd.dto.TaskDtos.TaskResponse;
import com.course.cicd.security.AuthInterceptor;
import com.course.cicd.security.CurrentUser;
import com.course.cicd.service.TaskService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {
    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @PostMapping("/upload")
    public ResponseEntity<TaskResponse> upload(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        CurrentUser user = currentUser(request);
        return ResponseEntity.ok(TaskResponse.from(taskService.createTask(user.id(), file)));
    }

    @GetMapping
    public ResponseEntity<List<TaskResponse>> list(HttpServletRequest request) {
        CurrentUser user = currentUser(request);
        return ResponseEntity.ok(taskService.listUserTasks(user.id()).stream().map(TaskResponse::from).toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<TaskResponse> detail(@PathVariable Long id, HttpServletRequest request) {
        CurrentUser user = currentUser(request);
        return ResponseEntity.ok(TaskResponse.from(taskService.getUserTask(user.id(), id)));
    }

    private CurrentUser currentUser(HttpServletRequest request) {
        return (CurrentUser) request.getAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE);
    }
}
