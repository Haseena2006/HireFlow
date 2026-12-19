package com.hireflow.service.impl;

import com.hireflow.domain.Candidate;
import com.hireflow.domain.Resume;
import com.hireflow.dto.CandidateDtos.ResumeResponse;
import com.hireflow.exception.ForbiddenException;
import com.hireflow.exception.NotFoundException;
import com.hireflow.mapper.DtoMapper;
import com.hireflow.repository.CandidateRepository;
import com.hireflow.repository.InterviewRepository;
import com.hireflow.repository.ResumeRepository;
import com.hireflow.repository.UserRepository;
import com.hireflow.security.UserPrincipal;
import com.hireflow.service.AuditLogService;
import com.hireflow.service.FileStorageService;
import com.hireflow.service.FileStorageService.StoredFile;
import com.hireflow.service.ResumeService;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ResumeServiceImpl implements ResumeService {

    private final ResumeRepository resumeRepository;
    private final CandidateRepository candidateRepository;
    private final InterviewRepository interviewRepository;
    private final UserRepository userRepository;
    private final FileStorageService storage;
    private final DtoMapper mapper;
    private final Clock clock;
    private final AuditLogService auditLogService;

    @Autowired
    public ResumeServiceImpl(ResumeRepository resumeRepository, CandidateRepository candidateRepository,
                             InterviewRepository interviewRepository, UserRepository userRepository,
                             FileStorageService storage, DtoMapper mapper, Clock clock,
                             AuditLogService auditLogService) {
        this.resumeRepository = resumeRepository;
        this.candidateRepository = candidateRepository;
        this.interviewRepository = interviewRepository;
        this.userRepository = userRepository;
        this.storage = storage;
        this.mapper = mapper;
        this.clock = clock;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional
    public ResumeResponse upload(UserPrincipal actor, Long candidateId, MultipartFile file) {
        Candidate candidate = candidateRepository.findById(candidateId)
                .orElseThrow(() -> new NotFoundException("Candidate not found"));
        StoredFile stored = storage.store(file);
        try {
            Resume resume = new Resume();
            resume.setCandidate(candidate);
            resume.setOriginalFilename(stored.originalFilename());
            resume.setStoredFilename(stored.storedFilename());
            resume.setContentType(stored.contentType());
            resume.setSizeBytes(stored.sizeBytes());
            resume.setSha256(stored.sha256());
            resume.setUploadedBy(userRepository.getReferenceById(actor.getId()));
            resume.setUploadedAt(clock.instant());
            resume = resumeRepository.saveAndFlush(resume);
            if (auditLogService != null) {
                auditLogService.record(actor, "RESUME_UPLOADED", "RESUME", resume.getId(),
                        "Uploaded resume '" + stored.originalFilename() + "' for " + candidate.getFullName());
            }
            return mapper.resume(resume, true);
        } catch (RuntimeException e) {
            storage.delete(stored.storedFilename()); // do not leave orphaned files behind
            throw e;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResumeResponse> list(UserPrincipal actor, Long candidateId) {
        assertAccess(actor, candidateId);
        List<Resume> resumes = resumeRepository.findByCandidateIdOrderByIdDesc(candidateId);
        List<ResumeResponse> result = new ArrayList<>();
        for (int i = 0; i < resumes.size(); i++) {
            result.add(mapper.resume(resumes.get(i), i == 0));
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public ResumeFile download(UserPrincipal actor, Long resumeId) {
        Resume resume = resumeRepository.findById(resumeId).orElseThrow(() -> new NotFoundException("Resume not found"));
        assertAccess(actor, resume.getCandidate().getId());
        return new ResumeFile(storage.load(resume.getStoredFilename()), resume.getOriginalFilename(), resume.getSizeBytes());
    }

    @Override
    @Transactional
    public void delete(UserPrincipal actor, Long resumeId) {
        Resume resume = resumeRepository.findById(resumeId).orElseThrow(() -> new NotFoundException("Resume not found"));
        String stored = resume.getStoredFilename();
        String orig = resume.getOriginalFilename();
        resumeRepository.delete(resume);
        resumeRepository.flush();
        storage.delete(stored);
        if (auditLogService != null) {
            auditLogService.record(actor, "RESUME_DELETED", "RESUME", resumeId,
                    "Deleted resume '" + orig + "'");
        }
    }

    /** Staff may access any resume; interviewers only for candidates they are assigned to interview. */
    private void assertAccess(UserPrincipal actor, Long candidateId) {
        if (actor.isInterviewer()
                && !interviewRepository.existsByApplicationCandidateIdAndInterviewerId(candidateId, actor.getId())) {
            throw new ForbiddenException("You are not assigned to an interview for this candidate");
        }
        if (!candidateRepository.existsById(candidateId)) {
            throw new NotFoundException("Candidate not found");
        }
    }
}
