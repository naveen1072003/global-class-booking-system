package com.learningplatform.service;

import com.learningplatform.dto.OfferingDto;
import com.learningplatform.entity.Offering;
import com.learningplatform.entity.Session;
import com.learningplatform.entity.User;
import com.learningplatform.repository.CourseRepository;
import com.learningplatform.repository.OfferingRepository;
import com.learningplatform.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OfferingService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm z");

    private final OfferingRepository offeringRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;

    @Transactional
    public OfferingDto.OfferingView createOffering(OfferingDto.CreateOfferingRequest req) {
        var course = courseRepository.findById(req.getCourseId())
                .orElseThrow(() -> new IllegalArgumentException("Course not found: " + req.getCourseId()));
        var teacher = userRepository.findById(req.getTeacherId())
                .orElseThrow(() -> new IllegalArgumentException("Teacher not found: " + req.getTeacherId()));
        if (teacher.getRole() != User.Role.TEACHER) {
            throw new IllegalArgumentException("User is not a teacher");
        }
        var offering = new Offering();
        offering.setName(req.getName());
        offering.setCourse(course);
        offering.setTeacher(teacher);
        return toView(offeringRepository.save(offering), teacher.getTimezone());
    }

    @Transactional
    public OfferingDto.OfferingView addSessions(Long offeringId, OfferingDto.AddSessionsRequest req) {
        var offering = offeringRepository.findById(offeringId)
                .orElseThrow(() -> new IllegalArgumentException("Offering not found: " + offeringId));
        if (!offering.getTeacher().getId().equals(req.getTeacherId())) {
            throw new IllegalArgumentException("Teacher does not own this offering");
        }
        req.getSessions().forEach(s -> {
            if (!s.getStartTime().isBefore(s.getEndTime())) {
                throw new IllegalArgumentException("startTime must be before endTime");
            }
            var session = new Session();
            session.setOffering(offering);
            session.setStartTime(s.getStartTime());
            session.setEndTime(s.getEndTime());
            offering.getSessions().add(session);
        });
        return toView(offeringRepository.save(offering), offering.getTeacher().getTimezone());
    }

    @Transactional(readOnly = true)
    public List<OfferingDto.OfferingView> getTeacherOfferings(Long teacherId) {
        var teacher = userRepository.findById(teacherId)
                .orElseThrow(() -> new IllegalArgumentException("Teacher not found: " + teacherId));
        return offeringRepository.findByTeacherId(teacherId).stream()
                .map(o -> toView(o, teacher.getTimezone()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OfferingDto.OfferingView> getAllOfferings(String timezone) {
        String tz = (timezone != null && !timezone.isBlank()) ? timezone : "UTC";
        return offeringRepository.findAll().stream()
                .map(o -> toView(o, tz))
                .toList();
    }

    public OfferingDto.OfferingView toView(Offering offering, String timezone) {
        var view = new OfferingDto.OfferingView();
        view.setId(offering.getId());
        view.setName(offering.getName());
        view.setCourseName(offering.getCourse().getTitle());
        view.setTeacherName(offering.getTeacher().getName());
        view.setSessions(offering.getSessions().stream()
                .map(s -> toSessionView(s, timezone))
                .toList());
        return view;
    }

    private OfferingDto.SessionView toSessionView(Session s, String timezone) {
        var zoneId = ZoneId.of(timezone);
        var sv = new OfferingDto.SessionView();
        sv.setId(s.getId());
        sv.setStartTime(ZonedDateTime.ofInstant(s.getStartTime(), zoneId).format(FMT));
        sv.setEndTime(ZonedDateTime.ofInstant(s.getEndTime(), zoneId).format(FMT));
        return sv;
    }
}
