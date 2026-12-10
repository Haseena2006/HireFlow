package com.hireflow.service.impl;

import com.hireflow.domain.Candidate;
import com.hireflow.domain.Job;
import com.hireflow.dto.SearchDtos.*;
import com.hireflow.repository.CandidateRepository;
import com.hireflow.repository.InterviewRepository;
import com.hireflow.repository.JobRepository;
import com.hireflow.security.UserPrincipal;
import com.hireflow.service.SearchService;
import com.hireflow.util.SpecUtil;
import jakarta.persistence.criteria.Predicate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SearchServiceImpl implements SearchService {

    private static final int LIMIT = 5;

    private final CandidateRepository candidateRepository;
    private final JobRepository jobRepository;
    private final InterviewRepository interviewRepository;

    @Override
    @Transactional(readOnly = true)
    public SearchResponse search(UserPrincipal actor, String q) {
        if (q == null || q.trim().length() < 2) {
            return new SearchResponse(List.of(), List.of());
        }
        String like = SpecUtil.contains(q);
        PageRequest top = PageRequest.of(0, LIMIT, Sort.by("fullName"));
        boolean restricted = actor.isInterviewer();

        List<Long> allowedIds = restricted ? interviewRepository.findCandidateIdsForInterviewer(actor.getId()) : null;
        if (restricted && allowedIds.isEmpty()) {
            return new SearchResponse(List.of(), List.of());
        }
        Specification<Candidate> candidateSpec = (root, query, cb) -> {
            Predicate text = cb.or(cb.like(cb.lower(root.get("fullName")), like, SpecUtil.ESCAPE),
                    cb.like(cb.lower(root.get("email")), like, SpecUtil.ESCAPE));
            return restricted ? cb.and(text, root.get("id").in(allowedIds)) : text;
        };
        List<CandidateHit> candidates = candidateRepository.findAll(candidateSpec, top).stream()
                .map(c -> new CandidateHit(c.getId(), c.getFullName(), restricted ? null : c.getEmail(),
                        c.getLocation() == null ? "" : c.getLocation())).toList();

        List<JobHit> jobs = List.of();
        if (!restricted) {
            Specification<Job> jobSpec = (root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("title")), like, SpecUtil.ESCAPE),
                    cb.like(cb.lower(root.get("department")), like, SpecUtil.ESCAPE));
            jobs = jobRepository.findAll(jobSpec, PageRequest.of(0, LIMIT, Sort.by("title"))).stream()
                    .map(j -> new JobHit(j.getId(), j.getTitle(), j.getStatus(),
                            j.getDepartment() + " · " + j.getLocation())).toList();
        }
        return new SearchResponse(candidates, jobs);
    }
}
