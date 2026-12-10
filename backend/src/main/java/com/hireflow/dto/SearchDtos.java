package com.hireflow.dto;

import com.hireflow.domain.JobStatus;
import java.util.List;

public final class SearchDtos {

    private SearchDtos() { }

    public record CandidateHit(Long id, String fullName, String email, String subtitle) { }

    public record JobHit(Long id, String title, JobStatus status, String subtitle) { }

    public record SearchResponse(List<CandidateHit> candidates, List<JobHit> jobs) { }
}
