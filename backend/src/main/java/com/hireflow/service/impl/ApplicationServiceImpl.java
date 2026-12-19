package com.hireflow.service.impl;

import com.hireflow.domain.*;
import com.hireflow.dto.ApplicationDtos.*;
import com.hireflow.dto.CommonDtos.PageResponse;
import com.hireflow.dto.StageDtos.StageResponse;
import com.hireflow.exception.BadRequestException;
import com.hireflow.exception.ConflictException;
import com.hireflow.exception.NotFoundException;
import com.hireflow.mapper.DtoMapper;
import com.hireflow.repository.*;
import com.hireflow.security.UserPrincipal;
import com.hireflow.service.ApplicationService;
import com.hireflow.service.AuditLogService;
import com.hireflow.service.NotificationService;
import com.hireflow.util.SpecUtil;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import java.time.Clock;
import java.time.Instant;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ApplicationServiceImpl implements ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final CandidateRepository candidateRepository;
    private final JobRepository jobRepository;
    private final StageRepository stageRepository;
    private final StageHistoryRepository historyRepository;
    private final UserRepository userRepository;
    private final NotificationService notifications;
    private final DtoMapper mapper;
    private final Clock clock;
    private final AuditLogService auditLogService;

    public ApplicationServiceImpl(ApplicationRepository applicationRepository, CandidateRepository candidateRepository,
                                  JobRepository jobRepository, StageRepository stageRepository,
                                  StageHistoryRepository historyRepository, UserRepository userRepository,
                                  NotificationService notifications, DtoMapper mapper, Clock clock) {
        this(applicationRepository, candidateRepository, jobRepository, stageRepository, historyRepository,
                userRepository, notifications, mapper, clock, null);
    }

    @Autowired
    public ApplicationServiceImpl(ApplicationRepository applicationRepository, CandidateRepository candidateRepository,
                                  JobRepository jobRepository, StageRepository stageRepository,
                                  StageHistoryRepository historyRepository, UserRepository userRepository,
                                  NotificationService notifications, DtoMapper mapper, Clock clock,
                                  AuditLogService auditLogService) {
        this.applicationRepository = applicationRepository;
        this.candidateRepository = candidateRepository;
        this.jobRepository = jobRepository;
        this.stageRepository = stageRepository;
        this.historyRepository = historyRepository;
        this.userRepository = userRepository;
        this.notifications = notifications;
        this.mapper = mapper;
        this.clock = clock;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional
    public Application apply(Candidate candidate, Job job, UserPrincipal actor) {
        if (job.getStatus() != JobStatus.PUBLISHED) {
            throw new ConflictException("Applications can only be created for published jobs");
        }
        if (applicationRepository.existsByCandidateIdAndJobId(candidate.getId(), job.getId())) {
            throw new ConflictException("This candidate has already applied to this job");
        }
        RecruitmentStage applied = stage(StageCode.APPLIED.name());
        Instant now = clock.instant();
        User actingUser = userRepository.getReferenceById(actor.getId());

        Application application = new Application();
        application.setCandidate(candidate);
        application.setJob(job);
        application.setStage(applied);
        application.setAppliedAt(now);
        application.setStageEnteredAt(now);
        application.setCreatedBy(actingUser);
        application = applicationRepository.save(application);

        ApplicationStageHistory entry = new ApplicationStageHistory();
        entry.setApplication(application);
        entry.setToStage(applied);
        entry.setChangedBy(actingUser);
        entry.setEnteredAt(now);
        historyRepository.save(entry);

        Long recruiterId = job.getRecruiter().getId();
        if (!recruiterId.equals(actor.getId())) {
            notifications.notifyUser(recruiterId, NotificationType.NEW_APPLICATION, "New application",
                    candidate.getFullName() + " applied for " + job.getTitle(),
                    "/app/candidates/" + candidate.getId(), "APPLICATION", application.getId(), null);
        }
        audit(actor, "APPLICATION_CREATED", application.getId(),
                candidate.getFullName() + " applied for " + job.getTitle());
        return application;
    }

    @Override
    @Transactional
    public ApplicationResponse create(UserPrincipal actor, ApplicationCreateRequest request) {
        Candidate candidate = candidateRepository.findById(request.candidateId())
                .orElseThrow(() -> new NotFoundException("Candidate not found"));
        Job job = jobRepository.findById(request.jobId()).orElseThrow(() -> new NotFoundException("Job not found"));
        return mapper.application(apply(candidate, job, actor), true);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ApplicationResponse> list(Long jobId, String stageCode, Boolean onHold, String q,
                                                  Pageable pageable) {
        Specification<Application> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (jobId != null) {
                ps.add(cb.equal(root.get("job").get("id"), jobId));
            }
            if (SpecUtil.hasText(stageCode)) {
                ps.add(cb.equal(root.get("stage").get("code"), parseStage(stageCode).name()));
            }
            if (onHold != null) {
                ps.add(cb.equal(root.get("onHold"), onHold));
            }
            if (SpecUtil.hasText(q)) {
                Join<Application, Candidate> c = root.join("candidate");
                Join<Application, Job> j = root.join("job");
                String like = SpecUtil.contains(q);
                ps.add(cb.or(cb.like(cb.lower(c.get("fullName")), like, SpecUtil.ESCAPE),
                        cb.like(cb.lower(c.get("email")), like, SpecUtil.ESCAPE),
                        cb.like(cb.lower(j.get("title")), like, SpecUtil.ESCAPE)));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return PageResponse.of(applicationRepository.findAll(spec, pageable).map(a -> mapper.application(a, true)));
    }

    @Override
    @Transactional
    public ApplicationResponse changeStage(UserPrincipal actor, Long id, StageChangeRequest request) {
        Application application = applicationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Application not found"));
        StageCode target = parseStage(request.stage());
        RecruitmentStage to = stage(target.name());
        RecruitmentStage from = application.getStage();

        if (!to.isActive()) {
            throw new BadRequestException("The " + to.getName() + " stage is not active");
        }
        if (from.getCode().equals(to.getCode())) {
            throw new BadRequestException("The candidate is already in the " + to.getName() + " stage");
        }
        if (StageCode.HIRED.name().equals(from.getCode())) {
            throw new ConflictException("Hired candidates cannot be moved to another stage");
        }

        Instant now = clock.instant();
        historyRepository.findFirstByApplicationIdAndExitedAtIsNullOrderByIdDesc(id)
                .ifPresent(open -> open.setExitedAt(now));

        ApplicationStageHistory entry = new ApplicationStageHistory();
        entry.setApplication(application);
        entry.setFromStage(from);
        entry.setToStage(to);
        entry.setChangedBy(userRepository.getReferenceById(actor.getId()));
        entry.setComment(request.comment() == null || request.comment().isBlank() ? null : request.comment().trim());
        entry.setEnteredAt(now);
        historyRepository.save(entry);

        application.setStage(to);
        application.setStageEnteredAt(now);
        if (StageCode.HIRED.name().equals(to.getCode()) || StageCode.REJECTED.name().equals(to.getCode())) {
            application.setOnHold(false);
            application.setHoldReason(null);
            application.setOnHoldAt(null);
        }

        Job job = application.getJob();
        Long recruiterId = job.getRecruiter().getId();
        if (!recruiterId.equals(actor.getId())) {
            notifications.notifyUser(recruiterId, NotificationType.STAGE_CHANGED, "Candidate stage changed",
                    application.getCandidate().getFullName() + " moved from " + from.getName() + " to " + to.getName()
                            + " (" + job.getTitle() + ")",
                    "/app/candidates/" + application.getCandidate().getId(), "APPLICATION", id, null);
        }
        audit(actor, "STAGE_CHANGED", id,
                application.getCandidate().getFullName() + " moved from " + from.getName() + " to " + to.getName()
                        + " (" + job.getTitle() + ")");
        return mapper.application(application, true);
    }

    @Override
    @Transactional
    public ApplicationResponse toggleHold(UserPrincipal actor, Long id, HoldRequest request) {
        Application application = applicationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Application not found"));
        String code = application.getStage().getCode();
        if (request.onHold() && (StageCode.HIRED.name().equals(code) || StageCode.REJECTED.name().equals(code))) {
            throw new ConflictException("Hired or rejected applications cannot be placed on hold");
        }
        application.setOnHold(request.onHold());
        if (request.onHold()) {
            application.setHoldReason(request.reason() == null || request.reason().isBlank()
                    ? null : request.reason().trim());
            application.setOnHoldAt(clock.instant());
        } else {
            application.setHoldReason(null);
            application.setOnHoldAt(null);
        }
        audit(actor, request.onHold() ? "APPLICATION_HOLD" : "APPLICATION_RESUMED", id,
                (request.onHold() ? "Placed on hold: " : "Resumed from hold: ")
                        + application.getCandidate().getFullName() + " (" + application.getJob().getTitle() + ")");
        return mapper.application(application, true);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StageHistoryResponse> history(Long id) {
        if (!applicationRepository.existsById(id)) {
            throw new NotFoundException("Application not found");
        }
        return historyRepository.findByApplicationIdOrderByEnteredAtAscIdAsc(id).stream().map(mapper::history).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PipelineResponse pipeline(Long jobId, Long recruiterId, Boolean onHold) {
        Specification<Application> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (jobId != null) {
                ps.add(cb.equal(root.get("job").get("id"), jobId));
            }
            if (recruiterId != null) {
                ps.add(cb.equal(root.get("job").get("recruiter").get("id"), recruiterId));
            }
            if (onHold != null) {
                ps.add(cb.equal(root.get("onHold"), onHold));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        List<Application> applications = applicationRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "stageEnteredAt"));
        Map<Integer, List<PipelineCard>> byStage = new HashMap<>();
        for (Application a : applications) {
            byStage.computeIfAbsent(a.getStage().getId(), k -> new ArrayList<>()).add(mapper.pipelineCard(a));
        }
        List<PipelineColumn> columns = new ArrayList<>();
        for (RecruitmentStage s : stageRepository.findAllByOrderByDisplayOrderAscIdAsc()) {
            List<PipelineCard> cards = byStage.getOrDefault(s.getId(), List.of());
            if (s.isActive() || !cards.isEmpty()) {
                StageResponse sr = mapper.stage(s);
                columns.add(new PipelineColumn(sr, cards.size(), cards));
            }
        }
        return new PipelineResponse(columns);
    }

    private void audit(UserPrincipal actor, String action, Long entityId, String summary) {
        if (auditLogService != null) {
            auditLogService.record(actor, action, "APPLICATION", entityId, summary);
        }
    }

    private RecruitmentStage stage(String code) {
        return stageRepository.findByCode(code)
                .orElseThrow(() -> new IllegalStateException("Stage " + code + " is missing from the database"));
    }

    private StageCode parseStage(String raw) {
        try {
            return StageCode.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Unknown stage '" + raw + "'");
        }
    }
}
