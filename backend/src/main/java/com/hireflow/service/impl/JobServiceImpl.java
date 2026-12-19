package com.hireflow.service.impl;

import com.hireflow.domain.*;
import com.hireflow.dto.CommonDtos.PageResponse;
import com.hireflow.dto.JobDtos.*;
import com.hireflow.exception.BadRequestException;
import com.hireflow.exception.ConflictException;
import com.hireflow.exception.ForbiddenException;
import com.hireflow.exception.NotFoundException;
import com.hireflow.mapper.DtoMapper;
import com.hireflow.repository.ApplicationRepository;
import com.hireflow.repository.JobRepository;
import com.hireflow.repository.UserRepository;
import com.hireflow.security.UserPrincipal;
import com.hireflow.service.AuditLogService;
import com.hireflow.service.JobService;
import com.hireflow.util.SpecUtil;
import jakarta.persistence.criteria.Predicate;
import java.time.Clock;
import java.time.LocalDate;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JobServiceImpl implements JobService {

    private final JobRepository jobRepository;
    private final ApplicationRepository applicationRepository;
    private final UserRepository userRepository;
    private final DtoMapper mapper;
    private final Clock clock;
    private final AuditLogService auditLogService;

    public JobServiceImpl(JobRepository jobRepository, ApplicationRepository applicationRepository,
                          UserRepository userRepository, DtoMapper mapper, Clock clock) {
        this(jobRepository, applicationRepository, userRepository, mapper, clock, null);
    }

    @Autowired
    public JobServiceImpl(JobRepository jobRepository, ApplicationRepository applicationRepository,
                          UserRepository userRepository, DtoMapper mapper, Clock clock,
                          AuditLogService auditLogService) {
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
        this.userRepository = userRepository;
        this.mapper = mapper;
        this.clock = clock;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<JobResponse> list(String q, JobStatus status, String department, EmploymentType type,
                                          ExperienceLevel level, Long recruiterId, Pageable pageable) {
        Specification<Job> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (SpecUtil.hasText(q)) {
                String like = SpecUtil.contains(q);
                ps.add(cb.or(
                        cb.like(cb.lower(root.get("title")), like, SpecUtil.ESCAPE),
                        cb.like(cb.lower(root.get("department")), like, SpecUtil.ESCAPE),
                        cb.like(cb.lower(root.get("location")), like, SpecUtil.ESCAPE),
                        cb.like(cb.lower(root.get("requiredSkillsRaw")), like, SpecUtil.ESCAPE)));
            }
            if (status != null) {
                ps.add(cb.equal(root.get("status"), status));
            }
            if (SpecUtil.hasText(department)) {
                ps.add(cb.equal(cb.lower(root.get("department")), department.trim().toLowerCase()));
            }
            if (type != null) {
                ps.add(cb.equal(root.get("employmentType"), type));
            }
            if (level != null) {
                ps.add(cb.equal(root.get("experienceLevel"), level));
            }
            if (recruiterId != null) {
                ps.add(cb.equal(root.get("recruiter").get("id"), recruiterId));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        Page<Job> page = jobRepository.findAll(spec, pageable);
        Map<Long, Long> counts = applicationCounts(page.getContent().stream().map(Job::getId).toList());
        return PageResponse.of(page.map(j -> mapper.job(j, counts.getOrDefault(j.getId(), 0L))));
    }

    @Override
    @Transactional(readOnly = true)
    public JobResponse get(Long id) {
        Job job = find(id);
        return toResponse(job);
    }

    @Override
    @Transactional
    public JobResponse create(UserPrincipal actor, JobRequest request) {
        validate(request, true);
        Job job = new Job();
        apply(job, request);
        job.setStatus(JobStatus.DRAFT);
        job.setRecruiter(resolveRecruiter(actor, request.recruiterId()));
        job = jobRepository.save(job);
        audit(actor, "JOB_CREATED", job.getId(), "Created job '" + job.getTitle() + "'");
        return toResponse(job);
    }

    @Override
    @Transactional
    public JobResponse update(UserPrincipal actor, Long id, JobRequest request) {
        Job job = find(id);
        assertCanModify(actor, job);
        boolean closingChanged = !Objects.equals(job.getClosingDate(), request.closingDate());
        validate(request, closingChanged);
        apply(job, request);
        if (actor.isAdmin() && request.recruiterId() != null) {
            job.setRecruiter(resolveRecruiter(actor, request.recruiterId()));
        }
        audit(actor, "JOB_UPDATED", job.getId(), "Updated job '" + job.getTitle() + "'");
        return toResponse(job);
    }

    @Override
    @Transactional
    public JobResponse publish(UserPrincipal actor, Long id) {
        Job job = find(id);
        assertCanModify(actor, job);
        if (job.getStatus() == JobStatus.PUBLISHED) {
            throw new ConflictException("Job is already published");
        }
        if (job.getClosingDate() != null && job.getClosingDate().isBefore(LocalDate.now(clock))) {
            throw new ConflictException("The closing date is in the past. Update it before publishing");
        }
        job.setStatus(JobStatus.PUBLISHED);
        job.setPublishedAt(clock.instant());
        job.setClosedAt(null);
        audit(actor, "JOB_PUBLISHED", job.getId(), "Published job '" + job.getTitle() + "'");
        return toResponse(job);
    }

    @Override
    @Transactional
    public JobResponse pause(UserPrincipal actor, Long id) {
        Job job = find(id);
        assertCanModify(actor, job);
        if (job.getStatus() != JobStatus.PUBLISHED) {
            throw new ConflictException("Only published jobs can be paused");
        }
        job.setStatus(JobStatus.PAUSED);
        audit(actor, "JOB_PAUSED", job.getId(), "Paused job '" + job.getTitle() + "'");
        return toResponse(job);
    }

    @Override
    @Transactional
    public JobResponse close(UserPrincipal actor, Long id) {
        Job job = find(id);
        assertCanModify(actor, job);
        if (job.getStatus() == JobStatus.CLOSED) {
            throw new ConflictException("Job is already closed");
        }
        job.setStatus(JobStatus.CLOSED);
        job.setClosedAt(clock.instant());
        audit(actor, "JOB_CLOSED", job.getId(), "Closed job '" + job.getTitle() + "'");
        return toResponse(job);
    }

    @Override
    @Transactional
    public void delete(UserPrincipal actor, Long id) {
        Job job = find(id);
        assertCanModify(actor, job);
        if (applicationRepository.existsByJobId(id)) {
            throw new ConflictException("Jobs with applications cannot be deleted. Close the job instead");
        }
        String title = job.getTitle();
        jobRepository.delete(job);
        audit(actor, "JOB_DELETED", id, "Deleted job '" + title + "'");
    }

    @Override
    @Transactional(readOnly = true)
    public List<JobOption> options() {
        return jobRepository.findAllByOrderByTitleAsc().stream()
                .map(j -> new JobOption(j.getId(), j.getTitle(), j.getStatus())).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> departments() {
        return jobRepository.findDistinctDepartments();
    }

    // ------------------------------------------------------------------ helpers

    private Job find(Long id) {
        return jobRepository.findById(id).orElseThrow(() -> new NotFoundException("Job not found"));
    }

    private JobResponse toResponse(Job job) {
        return mapper.job(job, applicationCounts(List.of(job.getId())).getOrDefault(job.getId(), 0L));
    }

    private Map<Long, Long> applicationCounts(Collection<Long> ids) {
        Map<Long, Long> result = new HashMap<>();
        if (ids.isEmpty()) {
            return result;
        }
        for (Object[] row : applicationRepository.countByJobIds(ids)) {
            result.put((Long) row[0], (Long) row[1]);
        }
        return result;
    }

    private void assertCanModify(UserPrincipal actor, Job job) {
        if (!actor.isAdmin() && !job.getRecruiter().getId().equals(actor.getId())) {
            throw new ForbiddenException("Only the job's recruiter or an administrator can modify this job");
        }
    }

    private User resolveRecruiter(UserPrincipal actor, Long recruiterId) {
        if (recruiterId == null || !actor.isAdmin()) {
            return userRepository.getReferenceById(actor.getId());
        }
        User user = userRepository.findById(recruiterId)
                .orElseThrow(() -> new BadRequestException("Recruiter not found"));
        if (!user.isEnabled() || user.getRoleName() == RoleName.INTERVIEWER
                || user.getRoleName() == RoleName.CANDIDATE) {
            throw new BadRequestException("The selected user cannot own jobs");
        }
        return user;
    }

    private void validate(JobRequest r, boolean checkClosingDate) {
        if (r.salaryMin() != null && r.salaryMax() != null && r.salaryMin().compareTo(r.salaryMax()) > 0) {
            throw new BadRequestException("Minimum salary cannot exceed maximum salary");
        }
        if (checkClosingDate && r.closingDate() != null && r.closingDate().isBefore(LocalDate.now(clock))) {
            throw new BadRequestException("Closing date cannot be in the past");
        }
    }

    private void apply(Job job, JobRequest r) {
        job.setTitle(r.title().trim());
        job.setDepartment(r.department().trim());
        job.setLocation(r.location().trim());
        job.setEmploymentType(r.employmentType());
        job.setExperienceLevel(r.experienceLevel());
        job.setWorkMode(r.workMode() != null ? r.workMode() : WorkMode.ONSITE);
        job.setSalaryMin(r.salaryMin());
        job.setSalaryMax(r.salaryMax());
        job.setSalaryCurrency(r.salaryCurrency() == null ? "INR" : r.salaryCurrency());
        job.setDescription(r.description().trim());
        job.setRequiredSkills(Skills.normalise(r.requiredSkills()));
        job.setResponsibilities(r.responsibilities());
        job.setRequirements(r.requirements());
        job.setClosingDate(r.closingDate());
    }

    private void audit(UserPrincipal actor, String action, Long entityId, String summary) {
        if (auditLogService != null) {
            auditLogService.record(actor, action, "JOB", entityId, summary);
        }
    }
}
