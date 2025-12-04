package com.anupam.job.recommendations.mcp.server;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class CourseService {
    private static final Logger log = LoggerFactory.getLogger(CourseService.class);
    private List<Course> courses = new ArrayList<>();

    @PostConstruct
    public void init(){
        courses.add(new Course("Spring Boot", "https://spring.io/guides/gs/spring-boot/"));
        courses.add(new Course("Spring Cloud", "https://spring.io/guides/gs/spring-cloud/"));
        courses.add(new Course("Microservices", "https://spring.io/guides/gs/microservices/"));
        log.info("Courses initialized");
    }

    @Tool(name="getAllCourse", description = "Get all courses")
    public List<Course> getAllCourses(){
        return courses;
    }

    @Tool(name="getCourseById", description = "Get course by title")
    public Course getCourseById(String title){
        return courses.stream().filter(course -> course.title().equals(title)).findFirst().orElse(null);
    }
}
