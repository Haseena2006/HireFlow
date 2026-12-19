package com.hireflow.web;

import com.hireflow.domain.InterviewRound;
import com.hireflow.domain.InterviewStatus;
import com.hireflow.dto.CommonDtos.PageResponse;
import com.hireflow.dto.InterviewDtos.*;
import com.hireflow.security.UserPrincipal;
import com.hireflow.service.InterviewService;
import com.hireflow.util.PageUtil;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/interviews")
@RequiredArgsConstructor
public class InterviewController {

    private static final Set<String> SORT_FIELDS = Set.of("interviewDate", "createdAt");

    private final InterviewService interviewService;

    @GetMapping
    public PageResponse<InterviewResponse> list(
            @AuthenticationPrincipal UserPrincipal actor,
            @RequestParam(required = false) InterviewStatus status,
            @RequestParam(required = false) String bucket,
            @RequestParam(required = false) Long interviewerId,
            @RequestParam(required = false) Long candidateId,
            @RequestParam(required = false) InterviewRound roundType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sort) {
        return interviewService.list(actor, status, bucket, interviewerId, candidateId, roundType, from, to, q,
                PageUtil.of(page, size, sort, SORT_FIELDS, "interviewDate", Sort.Direction.DESC));
    }

    @GetMapping("/calendar")
    public List<InterviewResponse> calendar(
            @AuthenticationPrincipal UserPrincipal actor,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return interviewService.calendar(actor, from, to);
    }

    @GetMapping("/summary")
    public InterviewSummary summary(@AuthenticationPrincipal UserPrincipal actor) {
        return interviewService.summary(actor);
    }

    @GetMapping("/{id}")
    public InterviewResponse get(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id) {
        return interviewService.get(actor, id);
    }

    @PostMapping
    @PreAuthorize(Roles.STAFF)
    public ResponseEntity<InterviewResponse> schedule(@AuthenticationPrincipal UserPrincipal actor,
                                                      @Valid @RequestBody InterviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(interviewService.schedule(actor, request));
    }

    @PutMapping("/{id}/reschedule")
    @PreAuthorize(Roles.STAFF)
    public InterviewResponse reschedule(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id,
                                        @Valid @RequestBody RescheduleRequest request) {
        return interviewService.reschedule(actor, id, request);
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize(Roles.STAFF)
    public InterviewResponse cancel(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id,
                                    @Valid @RequestBody CancelRequest request) {
        return interviewService.cancel(actor, id, request);
    }

    @PostMapping("/{id}/feedback")
    @PreAuthorize(Roles.INTERVIEWER)
    public ResponseEntity<FeedbackResponse> submitFeedback(@AuthenticationPrincipal UserPrincipal actor,
                                                           @PathVariable Long id,
                                                           @Valid @RequestBody FeedbackRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(interviewService.submitFeedback(actor, id, request));
    }

    @GetMapping("/{id}/feedback")
    public FeedbackResponse feedback(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id) {
        return interviewService.getFeedback(actor, id);
    }
}
