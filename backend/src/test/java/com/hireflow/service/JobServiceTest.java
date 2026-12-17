package com.hireflow.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.hireflow.TestData;
import com.hireflow.domain.*;
import com.hireflow.dto.JobDtos.JobRequest;
import com.hireflow.dto.JobDtos.JobResponse;
import com.hireflow.exception.BadRequestException;
import com.hireflow.exception.ConflictException;
import com.hireflow.exception.ForbiddenException;
import com.hireflow.mapper.DtoMapper;
import com.hireflow.repository.ApplicationRepository;
import com.hireflow.repository.JobRepository;
import com.hireflow.repository.UserRepository;
import com.hireflow.security.UserPrincipal;
import com.hireflow.service.impl.JobServiceImpl;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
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
class JobServiceTest {

    @Mock JobRepository jobRepository;
    @Mock ApplicationRepository applicationRepository;
    @Mock UserRepository userRepository;

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-05T10:00:00Z"), ZoneOffset.UTC);
    private final UserPrincipal recruiter = TestData.principal(2L, RoleName.RECRUITER);
    private JobServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new JobServiceImpl(jobRepository, applicationRepository, userRepository, new DtoMapper(clock), clock);
        when(jobRepository.save(any(Job.class))).thenAnswer(inv -> {
            Job j = inv.getArgument(0);
            j.setId(100L);
            return j;
        });
        when(userRepository.getReferenceById(2L)).thenReturn(TestData.user(2L, "r@example.com", RoleName.RECRUITER));
        when(applicationRepository.countByJobIds(any())).thenReturn(List.<Object[]>of());
    }

    private JobRequest request(BigDecimal min, BigDecimal max, LocalDate closing) {
        return new JobRequest("Java Developer", "Engineering", "Pune", EmploymentType.FULL_TIME, ExperienceLevel.MID,
                WorkMode.ONSITE, min, max, "INR", "Build APIs", List.of("Java", "java", " Spring ", ""), "Resp", "Req", closing, null);
    }

    private Job job(JobStatus status, Long recruiterId, LocalDate closing) {
        Job j = new Job();
        j.setId(100L);
        j.setTitle("Java Developer");
        j.setDepartment("Engineering");
        j.setLocation("Pune");
        j.setEmploymentType(EmploymentType.FULL_TIME);
        j.setExperienceLevel(ExperienceLevel.MID);
        j.setDescription("d");
        j.setStatus(status);
        j.setClosingDate(closing);
        j.setRecruiter(TestData.user(recruiterId, "r" + recruiterId + "@example.com", RoleName.RECRUITER));
        return j;
    }

    @Test
    void createdJobsStartAsDraftOwnedByTheCreatorWithCleanSkills() {
        JobResponse response = service.create(recruiter,
                request(new BigDecimal("500000"), new BigDecimal("900000"), LocalDate.of(2026, 12, 31)));

        assertEquals(JobStatus.DRAFT, response.status());
        assertEquals(2L, response.recruiter().id());
        assertEquals(List.of("Java", "Spring"), response.requiredSkills()); // trimmed, de-duplicated, blanks dropped
    }

    @Test
    void createdJobPersistsRemoteWorkMode() {
        JobRequest remote = new JobRequest("Java Developer", "Engineering", "Pune", EmploymentType.FULL_TIME,
                ExperienceLevel.MID, WorkMode.REMOTE, new BigDecimal("500000"), new BigDecimal("900000"),
                "INR", "Build APIs", List.of("Java", "Spring"), "Resp", "Req",
                LocalDate.of(2026, 12, 31), null);
        JobResponse response = service.create(recruiter, remote);

        assertEquals(WorkMode.REMOTE, response.workMode());
    }

    @Test
    void createdJobPersistsHybridWorkMode() {
        JobRequest hybrid = new JobRequest("Java Developer", "Engineering", "Pune", EmploymentType.FULL_TIME,
                ExperienceLevel.MID, WorkMode.HYBRID, new BigDecimal("500000"), new BigDecimal("900000"),
                "INR", "Build APIs", List.of("Java", "Spring"), "Resp", "Req",
                LocalDate.of(2026, 12, 31), null);
        JobResponse response = service.create(recruiter, hybrid);

        assertEquals(WorkMode.HYBRID, response.workMode());
    }

    @Test
    void salaryRangeMustBeConsistent() {
        assertThrows(BadRequestException.class, () -> service.create(recruiter,
                request(new BigDecimal("900000"), new BigDecimal("500000"), null)));
    }

    @Test
    void closingDateCannotBeInThePastOnCreate() {
        assertThrows(BadRequestException.class, () -> service.create(recruiter,
                request(null, null, LocalDate.of(2026, 12, 1))));
    }

    @Test
    void publishingMovesDraftToPublishedAndStampsPublishedAt() {
        Job draft = job(JobStatus.DRAFT, 2L, LocalDate.of(2026, 12, 31));
        when(jobRepository.findById(100L)).thenReturn(Optional.of(draft));

        JobResponse response = service.publish(recruiter, 100L);

        assertEquals(JobStatus.PUBLISHED, response.status());
        assertEquals(clock.instant(), response.publishedAt());
    }

    @Test
    void publishingIsRefusedWhenClosingDateHasPassed() {
        when(jobRepository.findById(100L)).thenReturn(Optional.of(job(JobStatus.DRAFT, 2L, LocalDate.of(2026, 12, 1))));
        assertThrows(ConflictException.class, () -> service.publish(recruiter, 100L));
    }

    @Test
    void onlyPublishedJobsCanBePaused() {
        when(jobRepository.findById(100L)).thenReturn(Optional.of(job(JobStatus.DRAFT, 2L, null)));
        assertThrows(ConflictException.class, () -> service.pause(recruiter, 100L));
    }

    @Test
    void closingRecordsTheClosingTimestamp() {
        when(jobRepository.findById(100L)).thenReturn(Optional.of(job(JobStatus.PUBLISHED, 2L, null)));
        JobResponse response = service.close(recruiter, 100L);
        assertEquals(JobStatus.CLOSED, response.status());
        assertEquals(clock.instant(), response.closedAt());
    }

    @Test
    void recruitersCannotModifyJobsOwnedByOthersButAdminsCan() {
        when(jobRepository.findById(100L)).thenReturn(Optional.of(job(JobStatus.PUBLISHED, 9L, null)));
        assertThrows(ForbiddenException.class, () -> service.close(recruiter, 100L));
        assertEquals(JobStatus.CLOSED, service.close(TestData.principal(1L, RoleName.ADMIN), 100L).status());
    }

    @Test
    void jobsWithApplicationsCannotBeDeleted() {
        when(jobRepository.findById(100L)).thenReturn(Optional.of(job(JobStatus.CLOSED, 2L, null)));
        when(applicationRepository.existsByJobId(100L)).thenReturn(true);
        assertThrows(ConflictException.class, () -> service.delete(recruiter, 100L));
        verify(jobRepository, never()).delete(any(Job.class));
    }

    @Test
    void jobsWithoutApplicationsCanBeDeleted() {
        Job j = job(JobStatus.DRAFT, 2L, null);
        when(jobRepository.findById(100L)).thenReturn(Optional.of(j));
        when(applicationRepository.existsByJobId(100L)).thenReturn(false);
        service.delete(recruiter, 100L);
        verify(jobRepository).delete(j);
    }
}
