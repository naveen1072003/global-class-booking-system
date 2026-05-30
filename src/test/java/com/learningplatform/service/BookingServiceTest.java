package com.learningplatform.service;

import com.learningplatform.dto.BookingDto;
import com.learningplatform.entity.Booking;
import com.learningplatform.entity.Course;
import com.learningplatform.entity.Offering;
import com.learningplatform.entity.Session;
import com.learningplatform.entity.User;
import com.learningplatform.repository.BookingRepository;
import com.learningplatform.repository.OfferingRepository;
import com.learningplatform.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock BookingRepository bookingRepository;
    @Mock OfferingRepository offeringRepository;
    @Mock UserRepository userRepository;
    @Mock OfferingService offeringService;

    @InjectMocks BookingService bookingService;

    private User parent() {
        User u = new User();
        u.setId(3L); u.setName("Carol"); u.setRole(User.Role.PARENT); u.setTimezone("UTC");
        return u;
    }

    private Offering offeringWithSession() {
        User teacher = new User();
        teacher.setId(1L); teacher.setName("Alice"); teacher.setRole(User.Role.TEACHER); teacher.setTimezone("UTC");

        Course course = new Course();
        course.setId(1L); course.setTitle("Python Coding");

        Session session = new Session();
        session.setId(1L);
        session.setStartTime(Instant.parse("2025-09-01T10:00:00Z"));
        session.setEndTime(Instant.parse("2025-09-01T11:00:00Z"));

        Offering o = new Offering();
        o.setId(5L); o.setName("Morning Batch");
        o.setCourse(course); o.setTeacher(teacher);
        o.getSessions().add(session);
        session.setOffering(o);
        return o;
    }

    @Test
    void bookOffering_success() {
        Offering offering = offeringWithSession();
        when(userRepository.findById(3L)).thenReturn(Optional.of(parent()));
        when(offeringRepository.findById(5L)).thenReturn(Optional.of(offering));
        when(bookingRepository.findByParentIdWithLock(3L)).thenReturn(List.of());
        when(bookingRepository.existsByParentIdAndOfferingId(3L, 5L)).thenReturn(false);
        when(bookingRepository.countOverlappingSessions(any(), any(), any())).thenReturn(0L);

        Booking saved = new Booking();
        saved.setId(10L); saved.setParent(parent()); saved.setOffering(offering);
        when(bookingRepository.save(any())).thenAnswer(inv -> {
            Booking b = inv.getArgument(0);
            b.setId(10L);
            return b;
        });

        when(offeringService.toView(any(), any())).thenReturn(new com.learningplatform.dto.OfferingDto.OfferingView());

        var req = new BookingDto.BookOfferingRequest();
        req.setParentId(3L); req.setOfferingId(5L);

        BookingDto.BookingView result = bookingService.bookOffering(req);

        assertThat(result.getBookingId()).isEqualTo(10L);
    }

    @Test
    void bookOffering_parentNotFound_throws() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        var req = new BookingDto.BookOfferingRequest();
        req.setParentId(99L); req.setOfferingId(5L);

        assertThatThrownBy(() -> bookingService.bookOffering(req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Parent not found");
    }

    @Test
    void bookOffering_userNotParent_throws() {
        User teacher = new User();
        teacher.setId(1L); teacher.setRole(User.Role.TEACHER); teacher.setTimezone("UTC");
        when(userRepository.findById(1L)).thenReturn(Optional.of(teacher));

        var req = new BookingDto.BookOfferingRequest();
        req.setParentId(1L); req.setOfferingId(5L);

        assertThatThrownBy(() -> bookingService.bookOffering(req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not a parent");
    }

    @Test
    void bookOffering_offeringHasNoSessions_throws() {
        Offering empty = new Offering();
        empty.setId(5L); empty.setName("Empty");

        when(userRepository.findById(3L)).thenReturn(Optional.of(parent()));
        when(offeringRepository.findById(5L)).thenReturn(Optional.of(empty));

        var req = new BookingDto.BookOfferingRequest();
        req.setParentId(3L); req.setOfferingId(5L);

        assertThatThrownBy(() -> bookingService.bookOffering(req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("no sessions");
    }

    @Test
    void bookOffering_duplicateBooking_throws() {
        when(userRepository.findById(3L)).thenReturn(Optional.of(parent()));
        when(offeringRepository.findById(5L)).thenReturn(Optional.of(offeringWithSession()));
        when(bookingRepository.findByParentIdWithLock(3L)).thenReturn(List.of());
        when(bookingRepository.existsByParentIdAndOfferingId(3L, 5L)).thenReturn(true);

        var req = new BookingDto.BookOfferingRequest();
        req.setParentId(3L); req.setOfferingId(5L);

        assertThatThrownBy(() -> bookingService.bookOffering(req))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Already booked");
    }

    @Test
    void bookOffering_sessionConflict_throws() {
        when(userRepository.findById(3L)).thenReturn(Optional.of(parent()));
        when(offeringRepository.findById(5L)).thenReturn(Optional.of(offeringWithSession()));
        when(bookingRepository.findByParentIdWithLock(3L)).thenReturn(List.of());
        when(bookingRepository.existsByParentIdAndOfferingId(3L, 5L)).thenReturn(false);
        when(bookingRepository.countOverlappingSessions(any(), any(), any())).thenReturn(1L);

        var req = new BookingDto.BookOfferingRequest();
        req.setParentId(3L); req.setOfferingId(5L);

        assertThatThrownBy(() -> bookingService.bookOffering(req))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("conflict");
    }

    @Test
    void getParentBookings_returnsList() {
        Booking b = new Booking();
        b.setId(1L); b.setParent(parent()); b.setOffering(offeringWithSession());

        when(userRepository.findById(3L)).thenReturn(Optional.of(parent()));
        when(bookingRepository.findByParentId(3L)).thenReturn(List.of(b));
        when(offeringService.toView(any(), any())).thenReturn(new com.learningplatform.dto.OfferingDto.OfferingView());

        List<BookingDto.BookingView> result = bookingService.getParentBookings(3L);

        assertThat(result).hasSize(1);
    }
}
