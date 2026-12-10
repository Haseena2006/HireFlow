package com.hireflow.service;

import com.hireflow.domain.EmploymentType;
import com.hireflow.domain.ExperienceLevel;
import com.hireflow.domain.JobStatus;
import com.hireflow.dto.CommonDtos.PageResponse;
import com.hireflow.dto.JobDtos.*;
import com.hireflow.security.UserPrincipal;
import java.util.List;
import org.springframework.data.domain.Pageable;

public interface JobService {
    PageResponse<JobResponse> list(String q, JobStatus status, String department, EmploymentType type,
                                   ExperienceLevel level, Long recruiterId, Pageable pageable);
    JobResponse get(Long id);
    JobResponse create(UserPrincipal actor, JobRequest request);
    JobResponse update(UserPrincipal actor, Long id, JobRequest request);
    JobResponse publish(UserPrincipal actor, Long id);
    JobResponse pause(UserPrincipal actor, Long id);
    JobResponse close(UserPrincipal actor, Long id);
    void delete(UserPrincipal actor, Long id);
    List<JobOption> options();
    List<String> departments();
}
