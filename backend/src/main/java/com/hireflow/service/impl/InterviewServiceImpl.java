package com.hireflow.service.impl;

import com.hireflow.domain.*;
import com.hireflow.dto.CommonDtos.PageResponse;
import com.hireflow.dto.InterviewDtos.*;
import com.hireflow.exception.BadRequestException;
import com.hireflow.exception.ConflictException;
import com.hireflow.exception.ForbiddenException;
import com.hireflow.exception.NotFoundException;
import com.hireflow.mapper.DtoMapper;
import com.hireflow.repository.*;
import com.hireflow.security.UserPrincipal;
import com.hireflow.service.InterviewService;
import com.hireflow.service.NotificationService;
import jakarta.persistence.criteria.Predicate;
import java.net.URI;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class InterviewServiceImpl implements InterviewService {

    private static final long MAX_CALENDAR_DAYS = 62;

    private final InterviewRepository interviewRepository;
    private final ApplicationRepository applicationRepository;
    private final UserRepository userRepository;
    private final FeedbackRepository feedbackRepository;
    private final NotificationService notifications;
    private final DtoMapper mapper;
    private final Clock clock;

    // ------------------------------------------------------------------ queries

    @Override
    @Transactional(readOnly = true)
    public PageResponse<InterviewResponse> list(UserPrincipal actor, InterviewStatus status, Long interviewerId,
                                                Long candidateId, LocalDate from, LocalDate to, Pageable pageable) {
        Long effectiveInterviewer = actor.isInterviewer() ? actor.getId() : interviewerId;
        Page<Interview> page = interviewRepository.findAll(
                filter(effectiveInterviewer, status, candidateId, from, to), pageable);
        return PageResponse.of(toResponses(page, actor));
    }

    @Override
    @Transactional(readOnly = true)
    public List<InterviewResponse> calendar(UserPrincipal actor, LocalDate from, LocalDate to) {
        if (to.isBefore(from)) {
            throw new BadRequestException("'to' must not be before 'from'");
        }
        if (ChronoUnit.DAYS.between(from, to) > MAX_CALENDAR_DAYS) {
            throw new BadRequestException("The calendar range cannot exceed " + MAX_CALENDAR_DAYS + " days");
        }
        Long interviewer = actor.isInterviewer() ? actor.getId() : null;
        List<Interview> interviews = interviewRepository.findAll(filter(interviewer, null, null, from, to),
                Sort.by("interviewDate", "startTime", "id"));
        return toResponses(interviews, actor);
    }

    @Override
    @Transactional(readOnly = true)
    public InterviewSummary summary(UserPrincipal actor) {
        Long interviewer = actor.isInterviewer() ? actor.getId() : null;
        LocalDate today = LocalDate.now(clock);
        long upcoming = interviewRepository.count(scoped(interviewer).and(status(InterviewStatus.SCHEDULED))
                .and(dateAtLeast(today)));
        long todayCount = interviewRepository.count(scoped(interviewer).and(status(InterviewStatus.SCHEDULED))
                .and(dateEquals(today)));
        long pending = interviewRepository.count(scoped(interviewer).and(status(InterviewStatus.SCHEDULED))
                .and(dateAtMost(today)));
        long completed = interviewRepository.count(scoped(interviewer).and(status(InterviewStatus.COMPLETED)));
        return new InterviewSummary(upcoming, todayCount, pending, completed);
    }

    @Override
    @Transactional(readOnly = true)
    public InterviewResponse get(UserPrincipal actor, Long id) {
        Interview interview = find(id);
        assertVisible(actor, interview);
        return toResponse(interview, actor);
    }

    // ------------------------------------------------------------------ commands

    @Override
    @Transactional
    public InterviewResponse schedule(UserPrincipal actor, InterviewRequest r) {
        Application application = applicationRepository.findById(r.applicationId())
                .orElseThrow(() -> new NotFoundException("Application not found"));
        String stage = application.getStage().getCode();
        if (stage.equals(StageCode.REJECTED.name()) || stage.equals(StageCode.HIRED.name())) {
            throw new ConflictException("Interviews cannot be scheduled for rejected or hired candidates");
        }
        User interviewer = resolveInterviewer(r.interviewerId());
        validateSlot(r.interviewDate(), r.startTime(), r.endTime());
        assertNoConflict(interviewer.getId(), r.interviewDate(), r.startTime(), r.endTime(), 0L);

        Interview interview = new Interview();
        interview.setApplication(application);
        interview.setInterviewer(interviewer);
        interview.setScheduledBy(userRepository.getReferenceById(actor.getId()));
        interview.setInterviewDate(r.interviewDate());
        interview.setStartTime(r.startTime());
        interview.setEndTime(r.endTime());
        interview.setType(r.type());
        interview.setRoundType(r.roundType());
        applyContact(interview, r.type(), r.meetingLink(), r.location());
        interview.setNotes(blankToNull(r.notes()));
        interview = interviewRepository.save(interview);
        interviewRepository.flush(); // surface the DB overlap guard immediately

        notifications.notifyUser(interviewer.getId(), NotificationType.INTERVIEW_ASSIGNED, "Interview assigned",
                "You are interviewing " + application.getCandidate().getFullName() + " for "
                        + application.getJob().getTitle() + " on " + describe(interview),
                "/app/interviews/" + interview.getId(), "INTERVIEW", interview.getId(), null);
        return toResponse(interview, actor);
    }

    @Override
    @Transactional
    public InterviewResponse reschedule(UserPrincipal actor, Long id, RescheduleRequest r) {
        Interview interview = find(id);
        requireScheduled(interview);
        User previous = interview.getInterviewer();
        User interviewer = r.interviewerId() == null || r.interviewerId().equals(previous.getId())
                ? previous : resolveInterviewer(r.interviewerId());
        validateSlot(r.interviewDate(), r.startTime(), r.endTime());
        assertNoConflict(interviewer.getId(), r.interviewDate(), r.startTime(), r.endTime(), id);

        interview.setInterviewer(interviewer);
        interview.setInterviewDate(r.interviewDate());
        interview.setStartTime(r.startTime());
        interview.setEndTime(r.endTime());
        applyContact(interview, interview.getType(),
                r.meetingLink() != null ? r.meetingLink() : interview.getMeetingLink(),
                r.location() != null ? r.location() : interview.getLocation());
        interview.setRescheduleCount(interview.getRescheduleCount() + 1);
        interviewRepository.flush(); // surface the DB overlap guard immediately

        Application application = interview.getApplication();
        String reason = r.reason() == null || r.reason().isBlank() ? "" : " Reason: " + r.reason().trim();
        String link = "/app/interviews/" + interview.getId();
        if (!interviewer.getId().equals(previous.getId())) {
            notifications.notifyUser(previous.getId(), NotificationType.INTERVIEW_CANCELLED, "Interview reassigned",
                    "Your interview with " + application.getCandidate().getFullName()
                            + " was reassigned to another interviewer." + reason,
                    null, "INTERVIEW", interview.getId(), null);
            notifications.notifyUser(interviewer.getId(), NotificationType.INTERVIEW_ASSIGNED, "Interview assigned",
                    "You are interviewing " + application.getCandidate().getFullName() + " for "
                            + application.getJob().getTitle() + " on " + describe(interview),
                    link, "INTERVIEW", interview.getId(), null);
        } else {
            notifications.notifyUser(interviewer.getId(), NotificationType.INTERVIEW_RESCHEDULED,
                    "Interview rescheduled",
                    "Interview with " + application.getCandidate().getFullName() + " moved to "
                            + describe(interview) + "." + reason,
                    link, "INTERVIEW", interview.getId(), null);
        }
        return toResponse(interview, actor);
    }

    @Override
    @Transactional
    public InterviewResponse cancel(UserPrincipal actor, Long id, CancelRequest r) {
        Interview interview = find(id);
        requireScheduled(interview);
        interview.setStatus(InterviewStatus.CANCELLED);
        interview.setCancelReason(r.reason().trim());
        notifications.notifyUser(interview.getInterviewer().getId(), NotificationType.INTERVIEW_CANCELLED,
                "Interview cancelled",
                "Interview with " + interview.getApplication().getCandidate().getFullName() + " on "
                        + describe(interview) + " was cancelled. Reason: " + r.reason().trim(),
                "/app/interviews/" + interview.getId(), "INTERVIEW", interview.getId(), null);
        return toResponse(interview, actor);
    }

    @Override
    @Transactional
    public FeedbackResponse submitFeedback(UserPrincipal actor, Long id, FeedbackRequest r) {
        Interview interview = find(id);
        if (!interview.getInterviewer().getId().equals(actor.getId())) {
            throw new ForbiddenException("Only the assigned interviewer can submit feedback for this interview");
        }
        if (interview.getStatus() != InterviewStatus.SCHEDULED) {
            throw new ConflictException("Feedback can only be submitted for scheduled interviews");
        }
        if (interview.getInterviewDate().isAfter(LocalDate.now(clock))) {
            throw new ConflictException("Feedback can only be submitted on or after the interview date");
        }
        if (feedbackRepository.existsByInterviewId(id)) {
            throw new ConflictException("Feedback has already been submitted for this interview");
        }
        InterviewFeedback fb = new InterviewFeedback();
        fb.setInterview(interview);
        fb.setInterviewer(interview.getInterviewer());
        fb.setTechnicalRating(r.technicalRating());
        fb.setCommunicationRating(r.communicationRating());
        fb.setProblemSolvingRating(r.problemSolvingRating());
        fb.setOverallRating(r.overallRating());
        fb.setStrengths(blankToNull(r.strengths()));
        fb.setImprovements(blankToNull(r.improvements()));
        fb.setRecommendation(r.recommendation());
        fb.setSubmittedAt(clock.instant());
        fb = feedbackRepository.save(fb);
        interview.setStatus(InterviewStatus.COMPLETED);

        Application application = interview.getApplication();
        Set<Long> recipients = new LinkedHashSet<>();
        if (interview.getScheduledBy() != null) {
            recipients.add(interview.getScheduledBy().getId());
        }
        recipients.add(application.getJob().getRecruiter().getId());
        recipients.remove(actor.getId());
        for (Long recipient : recipients) {
            notifications.notifyUser(recipient, NotificationType.FEEDBACK_SUBMITTED, "Interview feedback submitted",
                    actor.getFullName() + " recommended '" + r.recommendation() + "' for "
                            + application.getCandidate().getFullName() + " (" + application.getJob().getTitle() + ")",
                    "/app/interviews/" + interview.getId(), "INTERVIEW", interview.getId(), null);
        }
        return mapper.feedback(fb);
    }

    @Override
    @Transactional(readOnly = true)
    public FeedbackResponse getFeedback(UserPrincipal actor, Long id) {
        Interview interview = find(id);
        assertVisible(actor, interview);
        return feedbackRepository.findByInterviewId(id).map(mapper::feedback)
                .orElseThrow(() -> new NotFoundException("No feedback has been submitted for this interview"));
    }

    // ------------------------------------------------------------------ helpers

    private Interview find(Long id) {
        return interviewRepository.findById(id).orElseThrow(() -> new NotFoundException("Interview not found"));
    }

    private void assertVisible(UserPrincipal actor, Interview interview) {
        if (actor.isInterviewer() && !interview.getInterviewer().getId().equals(actor.getId())) {
            throw new ForbiddenException("This interview is not assigned to you");
        }
    }

    private void requireScheduled(Interview interview) {
        if (interview.getStatus() != InterviewStatus.SCHEDULED) {
            throw new ConflictException("Only scheduled interviews can be changed");
        }
    }

    private User resolveInterviewer(Long id) {
        User user = userRepository.findById(id).orElseThrow(() -> new BadRequestException("Interviewer not found"));
        if (user.getRoleName() != RoleName.INTERVIEWER || !user.isEnabled()) {
            throw new BadRequestException("The selected user is not an active interviewer");
        }
        return user;
    }

    private void validateSlot(LocalDate date, LocalTime start, LocalTime end) {
        if (!end.isAfter(start)) {
            throw new BadRequestException("End time must be after start time");
        }
        if (LocalDateTime.of(date, start).isBefore(LocalDateTime.now(clock))) {
            throw new BadRequestException("The interview cannot start in the past");
        }
    }

    private void assertNoConflict(Long interviewerId, LocalDate date, LocalTime start, LocalTime end, Long excludeId) {
        if (interviewRepository.existsConflict(interviewerId, date, start, end, InterviewStatus.SCHEDULED, excludeId)) {
            throw new ConflictException("The interviewer already has an interview that overlaps " + start + "-"
                    + end + " on " + date);
        }
    }

    private void applyContact(Interview interview, InterviewType type, String link, String location) {
        interview.setMeetingLink(type == InterviewType.ONLINE ? validLink(link) : null);
        interview.setLocation(type == InterviewType.OFFLINE ? blankToNull(location) : null);
    }

    /** Meeting links are supplied by users; they are validated, never generated. */
    private String validLink(String raw) {
        String link = blankToNull(raw);
        if (link == null) {
            return null;
        }
        try {
            URI uri = URI.create(link);
            String scheme = uri.getScheme();
            if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))
                    || uri.getHost() == null) {
                throw new IllegalArgumentException();
            }
            return link;
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("The meeting link must be a valid http(s) URL");
        }
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static String describe(Interview i) {
        return i.getInterviewDate() + " " + i.getStartTime() + "-" + i.getEndTime();
    }

    private InterviewResponse toResponse(Interview interview, UserPrincipal actor) {
        return toResponses(List.of(interview), actor).get(0);
    }

    private Page<InterviewResponse> toResponses(Page<Interview> page, UserPrincipal actor) {
        List<InterviewResponse> mapped = toResponses(page.getContent(), actor);
        return new org.springframework.data.domain.PageImpl<>(mapped, page.getPageable(), page.getTotalElements());
    }

    private List<InterviewResponse> toResponses(List<Interview> interviews, UserPrincipal actor) {
        if (interviews.isEmpty()) {
            return List.of();
        }
        List<Long> ids = interviews.stream().map(Interview::getId).toList();
        Map<Long, InterviewFeedback> feedback = feedbackRepository.findByInterviewIdIn(ids).stream()
                .collect(Collectors.toMap(f -> f.getInterview().getId(), Function.identity()));
        boolean includeEmail = !actor.isInterviewer();
        return interviews.stream().map(i -> mapper.interview(i, feedback.get(i.getId()), includeEmail)).toList();
    }

    // ------------------------------------------------------------------ specifications

    private Specification<Interview> filter(Long interviewerId, InterviewStatus status, Long candidateId,
                                            LocalDate from, LocalDate to) {
        return (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (interviewerId != null) {
                ps.add(cb.equal(root.get("interviewer").get("id"), interviewerId));
            }
            if (status != null) {
                ps.add(cb.equal(root.get("status"), status));
            }
            if (candidateId != null) {
                ps.add(cb.equal(root.get("application").get("candidate").get("id"), candidateId));
            }
            if (from != null) {
                ps.add(cb.greaterThanOrEqualTo(root.get("interviewDate"), from));
            }
            if (to != null) {
                ps.add(cb.lessThanOrEqualTo(root.get("interviewDate"), to));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
    }

    private Specification<Interview> scoped(Long interviewerId) {
        return (root, query, cb) -> interviewerId == null
                ? cb.conjunction() : cb.equal(root.get("interviewer").get("id"), interviewerId);
    }

    private Specification<Interview> status(InterviewStatus s) {
        return (root, query, cb) -> cb.equal(root.get("status"), s);
    }

    private Specification<Interview> dateAtLeast(LocalDate d) {
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.<LocalDate>get("interviewDate"), d);
    }

    private Specification<Interview> dateAtMost(LocalDate d) {
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.<LocalDate>get("interviewDate"), d);
    }

    private Specification<Interview> dateEquals(LocalDate d) {
        return (root, query, cb) -> cb.equal(root.get("interviewDate"), d);
    }
}
