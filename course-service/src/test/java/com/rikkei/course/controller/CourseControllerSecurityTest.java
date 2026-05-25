package com.rikkei.course.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.rikkei.course.service.CourseCatalogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class CourseControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CourseCatalogService courseCatalogService;

    @BeforeEach
    void setUp() {
        courseCatalogService.resetCatalog();
    }

    @Test
    void shouldAllowStudentToViewCourses() throws Exception {
        mockMvc.perform(get("/api/courses")
                        .header("X-User-Role", "STUDENT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Java Core"));
    }

    @Test
    void shouldRejectStudentWhenCreatingCourse() throws Exception {
        mockMvc.perform(post("/api/courses")
                        .header("X-User-Role", "STUDENT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Microservices",
                                  "instructor": "Instructor C"
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowInstructorToCreateCourse() throws Exception {
        mockMvc.perform(post("/api/courses")
                        .header("X-User-Role", "INSTRUCTOR")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Microservices",
                                  "instructor": "Instructor C"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Microservices"))
                .andExpect(jsonPath("$.instructor").value("Instructor C"));
    }

    @Test
    void shouldReturnUnauthorizedWhenRoleHeaderIsMissing() throws Exception {
        mockMvc.perform(get("/api/courses"))
                .andExpect(status().isUnauthorized());
    }
}
