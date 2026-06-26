package com.course.cicd.domain;

public enum TaskStatus {
    PENDING,
    BUILDING,
    BUILD_SUCCESS,
    BUILD_FAILED,
    DEPLOYING,
    DEPLOY_SUCCESS,
    DEPLOY_FAILED
}
