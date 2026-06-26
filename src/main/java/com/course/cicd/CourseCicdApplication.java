package com.course.cicd;

import com.course.cicd.config.CourseProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableAsync;

@EnableAsync
@SpringBootApplication
@EnableConfigurationProperties(CourseProperties.class)
public class CourseCicdApplication {
    public static void main(String[] args) {
        SpringApplication.run(CourseCicdApplication.class, args);
    }
}
