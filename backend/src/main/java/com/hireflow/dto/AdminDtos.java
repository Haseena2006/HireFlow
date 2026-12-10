package com.hireflow.dto;

import com.hireflow.dto.AnalyticsDtos.Overview;
import com.hireflow.dto.AuthDtos.UserResponse;
import java.util.List;

public final class AdminDtos {

    private AdminDtos() { }

    public record UserStats(long totalUsers, long pendingUsers, long approvedUsers, long rejectedUsers,
                            long disabledUsers, long totalRecruiters, long totalInterviewers,
                            long totalAdmins) { }

    public record AdminOverview(UserStats users, List<UserResponse> pendingRegistrations, Overview analytics) { }
}
