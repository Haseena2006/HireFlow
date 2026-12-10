package com.hireflow.service.impl;

import com.hireflow.domain.AccountStatus;
import com.hireflow.domain.RoleName;
import com.hireflow.dto.AdminDtos.AdminOverview;
import com.hireflow.dto.AdminDtos.UserStats;
import com.hireflow.dto.AuthDtos.UserResponse;
import com.hireflow.mapper.DtoMapper;
import com.hireflow.repository.UserRepository;
import com.hireflow.service.AdminService;
import com.hireflow.service.AnalyticsService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private final UserRepository userRepository;
    private final AnalyticsService analyticsService;
    private final DtoMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public AdminOverview overview(int days) {
        UserStats users = new UserStats(
                userRepository.count(),
                userRepository.countByStatus(AccountStatus.PENDING),
                userRepository.countByStatus(AccountStatus.APPROVED),
                userRepository.countByStatus(AccountStatus.REJECTED),
                userRepository.countByStatus(AccountStatus.DISABLED),
                userRepository.countByRole_Name(RoleName.RECRUITER),
                userRepository.countByRole_Name(RoleName.INTERVIEWER),
                userRepository.countByRole_Name(RoleName.ADMIN)
        );
        List<UserResponse> pending = userRepository.findTop5ByStatusOrderByCreatedAtDesc(AccountStatus.PENDING)
                .stream()
                .map(mapper::user)
                .toList();
        return new AdminOverview(users, pending, analyticsService.overview(days));
    }
}
