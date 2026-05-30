package com.learningplatform.service;

import com.learningplatform.dto.BookingDto;
import com.learningplatform.entity.Booking;
import com.learningplatform.entity.User;
import com.learningplatform.repository.BookingRepository;
import com.learningplatform.repository.OfferingRepository;
import com.learningplatform.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final OfferingRepository offeringRepository;
    private final UserRepository userRepository;
    private final OfferingService offeringService;

    @Transactional
    public BookingDto.BookingView bookOffering(BookingDto.BookOfferingRequest req) {
        var parent = userRepository.findById(req.getParentId())
                .orElseThrow(() -> new IllegalArgumentException("Parent not found: " + req.getParentId()));
        if (parent.getRole() != User.Role.PARENT) {
            throw new IllegalArgumentException("User is not a parent");
        }
        var offering = offeringRepository.findById(req.getOfferingId())
                .orElseThrow(() -> new IllegalArgumentException("Offering not found: " + req.getOfferingId()));
        if (offering.getSessions().isEmpty()) {
            throw new IllegalArgumentException("Offering has no sessions");
        }

        // Pessimistic lock: serialize concurrent booking attempts for the same parent
        bookingRepository.findByParentIdWithLock(req.getParentId());

        // Duplicate booking guard
        if (bookingRepository.existsByParentIdAndOfferingId(req.getParentId(), req.getOfferingId())) {
            throw new IllegalStateException("Already booked this offering");
        }

        // Check each session of the requested offering for time conflicts
        for (var session : offering.getSessions()) {
            long overlaps = bookingRepository.countOverlappingSessions(
                    req.getParentId(), session.getStartTime(), session.getEndTime());
            if (overlaps > 0) {
                throw new IllegalStateException(
                        "Booking conflict: a session overlaps with an already booked offering");
            }
        }

        var booking = new Booking();
        booking.setParent(parent);
        booking.setOffering(offering);
        bookingRepository.save(booking);

        return toView(booking, parent.getTimezone());
    }

    @Transactional(readOnly = true)
    public List<BookingDto.BookingView> getParentBookings(Long parentId) {
        var parent = userRepository.findById(parentId)
                .orElseThrow(() -> new IllegalArgumentException("Parent not found: " + parentId));
        return bookingRepository.findByParentId(parentId).stream()
                .map(b -> toView(b, parent.getTimezone()))
                .toList();
    }

    private BookingDto.BookingView toView(Booking booking, String timezone) {
        var view = new BookingDto.BookingView();
        view.setBookingId(booking.getId());
        view.setOffering(offeringService.toView(booking.getOffering(), timezone));
        return view;
    }
}
