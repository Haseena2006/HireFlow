package com.hireflow.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import com.hireflow.dto.AnalyticsDtos.*;
import com.hireflow.exception.BadRequestException;
import com.hireflow.repository.AnalyticsRepository;
import com.hireflow.service.impl.AnalyticsServiceImpl;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class AnalyticsServiceTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-05T10:00:00Z"), ZoneOffset.UTC);
    private final AnalyticsRepository repository = mock(AnalyticsRepository.class);
    private final AnalyticsServiceImpl service = new AnalyticsServiceImpl(repository, clock);

    @Test
    void periodMustBeBetweenAWeekAndAYear() {
        assertThrows(BadRequestException.class, () -> service.overview(6));
        assertThrows(BadRequestException.class, () -> service.overview(366));
    }

    @Test
    void overviewIsAssembledFromRepositoryResultsForTheRequestedWindow() {
        Summary summary = new Summary(10, 7, 30, 38, 12, 3, 2, 5, 3, 13.2, 14.9);
        when(repository.summary(any(), any())).thenReturn(summary);
        when(repository.applicationsOverTime(any(), any(), any())).thenReturn(List.of(new DailyCount(LocalDate.of(2026, 12, 5), 2)));
        when(repository.candidatesByStage()).thenReturn(List.of());
        when(repository.applicationsByJob()).thenReturn(List.of());
        when(repository.hiringTrends(any(), any())).thenReturn(List.of());
        when(repository.interviewsByStatus()).thenReturn(List.of(new StatusCount("COMPLETED", 8)));
        when(repository.feedbackByRecommendation()).thenReturn(List.of());
        when(repository.averageRating()).thenReturn(4.4);
        when(repository.funnel()).thenReturn(List.of());
        when(repository.jobPerformance()).thenReturn(List.of());
        when(repository.jobsByStatus()).thenReturn(List.of());

        Overview overview = service.overview(30);

        assertEquals(30, overview.periodDays());
        assertSame(summary, overview.summary());
        assertEquals(4.4, overview.interviewOutcomes().averageRating());
        // 30-day window ending today => starts 29 days earlier, at the start of that day in UTC
        verify(repository).summary(Instant.parse("2026-11-06T00:00:00Z"), LocalDate.of(2026, 12, 5));
        verify(repository).applicationsOverTime(LocalDate.of(2026, 11, 6), LocalDate.of(2026, 12, 5), "UTC");
    }
}
