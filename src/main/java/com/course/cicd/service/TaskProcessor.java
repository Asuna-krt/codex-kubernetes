package com.course.cicd.service;

import com.course.cicd.config.CourseProperties;
import com.course.cicd.domain.DeployTask;
import com.course.cicd.domain.TaskStatus;
import com.course.cicd.repository.DeployTaskRepository;
import com.course.cicd.service.CommandRunner.CommandResult;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class TaskProcessor {
    private final DeployTaskRepository taskRepository;
    private final ZipService zipService;
    private final CommandRunner commandRunner;
    private final CourseProperties properties;
    private final TaskLogService taskLogService;

    public TaskProcessor(
            DeployTaskRepository taskRepository,
            ZipService zipService,
            CommandRunner commandRunner,
            CourseProperties properties,
            TaskLogService taskLogService
    ) {
        this.taskRepository = taskRepository;
        this.zipService = zipService;
        this.commandRunner = commandRunner;
        this.properties = properties;
        this.taskLogService = taskLogService;
    }

    @Async
    public void processTask(Long taskId, Path archive) {
        Path taskRoot = archive.getParent();
        Path sourceRoot = taskRoot.resolve("source");
        try {
            taskLogService.updateStatus(taskId, TaskStatus.BUILDING, "开始解压代码包...\n", null, null);
            zipService.extract(archive, sourceRoot);
            Path dockerfile = zipService.findDockerfile(sourceRoot);
            if (dockerfile == null) {
                taskLogService.updateStatus(taskId, TaskStatus.BUILD_FAILED, "构建失败：压缩包中未找到 Dockerfile。\n", null, null);
                return;
            }
            Path buildContext = dockerfile.getParent();
            taskLogService.appendBuildLog(taskId, "代码包已解压，使用构建目录: " + buildContext.toAbsolutePath() + "\n");
            DeployTask task = taskRepository.findById(taskId).orElseThrow();
            taskLogService.appendBuildLog(taskId, "$ docker build -t " + task.getImageName() + " .\n");
            CommandResult build = commandRunner.run(
                    List.of(properties.getDockerCommand(), "build", "-t", task.getImageName(), "."),
                    buildContext,
                    log -> taskLogService.appendBuildLog(taskId, log)
            );
            if (!build.success()) {
                taskLogService.updateStatus(taskId, TaskStatus.BUILD_FAILED, "构建失败，退出码：" + build.exitCode() + "\n", null, null);
                return;
            }
            if (properties.isPushImage()) {
                taskLogService.appendBuildLog(taskId, "$ docker push " + task.getImageName() + "\n");
                CommandResult push = commandRunner.run(
                        List.of(properties.getDockerCommand(), "push", task.getImageName()),
                        buildContext,
                        log -> taskLogService.appendBuildLog(taskId, log)
                );
                if (!push.success()) {
                    taskLogService.updateStatus(taskId, TaskStatus.BUILD_FAILED, "镜像推送失败，退出码：" + push.exitCode() + "\n", null, null);
                    return;
                }
            }
            taskLogService.updateStatus(taskId, TaskStatus.BUILD_SUCCESS, "镜像构建完成。\n", null, null);
            deploy(taskId, taskRoot);
        } catch (Exception ex) {
            taskLogService.updateStatus(taskId, TaskStatus.BUILD_FAILED, "任务异常：" + ex.getMessage() + "\n", null, null);
        }
    }

    private void deploy(Long taskId, Path taskRoot) throws Exception {
        DeployTask task = taskRepository.findById(taskId).orElseThrow();
        taskLogService.updateStatus(taskId, TaskStatus.DEPLOYING, null, "开始部署到 Kubernetes...\n", null);
        Path manifest = writeKubernetesManifest(task, taskRoot);
        taskLogService.appendDeployLog(taskId, "$ kubectl apply -f " + manifest + "\n");
        CommandResult apply = commandRunner.run(
                List.of(properties.getKubectlCommand(), "apply", "-f", manifest.toAbsolutePath().toString()),
                taskRoot,
                log -> taskLogService.appendDeployLog(taskId, log)
        );
        if (!apply.success()) {
            taskLogService.updateStatus(taskId, TaskStatus.DEPLOY_FAILED, null, "Kubernetes 部署失败，退出码：" + apply.exitCode() + "\n", null);
            return;
        }
        CommandResult nodePort = commandRunner.run(List.of(
                properties.getKubectlCommand(),
                "-n",
                properties.getKubernetesNamespace(),
                "get",
                "svc",
                task.getK8sResourceName(),
                "-o",
                "jsonpath={.spec.ports[0].nodePort}"
        ), taskRoot);
        String serviceUrl = null;
        if (nodePort.success() && !nodePort.output().isBlank()) {
            serviceUrl = "http://" + properties.getNodeIp() + ":" + nodePort.output().trim();
        }
        taskLogService.updateStatus(taskId, TaskStatus.DEPLOY_SUCCESS, null, "Kubernetes 部署成功。\n", serviceUrl);
    }

    private Path writeKubernetesManifest(DeployTask task, Path taskRoot) throws IOException {
        Files.createDirectories(taskRoot);
        Path manifest = taskRoot.resolve("kubernetes.yaml");
        String yaml = """
                apiVersion: apps/v1
                kind: Deployment
                metadata:
                  name: %s
                  namespace: %s
                  labels:
                    app: %s
                spec:
                  replicas: 1
                  selector:
                    matchLabels:
                      app: %s
                  template:
                    metadata:
                      labels:
                        app: %s
                    spec:
                      containers:
                        - name: app
                          image: %s
                          imagePullPolicy: Always
                          ports:
                            - containerPort: %d
                ---
                apiVersion: v1
                kind: Service
                metadata:
                  name: %s
                  namespace: %s
                spec:
                  type: NodePort
                  selector:
                    app: %s
                  ports:
                    - name: http
                      port: 80
                      targetPort: %d
                """.formatted(
                task.getK8sResourceName(),
                properties.getKubernetesNamespace(),
                task.getK8sResourceName(),
                task.getK8sResourceName(),
                task.getK8sResourceName(),
                task.getImageName(),
                properties.getContainerPort(),
                task.getK8sResourceName(),
                properties.getKubernetesNamespace(),
                task.getK8sResourceName(),
                properties.getContainerPort()
        );
        Files.writeString(manifest, yaml);
        return manifest;
    }
}
