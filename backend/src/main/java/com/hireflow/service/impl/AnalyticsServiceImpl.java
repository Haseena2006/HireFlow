package com.hireflow.service.impl;

import com.hireflow.dto.AnalyticsDtos.InterviewOutcomes;
import com.hireflow.dto.AnalyticsDtos.Overview;
import com.hireflow.exception.BadRequestException;
import com.hireflow.repository.AnalyticsRepository;
import com.hireflow.service.AnalyticsService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AnalyticsServiceImpl implements AnalyticsService {

    private final AnalyticsRepository repository;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public Overview overview(int days) {
        if (days < 7 || days > 365) {
            throw new BadRequestException("days must be between 7 and 365");
        }
        ZoneId zone = clock.getZone();
        String zoneName = zone.getId().equals("Z") ? "UTC" : zone.getId();
        LocalDate today = LocalDate.now(clock);
        LocalDate from = today.minusDays(days - 1L);
        Instant since = from.atStartOfDay(zone).toInstant();
        return new Overview(days,
                repository.summary(since, today),
                repository.applicationsOverTime(from, today, zoneName),
                repository.candidatesByStage(),
                repository.applicationsByJob(),
                repository.hiringTrends(today, zoneName),
                new InterviewOutcomes(repository.interviewsByStatus(), repository.feedbackByRecommendation(),
                        repository.averageRating()),
                repository.funnel(),
                repository.jobPerformance(),
                repository.jobsByStatus());
    }
}
