package com.learningplatform.service;

import com.learningplatform.dto.OfferingDto;
import com.learningplatform.entity.Course;
import com.learningplatform.entity.Offering;
import com.learningplatform.entity.User;
import com.learningplatform.repository.CourseRepository;
import com.learningplatform.repository.OfferingRepository;
import com.learningplatform.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OfferingServiceTest {

    @Mock OfferingRepository offeringRepository;
    @Mock CourseRepository courseRepository;
    @Mock UserRepository userRepository;

    @InjectMocks OfferingService offeringService;

    private User teacher() {
        User u = new User();
        u.setId(1L); u.setName("Alice"); u.setRole(User.Role.TEACHER); u.setTimezone("UTC");
        return u;
    }

    private Course course() {
        Course c = new Course();
        c.setId(1L); c.setTitle("Python Coding");
        return c;
    }

    @Test
    void createOffering_success() {
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course()));
        when(userRepository.findById(1L)).thenReturn(Optional.of(teacher()));
        Offering saved = new Offering();
        saved.setId(10L); saved.setName("Morning Batch");
        saved.setCourse(course()); saved.setTeacher(teacher());
        when(offeringRepository.save(any())).thenReturn(saved);

        var req = new OfferingDto.CreateOfferingRequest();
        req.setCourseId(1L); req.setTeacherId(1L); req.setName("Morning Batch");

        OfferingDto.OfferingView view = offeringService.createOffering(req);

        assertThat(view.getId()).isEqualTo(10L);
        assertThat(view.getName()).isEqualTo("Morning Batch");
        assertThat(view.getCourseName()).isEqualTo("Python Coding");
        assertThat(view.getTeacherName()).isEqualTo("Alice");
    }

    @Test
    void createOffering_courseNotFound_throws() {
        when(courseRepository.findById(99L)).thenReturn(Optional.empty());

        var req = new OfferingDto.CreateOfferingRequest();
        req.setCourseId(99L); req.setTeacherId(1L); req.setName("Batch");

        assertThatThrownBy(() -> offeringService.createOffering(req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Course not found");
    }

    @Test
    void createOffering_userNotTeacher_throws() {
        User parent = new User();
        parent.setId(3L); parent.setRole(User.Role.PARENT); parent.setTimezone("UTC");

        when(courseRepository.findById(1L)).thenReturn(Optional.of(course()));
        when(userRepository.findById(3L)).thenReturn(Optional.of(parent));

        var req = new OfferingDto.CreateOfferingRequest();
        req.setCourseId(1L); req.setTeacherId(3L); req.setName("Batch");

        assertThatThrownBy(() -> offeringService.createOffering(req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not a teacher");
    }

    @Test
    void getTeacherOfferings_returnsList() {
        Offering o = new Offering();
        o.setId(1L); o.setName("Saturday Batch");
        o.setCourse(course()); o.setTeacher(teacher());

        when(userRepository.findById(1L)).thenReturn(Optional.of(teacher()));
        when(offeringRepository.findByTeacherId(1L)).thenReturn(List.of(o));

        List<OfferingDto.OfferingView> result = offeringService.getTeacherOfferings(1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("Saturday Batch");
    }

    @Test
    void getAllOfferings_defaultsToUTC_whenTimezoneNull() {
        Offering o = new Offering();
        o.setId(1L); o.setName("Batch");
        o.setCourse(course()); o.setTeacher(teacher());

        when(offeringRepository.findAll()).thenReturn(List.of(o));

        List<OfferingDto.OfferingView> result = offeringService.getAllOfferings(null);

        assertThat(result).hasSize(1);
    }
}
