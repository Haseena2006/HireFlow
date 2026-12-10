package com.hireflow.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

import com.hireflow.TestData;
import com.hireflow.domain.*;
import com.hireflow.dto.ApplicationDtos.ApplicationResponse;
import com.hireflow.dto.ApplicationDtos.StageChangeRequest;
import com.hireflow.exception.BadRequestException;
import com.hireflow.exception.ConflictException;
import com.hireflow.mapper.DtoMapper;
import com.hireflow.repository.*;
import com.hireflow.security.UserPrincipal;
import com.hireflow.service.impl.ApplicationServiceImpl;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ApplicationServiceTest {

    @Mock ApplicationRepository applicationRepository;
    @Mock CandidateRepository candidateRepository;
    @Mock JobRepository jobRepository;
    @Mock StageRepository stageRepository;
    @Mock StageHistoryRepository historyRepository;
    @Mock UserRepository userRepository;
    @Mock NotificationService notifications;

    private final Instant now = Instant.parse("2026-12-05T10:00:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    private final UserPrincipal actor = TestData.principal(20L, RoleName.RECRUITER);
    private ApplicationServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ApplicationServiceImpl(applicationRepository, candidateRepository, jobRepository, stageRepository,
                historyRepository, userRepository, notifications, new DtoMapper(clock), clock);
        for (StageCode code : StageCode.values()) {
            when(stageRepository.findByCode(code.name())).thenReturn(Optional.of(stage(code, true)));
        }
        when(userRepository.getReferenceById(20L)).thenReturn(TestData.user(20L, "actor@example.com", RoleName.RECRUITER));
        when(applicationRepository.save(any(Application.class))).thenAnswer(inv -> {
            Application a = inv.getArgument(0);
            a.setId(1L);
            return a;
        });
    }

    private RecruitmentStage stage(StageCode code, boolean active) {
        RecruitmentStage s = new RecruitmentStage();
        s.setId(code.ordinal() + 1);
        s.setCode(code.name());
        s.setName(code.name().substring(0, 1) + code.name().substring(1).toLowerCase());
        s.setColor("#123456");
        s.setActive(active);
        return s;
    }

    private Job job(JobStatus status) {
        Job j = new Job();
        j.setId(5L);
        j.setTitle("Java Developer");
        j.setDepartment("Engineering");
        j.setStatus(status);
        j.setRecruiter(TestData.user(10L, "owner@example.com", RoleName.RECRUITER));
        return j;
    }

    private Candidate candidate() {
        Candidate c = new Candidate();
        c.setId(7L);
        c.setFullName("Asha Rao");
        c.setEmail("asha@example.com");
        return c;
    }

    private Application application(StageCode stage) {
        Application a = new Application();
        a.setId(1L);
        a.setCandidate(candidate());
        a.setJob(job(JobStatus.PUBLISHED));
        a.setStage(stage(stage, true));
        a.setAppliedAt(now.minusSeconds(86400));
        a.setStageEnteredAt(now.minusSeconds(3600));
        return a;
    }

    @Test
    void applyingCreatesApplicationInAppliedStageWithFirstHistoryEntryAndNotifiesTheRecruiter() {
        Application result = service.apply(candidate(), job(JobStatus.PUBLISHED), actor);

        assertEquals("APPLIED", result.getStage().getCode());
        assertEquals(now, result.getAppliedAt());
        ArgumentCaptor<ApplicationStageHistory> history = ArgumentCaptor.forClass(ApplicationStageHistory.class);
        verify(historyRepository).save(history.capture());
        assertNull(history.getValue().getFromStage());
        assertEquals("APPLIED", history.getValue().getToStage().getCode());
        verify(notifications).notifyUser(eq(10L), eq(NotificationType.NEW_APPLICATION), anyString(), anyString(),
                anyString(), eq("APPLICATION"), any(), isNull());
    }

    @Test
    void duplicateApplicationsAreRejected() {
        when(applicationRepository.existsByCandidateIdAndJobId(7L, 5L)).thenReturn(true);
        assertThrows(ConflictException.class, () -> service.apply(candidate(), job(JobStatus.PUBLISHED), actor));
        verify(applicationRepository, never()).save(any());
    }

    @Test
    void applicationsRequireAPublishedJob() {
        assertThrows(ConflictException.class, () -> service.apply(candidate(), job(JobStatus.DRAFT), actor));
        assertThrows(ConflictException.class, () -> service.apply(candidate(), job(JobStatus.CLOSED), actor));
    }

    @Test
    void movingStageClosesTheOpenHistoryEntryAndRecordsANewOne() {
        Application app = application(StageCode.SCREENING);
        ApplicationStageHistory open = new ApplicationStageHistory();
        open.setEnteredAt(now.minusSeconds(3600));
        when(applicationRepository.findById(1L)).thenReturn(Optional.of(app));
        when(historyRepository.findFirstByApplicationIdAndExitedAtIsNullOrderByIdDesc(1L)).thenReturn(Optional.of(open));

        ApplicationResponse response = service.changeStage(actor, 1L, new StageChangeRequest("shortlisted", "  Strong profile "));

        assertEquals("SHORTLISTED", response.stage().code());
        assertEquals(now, app.getStageEnteredAt());
        assertEquals(now, open.getExitedAt());
        ArgumentCaptor<ApplicationStageHistory> entry = ArgumentCaptor.forClass(ApplicationStageHistory.class);
        verify(historyRepository).save(entry.capture());
        assertEquals("SCREENING", entry.getValue().getFromStage().getCode());
        assertEquals("SHORTLISTED", entry.getValue().getToStage().getCode());
        assertEquals("Strong profile", entry.getValue().getComment());
        assertNull(entry.getValue().getExitedAt());
        verify(notifications).notifyUser(eq(10L), eq(NotificationType.STAGE_CHANGED), anyString(), anyString(),
                anyString(), eq("APPLICATION"), eq(1L), isNull());
    }

    @Test
    void noNotificationWhenTheJobRecruiterMovesTheCandidateThemselves() {
        Application app = application(StageCode.APPLIED);
        when(applicationRepository.findById(1L)).thenReturn(Optional.of(app));
        service.changeStage(TestData.principal(10L, RoleName.RECRUITER), 1L, new StageChangeRequest("SCREENING", null));
        verify(notifications, never()).notifyUser(any(), any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void movingToTheSameStageOrAnUnknownStageIsRejected() {
        when(applicationRepository.findById(1L)).thenReturn(Optional.of(application(StageCode.SCREENING)));
        assertThrows(BadRequestException.class, () -> service.changeStage(actor, 1L, new StageChangeRequest("SCREENING", null)));
        assertThrows(BadRequestException.class, () -> service.changeStage(actor, 1L, new StageChangeRequest("NOPE", null)));
    }

    @Test
    void hiredCandidatesAreTerminal() {
        when(applicationRepository.findById(1L)).thenReturn(Optional.of(application(StageCode.HIRED)));
        assertThrows(ConflictException.class, () -> service.changeStage(actor, 1L, new StageChangeRequest("INTERVIEW", null)));
    }

    @Test
    void inactiveStagesCannotBeTargeted() {
        when(stageRepository.findByCode("SELECTED")).thenReturn(Optional.of(stage(StageCode.SELECTED, false)));
        when(applicationRepository.findById(1L)).thenReturn(Optional.of(application(StageCode.INTERVIEW)));
        assertThrows(BadRequestException.class, () -> service.changeStage(actor, 1L, new StageChangeRequest("SELECTED", null)));
    }

    @Test
    void historyForUnknownApplicationIsNotFound() {
        when(applicationRepository.existsById(99L)).thenReturn(false);
        assertThrows(com.hireflow.exception.NotFoundException.class, () -> service.history(99L));
        when(applicationRepository.existsById(1L)).thenReturn(true);
        when(historyRepository.findByApplicationIdOrderByEnteredAtAscIdAsc(1L)).thenReturn(List.of());
        assertTrue(service.history(1L).isEmpty());
    }
}
