package com.hireflow.dto;

import com.hireflow.dto.CommonDtos.JobRef;
import com.hireflow.dto.CommonDtos.PersonRef;
import com.hireflow.dto.CommonDtos.StageRef;
import com.hireflow.dto.CommonDtos.UserRef;
import com.hireflow.dto.StageDtos.StageResponse;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class ApplicationDtos {

    private ApplicationDtos() { }

    public record ApplicationCreateRequest(@NotNull Long candidateId, @NotNull Long jobId) { }

    public record StageChangeRequest(@NotBlank String stage, @Size(max = 1000) String comment) { }

    public record HoldRequest(boolean onHold, @Size(max = 500) String reason) { }

    public record ApplicationResponse(Long id, PersonRef candidate, JobRef job, StageRef stage,
                                      Instant appliedAt, Instant stageEnteredAt, long secondsInStage,
                                      UserRef recruiter, boolean onHold, String holdReason, Instant onHoldAt) {
        public ApplicationResponse(Long id, PersonRef candidate, JobRef job, StageRef stage,
                                   Instant appliedAt, Instant stageEnteredAt, long secondsInStage,
                                   UserRef recruiter) {
            this(id, candidate, job, stage, appliedAt, stageEnteredAt, secondsInStage, recruiter, false, null, null);
        }
    }

    public record StageHistoryResponse(Long id, StageRef fromStage, StageRef toStage, UserRef changedBy,
                                       String comment, Instant enteredAt, Instant exitedAt, long durationSeconds) { }

    public record ApplicationHistoryBundle(Long applicationId, String jobTitle, List<StageHistoryResponse> entries) { }

    public record PipelineCard(Long applicationId, Long candidateId, String candidateName, String email,
                               String location, List<String> skills, Long jobId, String jobTitle,
                               UserRef recruiter, Instant appliedAt, Instant stageEnteredAt, long secondsInStage,
                               boolean onHold, String holdReason) {
        public PipelineCard(Long applicationId, Long candidateId, String candidateName, String email,
                            String location, List<String> skills, Long jobId, String jobTitle,
                            UserRef recruiter, Instant appliedAt, Instant stageEnteredAt, long secondsInStage) {
            this(applicationId, candidateId, candidateName, email, location, skills, jobId, jobTitle,
                    recruiter, appliedAt, stageEnteredAt, secondsInStage, false, null);
        }
    }

    public record PipelineColumn(StageResponse stage, int count, List<PipelineCard> cards) { }

    public record PipelineResponse(List<PipelineColumn> columns) { }
}
