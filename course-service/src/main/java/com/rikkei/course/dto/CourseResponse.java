package com.rikkei.course.dto;

public record CourseResponse(
        Long id,
        String title,
        String instructor
) {
}
