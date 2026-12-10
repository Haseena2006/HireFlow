package com.hireflow.service;

import com.hireflow.dto.StageDtos.StageResponse;
import com.hireflow.dto.StageDtos.StageUpdateRequest;
import java.util.List;

public interface StageService {
    List<StageResponse> list();
    StageResponse update(Integer id, StageUpdateRequest request);
}
