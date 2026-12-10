package com.hireflow.service;

import com.hireflow.domain.Application;
import com.hireflow.domain.Candidate;
import com.hireflow.domain.Job;
import com.hireflow.dto.ApplicationDtos.*;
import com.hireflow.dto.CommonDtos.PageResponse;
import com.hireflow.security.UserPrincipal;
import java.util.List;
import org.springframework.data.domain.Pageable;

public interface ApplicationService {

    /** Creates an application in the APPLIED stage and records the first history entry. */
    Application apply(Candidate candidate, Job job, UserPrincipal actor);

    ApplicationResponse create(UserPrincipal actor, ApplicationCreateRequest request);
    PageResponse<ApplicationResponse> list(Long jobId, String stage, String q, Pageable pageable);
    ApplicationResponse changeStage(UserPrincipal actor, Long id, StageChangeRequest request);
    List<StageHistoryResponse> history(Long id);
    PipelineResponse pipeline(Long jobId, Long recruiterId);
}
