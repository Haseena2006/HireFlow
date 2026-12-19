package com.hireflow.dto;

import com.hireflow.domain.InterviewRound;
import com.hireflow.domain.InterviewStatus;
import com.hireflow.domain.InterviewType;
import com.hireflow.domain.Recommendation;
import com.hireflow.dto.CommonDtos.JobRef;
import com.hireflow.dto.CommonDtos.PersonRef;
import com.hireflow.dto.CommonDtos.UserRef;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public final class InterviewDtos {

    private InterviewDtos() { }

    public record InterviewRequest(
            @NotNull Long applicationId,
            @NotNull Long interviewerId,
            @NotNull LocalDate interviewDate,
            @NotNull LocalTime startTime,
            @NotNull LocalTime endTime,
            @NotNull InterviewType type,
            @NotNull InterviewRound roundType,
            @Size(max = 500) String meetingLink,
            @Size(max = 255) String location,
            @Size(max = 4000) String notes,
            @Size(max = 4000) String instructions) {

        public InterviewRequest(Long applicationId, Long interviewerId, LocalDate interviewDate, LocalTime startTime,
                                LocalTime endTime, InterviewType type, InterviewRound roundType, String meetingLink,
                                String location, String notes) {
            this(applicationId, interviewerId, interviewDate, startTime, endTime, type, roundType,
                    meetingLink, location, notes, null);
        }
    }

    public record RescheduleRequest(
            @NotNull LocalDate interviewDate,
            @NotNull LocalTime startTime,
            @NotNull LocalTime endTime,
            Long interviewerId,
            @Size(max = 500) String meetingLink,
            @Size(max = 255) String location,
            @Size(max = 500) String reason,
            InterviewRound roundType,
            InterviewType type,
            @Size(max = 4000) String notes,
            @Size(max = 4000) String instructions) {

        public RescheduleRequest(LocalDate interviewDate, LocalTime startTime, LocalTime endTime, Long interviewerId,
                                 String meetingLink, String location, String reason) {
            this(interviewDate, startTime, endTime, interviewerId, meetingLink, location, reason,
                    null, null, null, null);
        }
    }

    public record CancelRequest(@NotBlank @Size(max = 500) String reason) { }

    public record FeedbackRequest(
            @NotNull @Min(1) @Max(5) Integer technicalRating,
            @NotNull @Min(1) @Max(5) Integer communicationRating,
            @NotNull @Min(1) @Max(5) Integer problemSolvingRating,
            @NotNull @Min(1) @Max(5) Integer overallRating,
            @Size(max = 4000) String strengths,
            @Size(max = 4000) String improvements,
            @NotNull Recommendation recommendation) { }

    public record FeedbackResponse(Long id, Long interviewId, UserRef interviewer, int technicalRating,
                                   int communicationRating, int problemSolvingRating, int overallRating,
                                   String strengths, String improvements, Recommendation recommendation,
                                   Instant submittedAt) { }

    public record InterviewResponse(
            Long id, Long applicationId, PersonRef candidate, JobRef job, PersonRef interviewer, UserRef scheduledBy,
            LocalDate interviewDate, LocalTime startTime, LocalTime endTime, InterviewType type,
            InterviewRound roundType,
            String meetingLink, String location, InterviewStatus status, String cancelReason, int rescheduleCount,
            String notes, String instructions, FeedbackResponse feedback, Integer rating, Instant createdAt) { }

    public record InterviewSummary(long upcoming, long today, long pendingFeedback, long completed, long cancelled) {
        public InterviewSummary(long upcoming, long today, long pendingFeedback, long completed) {
            this(upcoming, today, pendingFeedback, completed, 0L);
        }
    }
}
