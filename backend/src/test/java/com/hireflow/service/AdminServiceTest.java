package com.hireflow.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.hireflow.TestData;
import com.hireflow.domain.AccountStatus;
import com.hireflow.domain.RoleName;
import com.hireflow.domain.User;
import com.hireflow.dto.AdminDtos.AdminOverview;
import com.hireflow.dto.AnalyticsDtos.*;
import com.hireflow.mapper.DtoMapper;
import com.hireflow.repository.UserRepository;
import com.hireflow.service.impl.AdminServiceImpl;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock UserRepository userRepository;
    @Mock AnalyticsService analyticsService;

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-06T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void overviewAggregatesUserCountsPendingRequestsAndAnalytics() {
        AdminServiceImpl service = new AdminServiceImpl(userRepository, analyticsService, new DtoMapper(clock));

        User pending = TestData.user(5L, "new@example.com", RoleName.RECRUITER);
        pending.setEnabled(false);
        pending.setStatus(AccountStatus.PENDING);

        when(userRepository.count()).thenReturn(12L);
        when(userRepository.countByStatus(AccountStatus.PENDING)).thenReturn(2L);
        when(userRepository.countByStatus(AccountStatus.APPROVED)).thenReturn(8L);
        when(userRepository.countByStatus(AccountStatus.REJECTED)).thenReturn(1L);
        when(userRepository.countByStatus(AccountStatus.DISABLED)).thenReturn(1L);
        when(userRepository.countByRole_Name(RoleName.RECRUITER)).thenReturn(6L);
        when(userRepository.countByRole_Name(RoleName.INTERVIEWER)).thenReturn(5L);
        when(userRepository.countByRole_Name(RoleName.ADMIN)).thenReturn(1L);
        when(userRepository.findTop5ByStatusOrderByCreatedAtDesc(AccountStatus.PENDING)).thenReturn(List.of(pending));

        Overview analytics = new Overview(
                90,
                new Summary(4, 2, 10, 15, 6, 3, 1, 2, 1, 13.3, 12.0),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                new InterviewOutcomes(List.of(), List.of(), null),
                List.of(),
                List.of(),
                List.of(new StatusCount("PUBLISHED", 2)));
        when(analyticsService.overview(90)).thenReturn(analytics);

        AdminOverview result = service.overview(90);

        assertEquals(12L, result.users().totalUsers());
        assertEquals(2L, result.users().pendingUsers());
        assertEquals(8L, result.users().approvedUsers());
        assertEquals(6L, result.users().totalRecruiters());
        assertEquals(5L, result.users().totalInterviewers());
        assertEquals(1, result.pendingRegistrations().size());
        assertEquals(AccountStatus.PENDING, result.pendingRegistrations().get(0).status());
        assertSame(analytics, result.analytics());
    }
}
