package com.hireflow.dto;

import java.time.LocalDate;
import java.util.List;

public final class AnalyticsDtos {

    private AnalyticsDtos() { }

    public record Summary(long totalJobs, long activeJobs, long totalCandidates, long totalApplications,
                          long newApplications, long interviewsScheduled, long selectedCandidates,
                          long hiredCandidates, long rejectedCandidates, double hiringConversionRate,
                          Double averageTimeToHireDays) { }

    public record DailyCount(LocalDate date, long count) { }

    public record StageCount(String stage, String name, String color, long count) { }

    public record JobCount(Long jobId, String title, long count) { }

    public record MonthlyTrend(String month, long applications, long hires) { }

    public record StatusCount(String status, long count) { }

    public record RecommendationCount(String recommendation, long count) { }

    public record InterviewOutcomes(List<StatusCount> byStatus, List<RecommendationCount> byRecommendation,
                                    Double averageRating) { }

    public record JobPerformance(Long jobId, String title, String status, long applications, long interviews,
                                 long hired, double conversionRate, Double averageDaysToHire) { }

    public record Overview(int periodDays, Summary summary, List<DailyCount> applicationsOverTime,
                           List<StageCount> candidatesByStage, List<JobCount> applicationsByJob,
                           List<MonthlyTrend> hiringTrends, InterviewOutcomes interviewOutcomes,
                           List<StageCount> funnel, List<JobPerformance> jobPerformance,
                           List<StatusCount> jobsByStatus) { }
}
