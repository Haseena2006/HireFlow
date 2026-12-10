package com.hireflow.support;

import com.hireflow.domain.*;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;

/** Small factory methods for building in-memory entities in unit tests. */
public final class TestEntities {

    public static final Instant NOW = Instant.parse("2030-06-15T10:00:00Z");

    private TestEntities() { }

    public static Clock clock() {
        return Clock.fixed(NOW, ZoneOffset.UTC);
    }

    public static User user(Long id, RoleName role) {
        Role r = new Role();
        r.setName(role);
        User u = new User();
        u.setId(id);
        u.setFullName(role.name().toLowerCase() + id);
        u.setEmail(role.name().toLowerCase() + id + "@test.dev");
        u.setPasswordHash("hash");
        u.setRole(r);
        u.setEnabled(true);
        return u;
    }

    public static RecruitmentStage stage(int id, StageCode code) {
        RecruitmentStage s = new RecruitmentStage();
        s.setId(id);
        s.setCode(code.name());
        s.setName(code.name().substring(0, 1) + code.name().substring(1).toLowerCase());
        s.setColor("#123456");
        s.setDisplayOrder(id);
        s.setActive(true);
        return s;
    }

    public static Job job(Long id, User recruiter, JobStatus status, LocalDate closing) {
        Job j = new Job();
        j.setId(id);
        j.setTitle("Backend Engineer");
        j.setDepartment("Engineering");
        j.setLocation("Remote");
        j.setEmploymentType(EmploymentType.FULL_TIME);
        j.setExperienceLevel(ExperienceLevel.MID);
        j.setDescription("desc");
        j.setRequiredSkills(List.of("Java"));
        j.setStatus(status);
        j.setRecruiter(recruiter);
        j.setClosingDate(closing);
        return j;
    }

    public static Candidate candidate(Long id) {
        Candidate c = new Candidate();
        c.setId(id);
        c.setFullName("Candidate " + id);
        c.setEmail("c" + id + "@example.com");
        c.setSkills(List.of("Java"));
        return c;
    }

    public static Application application(Long id, Candidate c, Job j, RecruitmentStage stage) {
        Application a = new Application();
        a.setId(id);
        a.setCandidate(c);
        a.setJob(j);
        a.setStage(stage);
        a.setAppliedAt(NOW.minusSeconds(86_400));
        a.setStageEnteredAt(NOW.minusSeconds(3_600));
        return a;
    }

    public static Interview interview(Long id, Application a, User interviewer, User scheduledBy, LocalDate date) {
        Interview i = new Interview();
        i.setId(id);
        i.setApplication(a);
        i.setInterviewer(interviewer);
        i.setScheduledBy(scheduledBy);
        i.setInterviewDate(date);
        i.setStartTime(LocalTime.of(10, 0));
        i.setEndTime(LocalTime.of(11, 0));
        i.setType(InterviewType.ONLINE);
        i.setStatus(InterviewStatus.SCHEDULED);
        return i;
    }
}
