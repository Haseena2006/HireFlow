package com.hireflow.web;

import com.hireflow.dto.CandidateDtos.*;
import com.hireflow.dto.CommonDtos.PageResponse;
import com.hireflow.security.UserPrincipal;
import com.hireflow.service.CandidateService;
import com.hireflow.service.ResumeService;
import com.hireflow.service.ResumeService.ResumeFile;
import com.hireflow.util.PageUtil;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Sort;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** Candidates, their notes and resumes. Interviewers may only read candidates they are assigned to. */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CandidateController {

    private static final Set<String> SORT_FIELDS = Set.of("createdAt", "fullName", "experienceYears", "location");

    private final CandidateService candidateService;
    private final ResumeService resumeService;

    @GetMapping("/candidates")
    @PreAuthorize(Roles.STAFF)
    public PageResponse<CandidateResponse> list(@RequestParam(required = false) String q,
                                                @RequestParam(required = false) String stage,
                                                @RequestParam(required = false) Long jobId,
                                                @RequestParam(required = false) String location,
                                                @RequestParam(required = false) String skill,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "10") int size,
                                                @RequestParam(required = false) String sort) {
        return candidateService.list(q, stage, jobId, location, skill,
                PageUtil.of(page, size, sort, SORT_FIELDS, "createdAt", Sort.Direction.DESC));
    }

    /** Authorisation for interviewers (assignment check) is enforced inside the service. */
    @GetMapping("/candidates/{id}")
    public CandidateDetailResponse get(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id) {
        return candidateService.get(actor, id);
    }

    @PostMapping("/candidates")
    @PreAuthorize(Roles.STAFF)
    public ResponseEntity<CandidateDetailResponse> create(@AuthenticationPrincipal UserPrincipal actor,
                                                          @Valid @RequestBody CandidateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(candidateService.create(actor, request));
    }

    @PutMapping("/candidates/{id}")
    @PreAuthorize(Roles.STAFF)
    public CandidateDetailResponse update(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id,
                                          @Valid @RequestBody CandidateRequest request) {
        return candidateService.update(actor, id, request);
    }

    // ---------------------------------------------------------------- notes

    @GetMapping("/candidates/{id}/notes")
    @PreAuthorize(Roles.STAFF)
    public List<NoteResponse> notes(@PathVariable Long id) {
        return candidateService.listNotes(id);
    }

    @PostMapping("/candidates/{id}/notes")
    @PreAuthorize(Roles.STAFF)
    public ResponseEntity<NoteResponse> addNote(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id,
                                                @Valid @RequestBody NoteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(candidateService.addNote(actor, id, request));
    }

    @DeleteMapping("/notes/{id}")
    @PreAuthorize(Roles.STAFF)
    public ResponseEntity<Void> deleteNote(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id) {
        candidateService.deleteNote(actor, id);
        return ResponseEntity.noContent().build();
    }

    // ---------------------------------------------------------------- resumes

    @PostMapping(value = "/candidates/{id}/resumes", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(Roles.STAFF)
    public ResponseEntity<ResumeResponse> upload(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id,
                                                 @RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED).body(resumeService.upload(actor, id, file));
    }

    @GetMapping("/candidates/{id}/resumes")
    public List<ResumeResponse> resumes(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id) {
        return resumeService.list(actor, id);
    }

    @GetMapping("/resumes/{id}/download")
    public ResponseEntity<Resource> download(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id,
                                             @RequestParam(defaultValue = "false") boolean inline) {
        ResumeFile file = resumeService.download(actor, id);
        ContentDisposition disposition = (inline ? ContentDisposition.inline() : ContentDisposition.attachment())
                .filename(file.filename(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .body(file.resource());
    }

    @DeleteMapping("/resumes/{id}")
    @PreAuthorize(Roles.STAFF)
    public ResponseEntity<Void> deleteResume(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id) {
        resumeService.delete(actor, id);
        return ResponseEntity.noContent().build();
    }
}
