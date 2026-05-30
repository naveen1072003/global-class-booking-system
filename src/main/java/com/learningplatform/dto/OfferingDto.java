package com.learningplatform.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.List;

public class OfferingDto {

    @Data
    public static class CreateOfferingRequest {
        @NotNull private Long courseId;
        @NotNull private Long teacherId;
        @NotBlank private String name;
    }

    @Data
    public static class AddSessionsRequest {
        @NotNull private Long teacherId;
        @NotEmpty @Valid
        private List<SessionInput> sessions;
    }

    @Data
    public static class SessionInput {
        @NotNull private Instant startTime; // caller sends UTC ISO-8601
        @NotNull private Instant endTime;
    }

    @Data
    public static class SessionView {
        private Long id;
        private String startTime; // formatted in viewer's timezone
        private String endTime;
    }

    @Data
    public static class OfferingView {
        private Long id;
        private String name;
        private String courseName;
        private String teacherName;
        private List<SessionView> sessions;
    }
}
