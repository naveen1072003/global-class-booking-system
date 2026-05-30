package com.learningplatform.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

public class BookingDto {

    @Data
    public static class BookOfferingRequest {
        @NotNull private Long parentId;
        @NotNull private Long offeringId;
    }

    @Data
    public static class BookingView {
        private Long bookingId;
        private OfferingDto.OfferingView offering;
    }
}
