package com.hireflow.web;

import com.hireflow.dto.StageDtos.StageResponse;
import com.hireflow.dto.StageDtos.StageUpdateRequest;
import com.hireflow.service.StageService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/stages")
@RequiredArgsConstructor
public class StageController {

    private final StageService stageService;

    @GetMapping
    public List<StageResponse> list() {
        return stageService.list();
    }

    @PutMapping("/{id}")
    @PreAuthorize(Roles.ADMIN)
    public StageResponse update(@PathVariable Integer id, @Valid @RequestBody StageUpdateRequest request) {
        return stageService.update(id, request);
    }
}
