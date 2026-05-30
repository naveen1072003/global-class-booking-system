package com.learningplatform.repository;

import com.learningplatform.entity.Offering;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface OfferingRepository extends JpaRepository<Offering, Long> {

    @Query("SELECT o FROM Offering o JOIN FETCH o.sessions WHERE o.teacher.id = :teacherId")
    List<Offering> findByTeacherId(Long teacherId);
}
