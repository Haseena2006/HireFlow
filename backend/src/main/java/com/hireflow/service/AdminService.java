package com.hireflow.service;

import com.hireflow.dto.AdminDtos.AdminOverview;

public interface AdminService {
    AdminOverview overview(int days);
}
