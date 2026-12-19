package com.hireflow.service.impl;

import com.hireflow.domain.*;
import com.hireflow.dto.ApplicationDtos.ApplicationHistoryBundle;
import com.hireflow.dto.ApplicationDtos.ApplicationResponse;
import com.hireflow.dto.ApplicationDtos.StageHistoryResponse;
import com.hireflow.dto.CandidateDtos.*;
import com.hireflow.dto.CommonDtos.PageResponse;
import com.hireflow.exception.BadRequestException;
import com.hireflow.exception.ConflictException;
import com.hireflow.exception.ForbiddenException;
import com.hireflow.exception.NotFoundException;
import com.hireflow.mapper.DtoMapper;
import com.hireflow.repository.*;
import com.hireflow.security.UserPrincipal;
import com.hireflow.service.ApplicationService;
import com.hireflow.service.AuditLogService;
import com.hireflow.service.CandidateService;
import com.hireflow.util.SpecUtil;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CandidateServiceImpl implements CandidateService {

    private final CandidateRepository candidateRepository;
    private final ApplicationRepository applicationRepository;
    private final JobRepository jobRepository;
    private final ResumeRepository resumeRepository;
    private final NoteRepository noteRepository;
    private final InterviewRepository interviewRepository;
    private final StageHistoryRepository stageHistoryRepository;
    private final UserRepository userRepository;
    private final ApplicationService applicationService;
    private final DtoMapper mapper;
    private final Clock clock;
    private final AuditLogService auditLogService;

    @Autowired
    public CandidateServiceImpl(CandidateRepository candidateRepository, ApplicationRepository applicationRepository,
                                JobRepository jobRepository, ResumeRepository resumeRepository,
                                NoteRepository noteRepository, InterviewRepository interviewRepository,
                                StageHistoryRepository stageHistoryRepository, UserRepository userRepository,
                                ApplicationService applicationService, DtoMapper mapper, Clock clock,
                                AuditLogService auditLogService) {
        this.candidateRepository = candidateRepository;
        this.applicationRepository = applicationRepository;
        this.jobRepository = jobRepository;
        this.resumeRepository = resumeRepository;
        this.noteRepository = noteRepository;
        this.interviewRepository = interviewRepository;
        this.stageHistoryRepository = stageHistoryRepository;
        this.userRepository = userRepository;
        this.applicationService = applicationService;
        this.mapper = mapper;
        this.clock = clock;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CandidateResponse> list(String q, String stage, Long jobId, String location, String skill,
                                                Pageable pageable) {
        Specification<Candidate> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (SpecUtil.hasText(q)) {
                String like = SpecUtil.contains(q);
                ps.add(cb.or(
                        cb.like(cb.lower(root.get("fullName")), like, SpecUtil.ESCAPE),
                        cb.like(cb.lower(root.get("email")), like, SpecUtil.ESCAPE),
                        cb.like(cb.lower(root.get("skillsRaw")), like, SpecUtil.ESCAPE)));
            }
            if (SpecUtil.hasText(location)) {
                ps.add(cb.like(cb.lower(root.get("location")), SpecUtil.contains(location), SpecUtil.ESCAPE));
            }
            if (SpecUtil.hasText(skill)) {
                ps.add(cb.like(cb.lower(root.get("skillsRaw")), SpecUtil.contains("\"" + skill.trim() + "\""),
                        SpecUtil.ESCAPE));
            }
            if (SpecUtil.hasText(stage) || jobId != null) {
                Subquery<Long> sq = query.subquery(Long.class);
                Root<Application> a = sq.from(Application.class);
                List<Predicate> sp = new ArrayList<>();
                sp.add(cb.equal(a.get("candidate"), root));
                if (SpecUtil.hasText(stage)) {
                    sp.add(cb.equal(a.get("stage").get("code"), stage.trim().toUpperCase()));
                }
                if (jobId != null) {
                    sp.add(cb.equal(a.get("job").get("id"), jobId));
                }
                sq.select(a.get("id")).where(sp.toArray(new Predicate[0]));
                ps.add(cb.exists(sq));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        Page<Candidate> page = candidateRepository.findAll(spec, pageable);
        List<Long> ids = page.getContent().stream().map(Candidate::getId).toList();
        Map<Long, List<Application>> apps = ids.isEmpty() ? Map.of()
                : applicationRepository.findByCandidateIdInOrderByAppliedAtDesc(ids).stream()
                .collect(Collectors.groupingBy(a -> a.getCandidate().getId()));
        Set<Long> withResume = ids.isEmpty() ? Set.of() : new HashSet<>(resumeRepository.findCandidateIdsWithResume(ids));
        return PageResponse.of(page.map(c -> toResponse(c, apps.getOrDefault(c.getId(), List.of()),
                withResume.contains(c.getId()), false)));
    }

    @Override
    @Transactional(readOnly = true)
    public CandidateDetailResponse get(UserPrincipal actor, Long id) {
        Candidate candidate = find(id);
        return detail(candidate, actor);
    }

    @Override
    @Transactional
    public CandidateDetailResponse create(UserPrincipal actor, CandidateRequest request) {
        String email = request.email().trim().toLowerCase();
        if (candidateRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("A candidate with this email already exists");
        }
        Job job = null;
        if (request.jobId() != null) {
            job = jobRepository.findById(request.jobId()).orElseThrow(() -> new BadRequestException("Job not found"));
            if (job.getStatus() != JobStatus.PUBLISHED) {
                throw new ConflictException("Applications can only be created for published jobs");
            }
        }
        Candidate candidate = new Candidate();
        apply(candidate, request, email);
        candidate.setCreatedBy(userRepository.getReferenceById(actor.getId()));
        candidate = candidateRepository.save(candidate);
        if (job != null) {
            applicationService.apply(candidate, job, actor);
        }
        audit(actor, "CANDIDATE_CREATED", candidate.getId(), "Created candidate " + candidate.getFullName());
        return detail(candidate, actor);
    }

    @Override
    @Transactional
    public CandidateDetailResponse update(UserPrincipal actor, Long id, CandidateRequest request) {
        Candidate candidate = find(id);
        String email = request.email().trim().toLowerCase();
        if (candidateRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ConflictException("Another candidate already uses this email");
        }
        apply(candidate, request, email);
        audit(actor, "CANDIDATE_UPDATED", candidate.getId(), "Updated candidate " + candidate.getFullName());
        return detail(candidate, actor);
    }

    @Override
    @Transactional(readOnly = true)
    public List<NoteResponse> listNotes(Long candidateId) {
        find(candidateId);
        return noteRepository.findByCandidateIdOrderByCreatedAtDescIdDesc(candidateId).stream().map(mapper::note).toList();
    }

    @Override
    @Transactional
    public NoteResponse addNote(UserPrincipal actor, Long candidateId, NoteRequest request) {
        Candidate candidate = find(candidateId);
        CandidateNote note = new CandidateNote();
        note.setCandidate(candidate);
        if (request.applicationId() != null) {
            Application application = applicationRepository.findById(request.applicationId())
                    .orElseThrow(() -> new BadRequestException("Application not found"));
            if (!application.getCandidate().getId().equals(candidateId)) {
                throw new BadRequestException("The application does not belong to this candidate");
            }
            note.setApplication(application);
        }
        note.setAuthor(userRepository.getReferenceById(actor.getId()));
        note.setContent(request.content().trim());
        note.setCreatedAt(clock.instant());
        note = noteRepository.save(note);
        audit(actor, "CANDIDATE_NOTE_ADDED", candidateId, "Added note on candidate " + candidate.getFullName());
        return mapper.note(note);
    }

    @Override
    @Transactional
    public void deleteNote(UserPrincipal actor, Long noteId) {
        CandidateNote note = noteRepository.findById(noteId).orElseThrow(() -> new NotFoundException("Note not found"));
        if (!actor.isAdmin() && !note.getAuthor().getId().equals(actor.getId())) {
            throw new ForbiddenException("Only the author or an administrator can delete this note");
        }
        Long candidateId = note.getCandidate().getId();
        noteRepository.delete(note);
        audit(actor, "CANDIDATE_NOTE_DELETED", candidateId, "Deleted note #" + noteId);
    }

    // ------------------------------------------------------------------ helpers

    private Candidate find(Long id) {
        return candidateRepository.findById(id).orElseThrow(() -> new NotFoundException("Candidate not found"));
    }

    private void apply(Candidate c, CandidateRequest r, String email) {
        c.setFullName(r.fullName().trim());
        c.setEmail(email);
        c.setPhone(blankToNull(r.phone()));
        c.setLocation(blankToNull(r.location()));
        c.setSkills(Skills.normalise(r.skills()));
        c.setExperienceYears(r.experienceYears() == null ? BigDecimal.ZERO : r.experienceYears());
        c.setEducation(blankToNull(r.education()));
        c.setLinkedinUrl(blankToNull(r.linkedinUrl()));
        c.setPortfolioUrl(blankToNull(r.portfolioUrl()));
        c.setHeadline(blankToNull(r.headline()));
        c.setCurrentDesignation(blankToNull(r.currentDesignation()));
        c.setPreviousCompany(blankToNull(r.previousCompany()));
        c.setGithubUrl(blankToNull(r.githubUrl()));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private CandidateDetailResponse detail(Candidate c, UserPrincipal actor) {
        boolean restricted = actor.isInterviewer();
        List<Application> applications = applicationRepository.findByCandidateIdOrderByAppliedAtDesc(c.getId());
        if (restricted) {
            List<Long> assigned = interviewRepository.findApplicationIdsForInterviewer(c.getId(), actor.getId());
            if (assigned.isEmpty()) {
                throw new ForbiddenException("You are not assigned to an interview for this candidate");
            }
            applications = applications.stream().filter(a -> assigned.contains(a.getId())).toList();
        }
        List<Resume> resumes = resumeRepository.findByCandidateIdOrderByIdDesc(c.getId());
        CandidateResponse base = toResponse(c, applications, !resumes.isEmpty(), restricted);
        List<ApplicationResponse> appDtos = applications.stream().map(a -> mapper.application(a, !restricted)).toList();
        List<ResumeResponse> resumeDtos = new ArrayList<>();
        for (int i = 0; i < resumes.size(); i++) {
            resumeDtos.add(mapper.resume(resumes.get(i), i == 0));
        }
        List<ApplicationHistoryBundle> histories = new ArrayList<>();
        for (Application app : applications) {
            List<StageHistoryResponse> entries = stageHistoryRepository
                    .findByApplicationIdOrderByEnteredAtAscIdAsc(app.getId()).stream()
                    .map(mapper::history).toList();
            histories.add(new ApplicationHistoryBundle(app.getId(), app.getJob().getTitle(), entries));
        }
        return new CandidateDetailResponse(base.id(), base.fullName(), base.email(), base.phone(), base.location(),
                base.skills(), base.experienceYears(), base.education(), base.linkedinUrl(), base.portfolioUrl(),
                base.headline(), base.currentDesignation(), base.previousCompany(), base.githubUrl(),
                c.getWorkExperience(), c.getProjects(), c.getCertifications(),
                base.createdAt(), base.updatedAt(), base.applicationCount(), base.hasResume(),
                base.currentApplication(), appDtos, resumeDtos, histories);
    }

    private CandidateResponse toResponse(Candidate c, List<Application> applications, boolean hasResume,
                                         boolean restricted) {
        ApplicationSummary current = applications.isEmpty() ? null : mapper.applicationSummary(applications.get(0));
        return new CandidateResponse(c.getId(), c.getFullName(), restricted ? null : c.getEmail(),
                restricted ? null : c.getPhone(), c.getLocation(), c.getSkills(), c.getExperienceYears(),
                c.getEducation(), c.getLinkedinUrl(), c.getPortfolioUrl(), c.getHeadline(),
                c.getCurrentDesignation(), c.getPreviousCompany(), c.getGithubUrl(),
                c.getCreatedAt(), c.getUpdatedAt(), applications.size(), hasResume, current);
    }

    private void audit(UserPrincipal actor, String action, Long entityId, String summary) {
        if (auditLogService != null) {
            auditLogService.record(actor, action, "CANDIDATE", entityId, summary);
        }
    }
}
