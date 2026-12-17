package com.hireflow.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

import com.hireflow.TestData;
import com.hireflow.domain.*;
import com.hireflow.dto.InterviewDtos.*;
import com.hireflow.exception.BadRequestException;
import com.hireflow.exception.ConflictException;
import com.hireflow.exception.ForbiddenException;
import com.hireflow.mapper.DtoMapper;
import com.hireflow.repository.ApplicationRepository;
import com.hireflow.repository.FeedbackRepository;
import com.hireflow.repository.InterviewRepository;
import com.hireflow.repository.UserRepository;
import com.hireflow.security.UserPrincipal;
import com.hireflow.service.impl.InterviewServiceImpl;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InterviewServiceTest {

    @Mock InterviewRepository interviewRepository;
    @Mock ApplicationRepository applicationRepository;
    @Mock UserRepository userRepository;
    @Mock FeedbackRepository feedbackRepository;
    @Mock NotificationService notifications;

    // "now" is 5 Dec 2026, 10:00 UTC
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-05T10:00:00Z"), ZoneOffset.UTC);
    private final UserPrincipal recruiter = TestData.principal(2L, RoleName.RECRUITER);
    private final LocalDate nextWeek = LocalDate.of(2026, 12, 10);
    private InterviewServiceImpl service;
    private User interviewer;

    @BeforeEach
    void setUp() {
        service = new InterviewServiceImpl(interviewRepository, applicationRepository, userRepository, feedbackRepository,
                notifications, new DtoMapper(clock), clock);
        interviewer = TestData.user(7L, "iv@example.com", RoleName.INTERVIEWER);
        when(userRepository.findById(7L)).thenReturn(Optional.of(interviewer));
        when(userRepository.getReferenceById(2L)).thenReturn(TestData.user(2L, "rec@example.com", RoleName.RECRUITER));
        when(applicationRepository.findById(1L)).thenReturn(Optional.of(application(StageCode.INTERVIEW)));
        when(interviewRepository.save(any(Interview.class))).thenAnswer(inv -> {
            Interview i = inv.getArgument(0);
            i.setId(50L);
            return i;
        });
        when(feedbackRepository.save(any(InterviewFeedback.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private Application application(StageCode code) {
        RecruitmentStage stage = new RecruitmentStage();
        stage.setId(1);
        stage.setCode(code.name());
        stage.setName(code.name());
        stage.setColor("#000000");
        Candidate c = new Candidate();
        c.setId(3L);
        c.setFullName("Asha Rao");
        c.setEmail("asha@example.com");
        Job j = new Job();
        j.setId(4L);
        j.setTitle("Java Developer");
        j.setDepartment("Engineering");
        j.setRecruiter(TestData.user(10L, "owner@example.com", RoleName.RECRUITER));
        Application a = new Application();
        a.setId(1L);
        a.setCandidate(c);
        a.setJob(j);
        a.setStage(stage);
        return a;
    }

    private InterviewRequest request(LocalDate date, String start, String end) {
        return new InterviewRequest(1L, 7L, date, LocalTime.parse(start), LocalTime.parse(end), InterviewType.ONLINE,
                InterviewRound.TECHNICAL_ROUND_1, "https://meet.example.com/abc", null, null);
    }

    private Interview scheduled(LocalDate date) {
        Interview i = new Interview();
        i.setId(50L);
        i.setApplication(application(StageCode.INTERVIEW));
        i.setInterviewer(interviewer);
        i.setScheduledBy(TestData.user(2L, "rec@example.com", RoleName.RECRUITER));
        i.setInterviewDate(date);
        i.setStartTime(LocalTime.of(10, 0));
        i.setEndTime(LocalTime.of(11, 0));
        i.setType(InterviewType.ONLINE);
        i.setStatus(InterviewStatus.SCHEDULED);
        return i;
    }

    private FeedbackRequest feedback() {
        return new FeedbackRequest(4, 5, 4, 4, "Clear thinker", "System design depth", Recommendation.YES);
    }

    // ------------------------------------------------------------------ scheduling

    @Test
    void schedulingStoresTheInterviewAndNotifiesTheInterviewer() {
        InterviewResponse response = service.schedule(recruiter, request(nextWeek, "10:00", "11:00"));

        assertEquals(InterviewStatus.SCHEDULED, response.status());
        assertEquals("https://meet.example.com/abc", response.meetingLink()); // user supplied, never generated
        verify(notifications).notifyUser(eq(7L), eq(NotificationType.INTERVIEW_ASSIGNED), anyString(), anyString(),
                anyString(), eq("INTERVIEW"), any(), isNull());
    }

    @Test
    void schedulingWithHRScreeningRoundPersistsRoundType() {
        InterviewRequest hrScreening = new InterviewRequest(1L, 7L, nextWeek, LocalTime.of(10, 0), LocalTime.of(11, 0),
                InterviewType.ONLINE, InterviewRound.HR_SCREENING, "https://meet.example.com/abc", null, null);
        InterviewResponse response = service.schedule(recruiter, hrScreening);

        assertEquals(InterviewRound.HR_SCREENING, response.roundType());
    }

    @Test
    void schedulingWithFinalHRRoundPersistsRoundType() {
        InterviewRequest finalHR = new InterviewRequest(1L, 7L, nextWeek, LocalTime.of(10, 0), LocalTime.of(11, 0),
                InterviewType.ONLINE, InterviewRound.FINAL_HR_ROUND, "https://meet.example.com/abc", null, null);
        InterviewResponse response = service.schedule(recruiter, finalHR);

        assertEquals(InterviewRound.FINAL_HR_ROUND, response.roundType());
    }

    @Test
    void overlappingInterviewsForTheSameInterviewerAreRejected() {
        when(interviewRepository.existsConflict(7L, nextWeek, LocalTime.of(10, 30), LocalTime.of(11, 30),
                InterviewStatus.SCHEDULED, 0L)).thenReturn(true);

        ConflictException ex = assertThrows(ConflictException.class,
                () -> service.schedule(recruiter, request(nextWeek, "10:30", "11:30")));
        assertTrue(ex.getMessage().contains("overlaps"));
        verify(interviewRepository, never()).save(any());
        verify(notifications, never()).notifyUser(any(), any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void endTimeMustBeAfterStartTime() {
        assertThrows(BadRequestException.class, () -> service.schedule(recruiter, request(nextWeek, "11:00", "10:00")));
        assertThrows(BadRequestException.class, () -> service.schedule(recruiter, request(nextWeek, "11:00", "11:00")));
    }

    @Test
    void interviewsCannotBeScheduledInThePast() {
        assertThrows(BadRequestException.class,
                () -> service.schedule(recruiter, request(LocalDate.of(2026, 12, 4), "10:00", "11:00")));
        assertThrows(BadRequestException.class, // today, but 09:00 is before the fixed clock's 10:00
                () -> service.schedule(recruiter, request(LocalDate.of(2026, 12, 5), "09:00", "09:30")));
    }

    @Test
    void onlyActiveInterviewersCanBeAssigned() {
        User notInterviewer = TestData.user(8L, "rec2@example.com", RoleName.RECRUITER);
        when(userRepository.findById(8L)).thenReturn(Optional.of(notInterviewer));
        InterviewRequest r = new InterviewRequest(1L, 8L, nextWeek, LocalTime.of(10, 0), LocalTime.of(11, 0),
                InterviewType.PHONE, InterviewRound.TECHNICAL_ROUND_1, null, null, null);
        assertThrows(BadRequestException.class, () -> service.schedule(recruiter, r));

        interviewer.setEnabled(false);
        assertThrows(BadRequestException.class, () -> service.schedule(recruiter, request(nextWeek, "10:00", "11:00")));
    }

    @Test
    void invalidMeetingLinksAreRejected() {
        InterviewRequest r = new InterviewRequest(1L, 7L, nextWeek, LocalTime.of(10, 0), LocalTime.of(11, 0),
                InterviewType.ONLINE, InterviewRound.TECHNICAL_ROUND_1, "javascript:alert(1)", null, null);
        assertThrows(BadRequestException.class, () -> service.schedule(recruiter, r));
    }

    @Test
    void rejectedOrHiredCandidatesCannotBeScheduled() {
        when(applicationRepository.findById(1L)).thenReturn(Optional.of(application(StageCode.REJECTED)));
        assertThrows(ConflictException.class, () -> service.schedule(recruiter, request(nextWeek, "10:00", "11:00")));
    }

    // ------------------------------------------------------------------ reschedule / cancel

    @Test
    void reschedulingChecksConflictsExcludingItselfAndBumpsTheCounter() {
        Interview existing = scheduled(nextWeek);
        when(interviewRepository.findById(50L)).thenReturn(Optional.of(existing));

        InterviewResponse response = service.reschedule(recruiter, 50L, new RescheduleRequest(
                LocalDate.of(2026, 12, 11), LocalTime.of(14, 0), LocalTime.of(15, 0), null, null, null, "Panel unavailable"));

        assertEquals(LocalDate.of(2026, 12, 11), response.interviewDate());
        assertEquals(1, response.rescheduleCount());
        verify(interviewRepository).existsConflict(7L, LocalDate.of(2026, 12, 11), LocalTime.of(14, 0),
                LocalTime.of(15, 0), InterviewStatus.SCHEDULED, 50L);
        verify(notifications).notifyUser(eq(7L), eq(NotificationType.INTERVIEW_RESCHEDULED), anyString(), anyString(),
                anyString(), eq("INTERVIEW"), eq(50L), isNull());
    }

    @Test
    void reschedulingIntoAConflictIsRejected() {
        when(interviewRepository.findById(50L)).thenReturn(Optional.of(scheduled(nextWeek)));
        when(interviewRepository.existsConflict(eq(7L), any(), any(), any(), eq(InterviewStatus.SCHEDULED), eq(50L)))
                .thenReturn(true);
        assertThrows(ConflictException.class, () -> service.reschedule(recruiter, 50L, new RescheduleRequest(
                LocalDate.of(2026, 12, 11), LocalTime.of(14, 0), LocalTime.of(15, 0), null, null, null, null)));
    }

    @Test
    void cancellingRecordsTheReasonAndOnlyWorksOnScheduledInterviews() {
        Interview existing = scheduled(nextWeek);
        when(interviewRepository.findById(50L)).thenReturn(Optional.of(existing));

        InterviewResponse response = service.cancel(recruiter, 50L, new CancelRequest("Candidate withdrew"));
        assertEquals(InterviewStatus.CANCELLED, response.status());
        assertEquals("Candidate withdrew", response.cancelReason());

        assertThrows(ConflictException.class, () -> service.cancel(recruiter, 50L, new CancelRequest("again")));
        assertThrows(ConflictException.class, () -> service.reschedule(recruiter, 50L, new RescheduleRequest(
                nextWeek, LocalTime.of(10, 0), LocalTime.of(11, 0), null, null, null, null)));
    }

    // ------------------------------------------------------------------ feedback

    @Test
    void assignedInterviewerCanSubmitFeedbackWhichCompletesTheInterview() {
        Interview existing = scheduled(LocalDate.of(2026, 12, 4));
        when(interviewRepository.findById(50L)).thenReturn(Optional.of(existing));

        FeedbackResponse response = service.submitFeedback(TestData.principal(7L, RoleName.INTERVIEWER), 50L, feedback());

        assertEquals(Recommendation.YES, response.recommendation());
        assertEquals(4, response.overallRating());
        assertEquals(InterviewStatus.COMPLETED, existing.getStatus());
        // both the scheduling recruiter (2) and the job's recruiter (10) are told
        verify(notifications).notifyUser(eq(2L), eq(NotificationType.FEEDBACK_SUBMITTED), anyString(), anyString(),
                anyString(), eq("INTERVIEW"), eq(50L), isNull());
        verify(notifications).notifyUser(eq(10L), eq(NotificationType.FEEDBACK_SUBMITTED), anyString(), anyString(),
                anyString(), eq("INTERVIEW"), eq(50L), isNull());
    }

    @Test
    void otherInterviewersAndStaffCannotSubmitFeedback() {
        when(interviewRepository.findById(50L)).thenReturn(Optional.of(scheduled(LocalDate.of(2026, 12, 4))));
        assertThrows(ForbiddenException.class,
                () -> service.submitFeedback(TestData.principal(99L, RoleName.INTERVIEWER), 50L, feedback()));
        assertThrows(ForbiddenException.class,
                () -> service.submitFeedback(TestData.principal(2L, RoleName.RECRUITER), 50L, feedback()));
        verify(feedbackRepository, never()).save(any());
    }

    @Test
    void feedbackCannotBeSubmittedBeforeTheInterviewDateOrTwice() {
        UserPrincipal iv = TestData.principal(7L, RoleName.INTERVIEWER);
        when(interviewRepository.findById(50L)).thenReturn(Optional.of(scheduled(nextWeek)));
        assertThrows(ConflictException.class, () -> service.submitFeedback(iv, 50L, feedback()));

        when(interviewRepository.findById(50L)).thenReturn(Optional.of(scheduled(LocalDate.of(2026, 12, 4))));
        when(feedbackRepository.existsByInterviewId(50L)).thenReturn(true);
        assertThrows(ConflictException.class, () -> service.submitFeedback(iv, 50L, feedback()));
    }

    @Test
    void interviewersCannotSeeInterviewsAssignedToSomeoneElse() {
        when(interviewRepository.findById(50L)).thenReturn(Optional.of(scheduled(nextWeek)));
        assertThrows(ForbiddenException.class, () -> service.get(TestData.principal(99L, RoleName.INTERVIEWER), 50L));
        InterviewResponse own = service.get(TestData.principal(7L, RoleName.INTERVIEWER), 50L);
        assertNull(own.candidate().email()); // contact details hidden from interviewers
    }
}
