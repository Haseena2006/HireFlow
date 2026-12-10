package com.hireflow.web;

import com.hireflow.domain.EmploymentType;
import com.hireflow.domain.ExperienceLevel;
import com.hireflow.domain.JobStatus;
import com.hireflow.dto.CommonDtos.PageResponse;
import com.hireflow.dto.JobDtos.*;
import com.hireflow.security.UserPrincipal;
import com.hireflow.service.JobService;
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
@RequestMapping("/api/jobs")
@PreAuthorize(Roles.STAFF)
@RequiredArgsConstructor
public class JobController {

    private static final Set<String> SORT_FIELDS = Set.of("createdAt", "title", "closingDate", "status", "department");

    private final JobService jobService;

    @GetMapping
    public PageResponse<JobResponse> list(@RequestParam(required = false) String q,
                                          @RequestParam(required = false) JobStatus status,
                                          @RequestParam(required = false) String department,
                                          @RequestParam(required = false) EmploymentType employmentType,
                                          @RequestParam(required = false) ExperienceLevel experienceLevel,
                                          @RequestParam(required = false) Long recruiterId,
                                          @RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "10") int size,
                                          @RequestParam(required = false) String sort) {
        return jobService.list(q, status, department, employmentType, experienceLevel, recruiterId,
                PageUtil.of(page, size, sort, SORT_FIELDS, "createdAt", Sort.Direction.DESC));
    }

    @GetMapping("/options")
    public List<JobOption> options() {
        return jobService.options();
    }

    @GetMapping("/departments")
    public List<String> departments() {
        return jobService.departments();
    }

    @GetMapping("/{id}")
    public JobResponse get(@PathVariable Long id) {
        return jobService.get(id);
    }

    @PostMapping
    public ResponseEntity<JobResponse> create(@AuthenticationPrincipal UserPrincipal actor,
                                              @Valid @RequestBody JobRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(jobService.create(actor, request));
    }

    @PutMapping("/{id}")
    public JobResponse update(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id,
                              @Valid @RequestBody JobRequest request) {
        return jobService.update(actor, id, request);
    }

    @PostMapping("/{id}/publish")
    public JobResponse publish(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id) {
        return jobService.publish(actor, id);
    }

    @PostMapping("/{id}/pause")
    public JobResponse pause(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id) {
        return jobService.pause(actor, id);
    }

    @PostMapping("/{id}/close")
    public JobResponse close(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id) {
        return jobService.close(actor, id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id) {
        jobService.delete(actor, id);
        return ResponseEntity.noContent().build();
    }
}
