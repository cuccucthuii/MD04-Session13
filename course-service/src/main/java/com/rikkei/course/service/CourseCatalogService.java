package com.rikkei.course.service;

import com.rikkei.course.dto.CourseRequest;
import com.rikkei.course.dto.CourseResponse;
import jakarta.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Service;

@Service
public class CourseCatalogService {

    private final List<CourseResponse> courses = new CopyOnWriteArrayList<>();
    private final AtomicLong idGenerator = new AtomicLong();

    @PostConstruct
    void initCourses() {
        resetCatalog();
    }

    public List<CourseResponse> findAll() {
        return new ArrayList<>(courses);
    }

    public CourseResponse createCourse(CourseRequest request) {
        CourseResponse course = new CourseResponse(
                idGenerator.incrementAndGet(),
                request.title(),
                request.instructor()
        );
        courses.add(course);
        return course;
    }

    public void resetCatalog() {
        courses.clear();
        idGenerator.set(0);
        courses.add(new CourseResponse(idGenerator.incrementAndGet(), "Java Core", "Instructor A"));
        courses.add(new CourseResponse(idGenerator.incrementAndGet(), "Spring Boot", "Instructor B"));
    }
}
