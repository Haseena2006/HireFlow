package com.hireflow.web;

import com.hireflow.dto.ApplicationDtos.*;
import com.hireflow.dto.CommonDtos.PageResponse;
import com.hireflow.security.UserPrincipal;
import com.hireflow.service.ApplicationService;
import com.hireflow.util.PageUtil;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@PreAuthorize(Roles.STAFF)
@RequiredArgsConstructor
public class ApplicationController {

    private static final Set<String> SORT_FIELDS = Set.of("appliedAt", "stageEnteredAt");

    private final ApplicationService applicationService;

    @PostMapping("/applications")
    public ResponseEntity<ApplicationResponse> create(@AuthenticationPrincipal UserPrincipal actor,
                                                      @Valid @RequestBody ApplicationCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationService.create(actor, request));
    }

    @GetMapping("/applications")
    public PageResponse<ApplicationResponse> list(@RequestParam(required = false) Long jobId,
                                                  @RequestParam(required = false) String stage,
                                                  @RequestParam(required = false) Boolean onHold,
                                                  @RequestParam(required = false) String q,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "10") int size,
                                                  @RequestParam(required = false) String sort) {
        return applicationService.list(jobId, stage, onHold, q,
                PageUtil.of(page, size, sort, SORT_FIELDS, "appliedAt", Sort.Direction.DESC));
    }

    @PutMapping("/applications/{id}/stage")
    public ApplicationResponse changeStage(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id,
                                           @Valid @RequestBody StageChangeRequest request) {
        return applicationService.changeStage(actor, id, request);
    }

    @PutMapping("/applications/{id}/hold")
    public ApplicationResponse toggleHold(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id,
                                          @Valid @RequestBody HoldRequest request) {
        return applicationService.toggleHold(actor, id, request);
    }

    @GetMapping("/applications/{id}/history")
    public List<StageHistoryResponse> history(@PathVariable Long id) {
        return applicationService.history(id);
    }

    @GetMapping("/pipeline")
    public PipelineResponse pipeline(@RequestParam(required = false) Long jobId,
                                     @RequestParam(required = false) Long recruiterId,
                                     @RequestParam(required = false) Boolean onHold) {
        return applicationService.pipeline(jobId, recruiterId, onHold);
    }
}
