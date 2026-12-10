package com.hireflow.repository;

import com.hireflow.domain.Interview;
import com.hireflow.domain.InterviewStatus;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InterviewRepository extends JpaRepository<Interview, Long>, JpaSpecificationExecutor<Interview> {

    /**
     * True when the interviewer already has a SCHEDULED interview overlapping [start, end) on the date.
     * Back-to-back interviews (end == next start) are allowed. Pass excludeId = 0 when creating.
     */
    @Query("select count(i) > 0 from Interview i where i.interviewer.id = :interviewerId "
            + "and i.interviewDate = :date and i.status = :status "
            + "and i.startTime < :end and i.endTime > :start and i.id <> :excludeId")
    boolean existsConflict(@Param("interviewerId") Long interviewerId, @Param("date") LocalDate date,
                           @Param("start") LocalTime start, @Param("end") LocalTime end,
                           @Param("status") InterviewStatus status, @Param("excludeId") Long excludeId);

    boolean existsByApplicationCandidateIdAndInterviewerId(Long candidateId, Long interviewerId);

    @Query("select distinct i.application.id from Interview i "
            + "where i.application.candidate.id = :candidateId and i.interviewer.id = :interviewerId")
    List<Long> findApplicationIdsForInterviewer(@Param("candidateId") Long candidateId,
                                                @Param("interviewerId") Long interviewerId);

    @Query("select distinct i.application.candidate.id from Interview i where i.interviewer.id = :interviewerId")
    List<Long> findCandidateIdsForInterviewer(@Param("interviewerId") Long interviewerId);
}
