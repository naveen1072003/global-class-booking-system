package com.learningplatform.controller;

import tools.jackson.databind.ObjectMapper;
import com.learningplatform.entity.Booking;
import com.learningplatform.entity.Course;
import com.learningplatform.entity.Offering;
import com.learningplatform.entity.Session;
import com.learningplatform.entity.User;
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

import java.time.Instant;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ParentControllerIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired UserRepository userRepository;
    @Autowired CourseRepository courseRepository;
    @Autowired OfferingRepository offeringRepository;
    @Autowired SessionRepository sessionRepository;
    @Autowired BookingRepository bookingRepository;

    private User parent;
    private Offering offering;

    @BeforeEach
    void setUp() {
        bookingRepository.deleteAll();
        sessionRepository.deleteAll();
        offeringRepository.deleteAll();
        userRepository.deleteAll();
        courseRepository.deleteAll();

        User teacher = new User();
        teacher.setName("Alice"); teacher.setEmail("alice@test.com");
        teacher.setRole(User.Role.TEACHER); teacher.setTimezone("UTC");
        userRepository.save(teacher);

        parent = new User();
        parent.setName("Carol"); parent.setEmail("carol@test.com");
        parent.setRole(User.Role.PARENT); parent.setTimezone("America/New_York");
        userRepository.save(parent);

        Course course = new Course();
        course.setTitle("Python Coding"); course.setDescription("Learn Python");
        courseRepository.save(course);

        offering = new Offering();
        offering.setName("Saturday Batch"); offering.setCourse(course); offering.setTeacher(teacher);
        offeringRepository.save(offering);

        Session session = new Session();
        session.setOffering(offering);
        session.setStartTime(Instant.parse("2025-09-06T10:00:00Z"));
        session.setEndTime(Instant.parse("2025-09-06T11:00:00Z"));
        sessionRepository.save(session);
    }

    @Test
    void browseOfferings_returnsOfferings() throws Exception {
        mockMvc.perform(get("/api/parent/offerings?timezone=America/New_York"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Saturday Batch"))
                .andExpect(jsonPath("$[0].courseName").value("Python Coding"));
    }

    @Test
    void bookOffering_success_returns201() throws Exception {
        var body = Map.of("parentId", parent.getId(), "offeringId", offering.getId());

        mockMvc.perform(post("/api/parent/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bookingId").exists())
                .andExpect(jsonPath("$.offering.name").value("Saturday Batch"));
    }

    @Test
    void bookOffering_duplicate_returnsConflict() throws Exception {
        var body = Map.of("parentId", parent.getId(), "offeringId", offering.getId());
        String json = objectMapper.writeValueAsString(body);

        mockMvc.perform(post("/api/parent/bookings")
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/parent/bookings")
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Already booked this offering"));
    }

    @Test
    void bookOffering_sessionConflict_returnsConflict() throws Exception {
        // Book the first offering
        var body1 = Map.of("parentId", parent.getId(), "offeringId", offering.getId());
        mockMvc.perform(post("/api/parent/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body1)))
                .andExpect(status().isCreated());

        // Create a second offering with overlapping session
        User teacher2 = userRepository.findAll().stream()
                .filter(u -> u.getRole() == User.Role.TEACHER).findFirst().get();
        Course course2 = courseRepository.findAll().get(0);

        Offering offering2 = new Offering();
        offering2.setName("Overlap Batch"); offering2.setCourse(course2); offering2.setTeacher(teacher2);
        offeringRepository.save(offering2);

        Session overlapping = new Session();
        overlapping.setOffering(offering2);
        overlapping.setStartTime(Instant.parse("2025-09-06T10:30:00Z")); // overlaps
        overlapping.setEndTime(Instant.parse("2025-09-06T11:30:00Z"));
        sessionRepository.save(overlapping);

        var body2 = Map.of("parentId", parent.getId(), "offeringId", offering2.getId());
        mockMvc.perform(post("/api/parent/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body2)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Booking conflict: a session overlaps with an already booked offering"));
    }

    @Test
    void bookOffering_missingFields_returns400() throws Exception {
        mockMvc.perform(post("/api/parent/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getParentBookings_returnsBookings() throws Exception {
        Booking booking = new Booking();
        booking.setParent(parent); booking.setOffering(offering);
        bookingRepository.save(booking);

        mockMvc.perform(get("/api/parent/" + parent.getId() + "/bookings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].bookingId").exists())
                .andExpect(jsonPath("$[0].offering.name").value("Saturday Batch"));
    }

    @Test
    void getParentBookings_parentNotFound_returns400() throws Exception {
        mockMvc.perform(get("/api/parent/9999/bookings"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Parent not found: 9999"));
    }
}
