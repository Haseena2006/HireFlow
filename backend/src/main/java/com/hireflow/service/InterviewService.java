package com.hireflow.service;

import com.hireflow.domain.InterviewRound;
import com.hireflow.domain.InterviewStatus;
import com.hireflow.dto.CommonDtos.PageResponse;
import com.hireflow.dto.InterviewDtos.*;
import com.hireflow.security.UserPrincipal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Pageable;

public interface InterviewService {
    default PageResponse<InterviewResponse> list(UserPrincipal actor, InterviewStatus status, Long interviewerId,
                                                 Long candidateId, LocalDate from, LocalDate to, Pageable pageable) {
        return list(actor, status, null, interviewerId, candidateId, null, from, to, null, pageable);
    }

    PageResponse<InterviewResponse> list(UserPrincipal actor, InterviewStatus status, String bucket, Long interviewerId,
                                         Long candidateId, InterviewRound roundType, LocalDate from, LocalDate to,
                                         String q, Pageable pageable);
    List<InterviewResponse> calendar(UserPrincipal actor, LocalDate from, LocalDate to);
    InterviewSummary summary(UserPrincipal actor);
    InterviewResponse get(UserPrincipal actor, Long id);
    InterviewResponse schedule(UserPrincipal actor, InterviewRequest request);
    InterviewResponse reschedule(UserPrincipal actor, Long id, RescheduleRequest request);
    InterviewResponse cancel(UserPrincipal actor, Long id, CancelRequest request);
    FeedbackResponse submitFeedback(UserPrincipal actor, Long id, FeedbackRequest request);
    FeedbackResponse getFeedback(UserPrincipal actor, Long id);
}
