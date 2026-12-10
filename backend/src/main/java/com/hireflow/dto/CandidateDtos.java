package com.hireflow.dto;

import com.hireflow.dto.CommonDtos.StageRef;
import com.hireflow.dto.CommonDtos.UserRef;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class CandidateDtos {

    private CandidateDtos() { }

    private static final String URL_REGEX = "^https?://\\S+$";

    public record CandidateRequest(
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Email @Size(max = 190) String email,
            @Size(max = 30) String phone,
            @Size(max = 120) String location,
            @Size(max = 40) List<@NotBlank @Size(max = 60) String> skills,
            @DecimalMin("0") @DecimalMax("60") BigDecimal experienceYears,
            @Size(max = 255) String education,
            @Size(max = 255) @Pattern(regexp = URL_REGEX, message = "must be an http(s) URL") String linkedinUrl,
            @Size(max = 255) @Pattern(regexp = URL_REGEX, message = "must be an http(s) URL") String portfolioUrl,
            Long jobId) { }

    public record ApplicationSummary(Long id, Long jobId, String jobTitle, StageRef stage,
                                     Instant appliedAt, Instant stageEnteredAt) { }

    public record CandidateResponse(
            Long id, String fullName, String email, String phone, String location, List<String> skills,
            BigDecimal experienceYears, String education, String linkedinUrl, String portfolioUrl,
            Instant createdAt, Instant updatedAt, long applicationCount, boolean hasResume,
            ApplicationSummary currentApplication) { }

    public record CandidateDetailResponse(
            Long id, String fullName, String email, String phone, String location, List<String> skills,
            BigDecimal experienceYears, String education, String linkedinUrl, String portfolioUrl,
            Instant createdAt, Instant updatedAt, long applicationCount, boolean hasResume,
            ApplicationSummary currentApplication,
            List<ApplicationDtos.ApplicationResponse> applications, List<ResumeResponse> resumes) { }

    public record NoteRequest(@NotBlank @Size(max = 4000) String content, Long applicationId) { }

    public record NoteResponse(Long id, Long candidateId, Long applicationId, String content,
                               UserRef author, Instant createdAt) { }

    public record ResumeResponse(Long id, Long candidateId, String originalFilename, String contentType,
                                 long sizeBytes, Instant uploadedAt, UserRef uploadedBy, boolean current) { }
}
