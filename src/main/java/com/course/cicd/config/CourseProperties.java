package com.course.cicd.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "course")
public class CourseProperties {
    private String jwtSecret;
    private long jwtExpirationMinutes;
    private String uploadRoot;
    private String dockerCommand;
    private String kubectlCommand;
    private String registry;
    private String imagePrefix;
    private boolean pushImage;
    private String kubernetesNamespace;
    private String nodeIp;
    private int containerPort;
    private long commandTimeoutMinutes;

    public String getJwtSecret() {
        return jwtSecret;
    }

    public void setJwtSecret(String jwtSecret) {
        this.jwtSecret = jwtSecret;
    }

    public long getJwtExpirationMinutes() {
        return jwtExpirationMinutes;
    }

    public void setJwtExpirationMinutes(long jwtExpirationMinutes) {
        this.jwtExpirationMinutes = jwtExpirationMinutes;
    }

    public String getUploadRoot() {
        return uploadRoot;
    }

    public void setUploadRoot(String uploadRoot) {
        this.uploadRoot = uploadRoot;
    }

    public String getDockerCommand() {
        return dockerCommand;
    }

    public void setDockerCommand(String dockerCommand) {
        this.dockerCommand = dockerCommand;
    }

    public String getKubectlCommand() {
        return kubectlCommand;
    }

    public void setKubectlCommand(String kubectlCommand) {
        this.kubectlCommand = kubectlCommand;
    }

    public String getRegistry() {
        return registry;
    }

    public void setRegistry(String registry) {
        this.registry = registry;
    }

    public String getImagePrefix() {
        return imagePrefix;
    }

    public void setImagePrefix(String imagePrefix) {
        this.imagePrefix = imagePrefix;
    }

    public boolean isPushImage() {
        return pushImage;
    }

    public void setPushImage(boolean pushImage) {
        this.pushImage = pushImage;
    }

    public String getKubernetesNamespace() {
        return kubernetesNamespace;
    }

    public void setKubernetesNamespace(String kubernetesNamespace) {
        this.kubernetesNamespace = kubernetesNamespace;
    }

    public String getNodeIp() {
        return nodeIp;
    }

    public void setNodeIp(String nodeIp) {
        this.nodeIp = nodeIp;
    }

    public int getContainerPort() {
        return containerPort;
    }

    public void setContainerPort(int containerPort) {
        this.containerPort = containerPort;
    }

    public long getCommandTimeoutMinutes() {
        return commandTimeoutMinutes;
    }

    public void setCommandTimeoutMinutes(long commandTimeoutMinutes) {
        this.commandTimeoutMinutes = commandTimeoutMinutes;
    }
}
