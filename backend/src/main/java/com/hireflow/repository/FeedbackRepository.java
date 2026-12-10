package com.hireflow.repository;

import com.hireflow.domain.InterviewFeedback;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FeedbackRepository extends JpaRepository<InterviewFeedback, Long> {

    Optional<InterviewFeedback> findByInterviewId(Long interviewId);

    boolean existsByInterviewId(Long interviewId);

    List<InterviewFeedback> findByInterviewIdIn(Collection<Long> interviewIds);
}
