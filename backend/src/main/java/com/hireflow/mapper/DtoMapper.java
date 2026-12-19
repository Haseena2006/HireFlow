package com.hireflow.mapper;

import com.hireflow.domain.*;
import com.hireflow.dto.ApplicationDtos.ApplicationResponse;
import com.hireflow.dto.ApplicationDtos.PipelineCard;
import com.hireflow.dto.ApplicationDtos.StageHistoryResponse;
import com.hireflow.dto.AuthDtos.UserResponse;
import com.hireflow.dto.CandidateDtos.ApplicationSummary;
import com.hireflow.dto.CandidateDtos.NoteResponse;
import com.hireflow.dto.CandidateDtos.ResumeResponse;
import com.hireflow.dto.CommonDtos.JobRef;
import com.hireflow.dto.CommonDtos.PersonRef;
import com.hireflow.dto.CommonDtos.StageRef;
import com.hireflow.dto.CommonDtos.UserRef;
import com.hireflow.dto.InterviewDtos.FeedbackResponse;
import com.hireflow.dto.InterviewDtos.InterviewResponse;
import com.hireflow.dto.JobDtos.JobResponse;
import com.hireflow.dto.NotificationDtos.NotificationResponse;
import com.hireflow.dto.StageDtos.StageResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Central entity -> DTO conversion. Entities never leave the service layer. */
@Component
@RequiredArgsConstructor
public class DtoMapper {

    private final Clock clock;

    public UserResponse user(User u) {
        return new UserResponse(u.getId(), u.getFullName(), u.getEmail(), u.getRoleName(), u.isEnabled(),
                u.getStatus(), u.getCreatedAt(), u.getLastLoginAt());
    }

    public UserRef userRef(User u) {
        return u == null ? null : new UserRef(u.getId(), u.getFullName());
    }

    public StageRef stageRef(RecruitmentStage s) {
        return s == null ? null : new StageRef(s.getCode(), s.getName(), s.getColor());
    }

    public StageResponse stage(RecruitmentStage s) {
        return new StageResponse(s.getId(), s.getCode(), s.getName(), s.getDisplayOrder(), s.getColor(), s.isActive());
    }

    public PersonRef candidateRef(Candidate c, boolean includeEmail) {
        return new PersonRef(c.getId(), c.getFullName(), includeEmail ? c.getEmail() : null);
    }

    public JobRef jobRef(Job j) {
        return new JobRef(j.getId(), j.getTitle(), j.getDepartment());
    }

    public JobResponse job(Job j, long applicationCount) {
        return new JobResponse(j.getId(), j.getTitle(), j.getDepartment(), j.getLocation(),
                j.getWorkMode(),
                j.getEmploymentType(), j.getExperienceLevel(), j.getSalaryMin(), j.getSalaryMax(), j.getSalaryCurrency(),
                j.getDescription(), j.getRequiredSkills(), j.getResponsibilities(), j.getRequirements(), j.getStatus(),
                j.getClosingDate(), j.getPublishedAt(), j.getClosedAt(), j.getCreatedAt(), j.getUpdatedAt(),
                userRef(j.getRecruiter()), applicationCount);
    }

    public long secondsSince(Instant instant) {
        return Math.max(0, Duration.between(instant, clock.instant()).getSeconds());
    }

    public ApplicationResponse application(Application a, boolean includeEmail) {
        return new ApplicationResponse(a.getId(), candidateRef(a.getCandidate(), includeEmail), jobRef(a.getJob()),
                stageRef(a.getStage()), a.getAppliedAt(), a.getStageEnteredAt(), secondsSince(a.getStageEnteredAt()),
                userRef(a.getJob().getRecruiter()), a.isOnHold(), a.getHoldReason(), a.getOnHoldAt());
    }

    public ApplicationSummary applicationSummary(Application a) {
        return new ApplicationSummary(a.getId(), a.getJob().getId(), a.getJob().getTitle(), stageRef(a.getStage()),
                a.getAppliedAt(), a.getStageEnteredAt(), a.isOnHold());
    }

    public PipelineCard pipelineCard(Application a) {
        Candidate c = a.getCandidate();
        return new PipelineCard(a.getId(), c.getId(), c.getFullName(), c.getEmail(), c.getLocation(), c.getSkills(),
                a.getJob().getId(), a.getJob().getTitle(), userRef(a.getJob().getRecruiter()), a.getAppliedAt(),
                a.getStageEnteredAt(), secondsSince(a.getStageEnteredAt()), a.isOnHold(), a.getHoldReason());
    }

    public StageHistoryResponse history(ApplicationStageHistory h) {
        Instant end = h.getExitedAt() != null ? h.getExitedAt() : clock.instant();
        long duration = Math.max(0, Duration.between(h.getEnteredAt(), end).getSeconds());
        return new StageHistoryResponse(h.getId(), stageRef(h.getFromStage()), stageRef(h.getToStage()),
                userRef(h.getChangedBy()), h.getComment(), h.getEnteredAt(), h.getExitedAt(), duration);
    }

    public ResumeResponse resume(Resume r, boolean current) {
        return new ResumeResponse(r.getId(), r.getCandidate().getId(), r.getOriginalFilename(), r.getContentType(),
                r.getSizeBytes(), r.getUploadedAt(), userRef(r.getUploadedBy()), current);
    }

    public NoteResponse note(CandidateNote n) {
        return new NoteResponse(n.getId(), n.getCandidate().getId(),
                n.getApplication() == null ? null : n.getApplication().getId(), n.getContent(),
                userRef(n.getAuthor()), n.getCreatedAt());
    }

    public FeedbackResponse feedback(InterviewFeedback f) {
        return new FeedbackResponse(f.getId(), f.getInterview().getId(), userRef(f.getInterviewer()),
                f.getTechnicalRating(), f.getCommunicationRating(), f.getProblemSolvingRating(), f.getOverallRating(),
                f.getStrengths(), f.getImprovements(), f.getRecommendation(), f.getSubmittedAt());
    }

    public InterviewResponse interview(Interview i, InterviewFeedback feedback, boolean includeCandidateEmail) {
        Application a = i.getApplication();
        User interviewer = i.getInterviewer();
        return new InterviewResponse(i.getId(), a.getId(), candidateRef(a.getCandidate(), includeCandidateEmail),
                new JobRef(a.getJob().getId(), a.getJob().getTitle(), a.getJob().getDepartment()),
                new PersonRef(interviewer.getId(), interviewer.getFullName(), interviewer.getEmail()),
                userRef(i.getScheduledBy()), i.getInterviewDate(), i.getStartTime(), i.getEndTime(), i.getType(),
                i.getRoundType(),
                i.getMeetingLink(), i.getLocation(), i.getStatus(), i.getCancelReason(), i.getRescheduleCount(),
                i.getNotes(), i.getInstructions(), feedback == null ? null : feedback(feedback),
                feedback == null ? null : feedback.getOverallRating(), i.getCreatedAt());
    }

    public NotificationResponse notification(Notification n) {
        return new NotificationResponse(n.getId(), n.getType(), n.getTitle(), n.getMessage(), n.getLink(),
                n.getReferenceType(), n.getReferenceId(), n.isReadFlag(), n.getCreatedAt());
    }
}
