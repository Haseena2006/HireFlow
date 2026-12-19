package com.hireflow.service.impl;

import com.hireflow.domain.RecruitmentStage;
import com.hireflow.domain.StageCode;
import com.hireflow.dto.StageDtos.StageResponse;
import com.hireflow.dto.StageDtos.StageUpdateRequest;
import com.hireflow.exception.BadRequestException;
import com.hireflow.exception.NotFoundException;
import com.hireflow.mapper.DtoMapper;
import com.hireflow.repository.StageRepository;
import com.hireflow.service.StageService;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class StageServiceImpl implements StageService {

    /** Stages the pipeline and analytics depend on; they must stay active. */
    private static final Set<String> MANDATORY = Set.of(
            StageCode.APPLIED.name(), StageCode.INTERVIEW.name(),
            StageCode.REJECTED.name(), StageCode.HIRED.name());

    private final StageRepository stageRepository;
    private final DtoMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public List<StageResponse> list() {
        return stageRepository.findAllByOrderByDisplayOrderAscIdAsc().stream().map(mapper::stage).toList();
    }

    @Override
    @Transactional
    public StageResponse update(Integer id, StageUpdateRequest request) {
        RecruitmentStage stage = stageRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Stage not found"));
        if (MANDATORY.contains(stage.getCode()) && !request.active()) {
            throw new BadRequestException("The " + stage.getName() + " stage cannot be deactivated");
        }
        stage.setName(request.name().trim());
        stage.setColor(request.color());
        stage.setDisplayOrder(request.displayOrder());
        stage.setActive(request.active());
        return mapper.stage(stage);
    }
}
