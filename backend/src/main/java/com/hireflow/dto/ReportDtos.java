package com.hireflow.dto;

import com.hireflow.dto.CommonDtos.StageRef;
import java.time.LocalDate;
import java.util.List;

public final class ReportDtos {

    private ReportDtos() { }

    public record RecruitmentSummary(
            long totalJobs,
            long activeJobs,
            long totalCandidates,
            long totalApplications,
            long newApplications,
            long interviewsScheduled,
            long selectedCandidates,
            long hiredCandidates,
            long rejectedCandidates,
            double hiringConversionRate,
            Double averageTimeToHireDays
    ) { }

    public record ApplicationReportRow(
            Long id,
            String candidateName,
            String candidateEmail,
            String jobTitle,
            String department,
            StageRef stage,
            LocalDate appliedAt,
            long daysInStage
    ) { }

    public record CandidateReportRow(
            Long id,
            String fullName,
            String email,
            String location,
            Double experienceYears,
            List<String> skills,
            long applicationCount,
            StageRef currentStage
    ) { }

    public record HiringRejectionStats(
            long totalApplications,
            long hiredCount,
            long rejectedCount,
            double hiringRate,
            double rejectionRate,
            List<StageCount> byStage
    ) { }

    public record StageCount(String code, String name, String color, long count) { }

    public record ReportRequest(
            LocalDate fromDate,
            LocalDate toDate,
            Long jobId,
            Integer stageId,
            String department
    ) { }

    /** One job option for dropdown filters. */
    public record JobOption(Long id, String title, String department) { }

    /** Paginated result wrapper for report list endpoints. */
    public record ReportPage<T>(List<T> content, int page, int size, long totalElements, int totalPages) { }
}
