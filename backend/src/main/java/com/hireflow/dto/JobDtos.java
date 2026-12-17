package com.hireflow.dto;

import com.hireflow.domain.EmploymentType;
import com.hireflow.domain.ExperienceLevel;
import com.hireflow.domain.JobStatus;
import com.hireflow.domain.WorkMode;
import com.hireflow.dto.CommonDtos.UserRef;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class JobDtos {

    private JobDtos() { }

    public record JobRequest(
            @NotBlank @Size(max = 160) String title,
            @NotBlank @Size(max = 100) String department,
            @NotBlank @Size(max = 120) String location,
            @NotNull EmploymentType employmentType,
            @NotNull ExperienceLevel experienceLevel,
            @NotNull WorkMode workMode,
            @DecimalMin("0") BigDecimal salaryMin,
            @DecimalMin("0") BigDecimal salaryMax,
            @Pattern(regexp = "^[A-Z]{3}$", message = "must be a 3-letter ISO currency code") String salaryCurrency,
            @NotBlank @Size(max = 10000) String description,
            @Size(max = 30) List<@NotBlank @Size(max = 60) String> requiredSkills,
            @Size(max = 10000) String responsibilities,
            @Size(max = 10000) String requirements,
            LocalDate closingDate,
            Long recruiterId) { }

    public record JobResponse(
            Long id, String title, String department, String location,
            WorkMode workMode,
            EmploymentType employmentType, ExperienceLevel experienceLevel,
            BigDecimal salaryMin, BigDecimal salaryMax, String salaryCurrency,
            String description, List<String> requiredSkills, String responsibilities, String requirements,
            JobStatus status, LocalDate closingDate, Instant publishedAt, Instant closedAt,
            Instant createdAt, Instant updatedAt, UserRef recruiter, long applicationCount) { }

    public record JobOption(Long id, String title, JobStatus status) { }
}
