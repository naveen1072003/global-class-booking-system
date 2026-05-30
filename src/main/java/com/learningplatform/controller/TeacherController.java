package com.learningplatform.controller;

import com.learningplatform.dto.OfferingDto;
import com.learningplatform.service.OfferingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/teacher")
@RequiredArgsConstructor
public class TeacherController {

    private final OfferingService offeringService;

    @PostMapping("/offerings")
    @ResponseStatus(HttpStatus.CREATED)
    public OfferingDto.OfferingView createOffering(@Valid @RequestBody OfferingDto.CreateOfferingRequest req) {
        return offeringService.createOffering(req);
    }

    @PostMapping("/offerings/{offeringId}/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    public OfferingDto.OfferingView addSessions(
            @PathVariable Long offeringId,
            @Valid @RequestBody OfferingDto.AddSessionsRequest req) {
        return offeringService.addSessions(offeringId, req);
    }

    @GetMapping("/{teacherId}/offerings")
    public List<OfferingDto.OfferingView> getOfferings(@PathVariable Long teacherId) {
        return offeringService.getTeacherOfferings(teacherId);
    }
}
