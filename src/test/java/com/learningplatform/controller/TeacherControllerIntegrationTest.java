package com.learningplatform.controller;

import tools.jackson.databind.ObjectMapper;
import com.learningplatform.entity.Course;
import com.learningplatform.entity.Offering;
import com.learningplatform.entity.Session;
import com.learningplatform.entity.User;
import java.time.Instant;
import com.learningplatform.repository.BookingRepository;
import com.learningplatform.repository.CourseRepository;
import com.learningplatform.repository.OfferingRepository;
import com.learningplatform.repository.SessionRepository;
import com.learningplatform.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TeacherControllerIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired UserRepository userRepository;
    @Autowired CourseRepository courseRepository;
    @Autowired OfferingRepository offeringRepository;
    @Autowired SessionRepository sessionRepository;
    @Autowired BookingRepository bookingRepository;

    private User teacher;
    private Course course;

    @BeforeEach
    void setUp() {
        bookingRepository.deleteAll();
        sessionRepository.deleteAll();
        offeringRepository.deleteAll();
        userRepository.deleteAll();
        courseRepository.deleteAll();

        teacher = new User();
        teacher.setName("Alice"); teacher.setEmail("alice@test.com");
        teacher.setRole(User.Role.TEACHER); teacher.setTimezone("UTC");
        userRepository.save(teacher);

        course = new Course();
        course.setTitle("Python Coding"); course.setDescription("Learn Python");
        courseRepository.save(course);
    }

    @Test
    void createOffering_success_returns201() throws Exception {
        var body = Map.of("courseId", course.getId(), "teacherId", teacher.getId(), "name", "Morning Batch");

        mockMvc.perform(post("/api/teacher/offerings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Morning Batch"))
                .andExpect(jsonPath("$.courseName").value("Python Coding"))
                .andExpect(jsonPath("$.teacherName").value("Alice"));
    }

    @Test
    void createOffering_invalidTeacher_returns400() throws Exception {
        var body = Map.of("courseId", course.getId(), "teacherId", 9999, "name", "Batch");

        mockMvc.perform(post("/api/teacher/offerings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Teacher not found: 9999"));
    }

    @Test
    void createOffering_missingFields_returns400() throws Exception {
        mockMvc.perform(post("/api/teacher/offerings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void addSessions_success_returns201() throws Exception {
        Offering offering = new Offering();
        offering.setName("Saturday Batch"); offering.setCourse(course); offering.setTeacher(teacher);
        offeringRepository.save(offering);

        var body = Map.of(
                "teacherId", teacher.getId(),
                "sessions", List.of(
                        Map.of("startTime", "2025-09-06T10:00:00Z", "endTime", "2025-09-06T11:00:00Z"),
                        Map.of("startTime", "2025-09-13T10:00:00Z", "endTime", "2025-09-13T11:00:00Z")
                )
        );

        mockMvc.perform(post("/api/teacher/offerings/" + offering.getId() + "/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sessions.length()").value(2));
    }

    @Test
    void addSessions_wrongTeacher_returns400() throws Exception {
        Offering offering = new Offering();
        offering.setName("Saturday Batch"); offering.setCourse(course); offering.setTeacher(teacher);
        offeringRepository.save(offering);

        var body = Map.of(
                "teacherId", 9999,
                "sessions", List.of(
                        Map.of("startTime", "2025-09-06T10:00:00Z", "endTime", "2025-09-06T11:00:00Z")
                )
        );

        mockMvc.perform(post("/api/teacher/offerings/" + offering.getId() + "/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Teacher does not own this offering"));
    }

    @Test
    void addSessions_invalidTimeRange_returns400() throws Exception {
        Offering offering = new Offering();
        offering.setName("Saturday Batch"); offering.setCourse(course); offering.setTeacher(teacher);
        offeringRepository.save(offering);

        var body = Map.of(
                "teacherId", teacher.getId(),
                "sessions", List.of(
                        Map.of("startTime", "2025-09-06T11:00:00Z", "endTime", "2025-09-06T10:00:00Z") // end before start
                )
        );

        mockMvc.perform(post("/api/teacher/offerings/" + offering.getId() + "/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("startTime must be before endTime"));
    }

    @Test
    void getTeacherOfferings_returnsOfferings() throws Exception {
        Offering offering = new Offering();
        offering.setName("Saturday Batch"); offering.setCourse(course); offering.setTeacher(teacher);
        offeringRepository.save(offering);

        Session session = new Session();
        session.setOffering(offering);
        session.setStartTime(Instant.parse("2025-09-06T10:00:00Z"));
        session.setEndTime(Instant.parse("2025-09-06T11:00:00Z"));
        sessionRepository.save(session);

        mockMvc.perform(get("/api/teacher/" + teacher.getId() + "/offerings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Saturday Batch"))
                .andExpect(jsonPath("$[0].teacherName").value("Alice"));
    }

    @Test
    void getTeacherOfferings_teacherNotFound_returns400() throws Exception {
        mockMvc.perform(get("/api/teacher/9999/offerings"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Teacher not found: 9999"));
    }
}
