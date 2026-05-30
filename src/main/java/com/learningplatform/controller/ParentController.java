package com.learningplatform.controller;

import com.learningplatform.dto.BookingDto;
import com.learningplatform.dto.OfferingDto;
import com.learningplatform.service.BookingService;
import com.learningplatform.service.OfferingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/parent")
@RequiredArgsConstructor
public class ParentController {

    private final OfferingService offeringService;

    private final BookingService bookingService;

    @GetMapping("/offerings")
    public List<OfferingDto.OfferingView> browseOfferings(
            @RequestParam(required = false) String timezone) {
        return offeringService.getAllOfferings(timezone);
    }

    @PostMapping("/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingDto.BookingView bookOffering(@Valid @RequestBody BookingDto.BookOfferingRequest req) {
        return bookingService.bookOffering(req);
    }

    @GetMapping("/{parentId}/bookings")
    public List<BookingDto.BookingView> getBookings(@PathVariable Long parentId) {
        return bookingService.getParentBookings(parentId);
    }
}
