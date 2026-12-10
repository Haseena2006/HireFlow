package com.hireflow.service;

import com.hireflow.dto.AnalyticsDtos.Overview;

public interface AnalyticsService {
    Overview overview(int days);
}
