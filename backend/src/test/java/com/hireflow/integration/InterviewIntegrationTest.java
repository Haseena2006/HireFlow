package com.hireflow.integration;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hireflow.TestData;
import com.hireflow.domain.AccountStatus;
import com.hireflow.domain.RoleName;
import com.hireflow.domain.User;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

class InterviewIntegrationTest extends IntegrationTestBase {

    private String recruiter;
    private String interviewer1;
    private String interviewer2;
    private User iv1;
    private User iv2;
    private long candidateId;
    private long applicationId;
    private final LocalDate day = LocalDate.now().plusDays(3);

    @BeforeEach
    void setUp() throws Exception {
        createUser("rec@example.com", RoleName.RECRUITER);
        iv1 = createUser("iv1@example.com", RoleName.INTERVIEWER);
        iv2 = createUser("iv2@example.com", RoleName.INTERVIEWER);
        recruiter = login("rec@example.com");
        interviewer1 = login("iv1@example.com");
        interviewer2 = login("iv2@example.com");
        long[] ids = candidateWithApplication(recruiter, "asha@example.com", publishedJob(recruiter, "Backend Engineer"));
        candidateId = ids[0];
        applicationId = ids[1];
    }

    private String interviewJson(User interviewer, LocalDate date, String start, String end) {
        return "{\"applicationId\":" + applicationId + ",\"interviewerId\":" + interviewer.getId() + ",\"interviewDate\":\"" + date
                + "\",\"startTime\":\"" + start + "\",\"endTime\":\"" + end + "\",\"type\":\"ONLINE\","
                + "\"roundType\":\"TECHNICAL_ROUND_1\",\"meetingLink\":\"https://meet.example.com/room-1\","
                + "\"instructions\":\"Bring system design notes\"}";
    }

    private long schedule(User interviewer, LocalDate date, String start, String end) throws Exception {
        return idOf(mvc.perform(post("/api/interviews", recruiter, interviewJson(interviewer, date, start, end)))
                .andExpect(status().isCreated()).andReturn());
    }

    @Test
    void schedulingDetectsInterviewerConflictsButAllowsBackToBackAndOtherInterviewers() throws Exception {
        long first = schedule(iv1, day, "10:00", "11:00");

        mvc.perform(post("/api/interviews", recruiter, interviewJson(iv1, day, "10:30", "11:30"))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("overlaps")));
        mvc.perform(post("/api/interviews", recruiter, interviewJson(iv1, day, "09:30", "10:30"))).andExpect(status().isConflict());
        mvc.perform(post("/api/interviews", recruiter, interviewJson(iv1, day, "10:15", "10:45"))).andExpect(status().isConflict());

        schedule(iv1, day, "11:00", "12:00");   // back-to-back is fine
        schedule(iv2, day, "10:00", "11:00");   // same time, different interviewer
        schedule(iv1, day.plusDays(1), "10:00", "11:00"); // same time, different day

        // a cancelled interview frees the slot
        mvc.perform(post("/api/interviews/" + first + "/cancel", recruiter, "{\"reason\":\"Candidate unavailable\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        schedule(iv1, day, "10:00", "11:00");
    }

    @Test
    void schedulingValidatesInput() throws Exception {
        mvc.perform(post("/api/interviews", recruiter, interviewJson(iv1, day, "11:00", "10:00"))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/interviews", recruiter, interviewJson(iv1, LocalDate.now().minusDays(1), "10:00", "11:00")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/interviews", recruiter, interviewJson(iv1, day, "10:00", "11:00").replace("https://meet.example.com/room-1", "not a url")))
                .andExpect(status().isBadRequest());
        User notInterviewer = users.findByEmailIgnoreCase("rec@example.com").orElseThrow();
        mvc.perform(post("/api/interviews", recruiter, interviewJson(notInterviewer, day, "10:00", "11:00"))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/interviews", recruiter, interviewJson(iv1, day, "10:00", "11:00").replace("\"applicationId\":" + applicationId, "\"applicationId\":9999")))
                .andExpect(status().isNotFound());
    }

    @Test
    void reschedulingAndReassigningNotifiesTheInterviewersAndRespectsConflicts() throws Exception {
        long id = schedule(iv1, day, "10:00", "11:00");
        schedule(iv1, day.plusDays(1), "14:00", "15:00");

        mvc.perform(put("/api/interviews/" + id + "/reschedule", recruiter,
                "{\"interviewDate\":\"" + day.plusDays(1) + "\",\"startTime\":\"14:30\",\"endTime\":\"15:30\"}")).andExpect(status().isConflict());

        mvc.perform(put("/api/interviews/" + id + "/reschedule", recruiter,
                "{\"interviewDate\":\"" + day.plusDays(2) + "\",\"startTime\":\"14:00\",\"endTime\":\"15:00\",\"roundType\":\"MANAGERIAL_ROUND\",\"reason\":\"Panel clash\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.rescheduleCount").value(1))
                .andExpect(jsonPath("$.roundType").value("MANAGERIAL_ROUND"))
                .andExpect(jsonPath("$.interviewDate").value(day.plusDays(2).toString()));
        mvc.perform(get("/api/notifications/unread-count", interviewer1)).andExpect(jsonPath("$.count").value(3)); // 2 assigned + 1 rescheduled

        mvc.perform(put("/api/interviews/" + id + "/reschedule", recruiter,
                "{\"interviewDate\":\"" + day.plusDays(2) + "\",\"startTime\":\"14:00\",\"endTime\":\"15:00\",\"interviewerId\":" + iv2.getId() + "}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.interviewer.id").value(iv2.getId().intValue()));
        mvc.perform(get("/api/notifications/unread-count", interviewer2)).andExpect(jsonPath("$.count").value(1));
    }

    @Test
    void interviewersOnlySeeTheirOwnInterviewsAndCandidateDetailsWithoutContactInfo() throws Exception {
        long mine = schedule(iv1, day, "10:00", "11:00");

        mvc.perform(get("/api/interviews", interviewer1)).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].candidate.email").value(nullValue()))
                .andExpect(jsonPath("$.content[0].candidate.fullName").value("Asha Rao"))
                .andExpect(jsonPath("$.content[0].instructions").value("Bring system design notes"));
        mvc.perform(get("/api/interviews", interviewer2)).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/interviews/" + mine, interviewer1)).andExpect(status().isOk());
        mvc.perform(get("/api/interviews/" + mine, interviewer2)).andExpect(status().isForbidden());
        mvc.perform(get("/api/interviews?interviewerId=" + iv1.getId(), interviewer2)).andExpect(jsonPath("$.totalElements").value(0)); // filter cannot be abused

        mvc.perform(get("/api/candidates/" + candidateId, interviewer1)).andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Asha Rao"))
                .andExpect(jsonPath("$.email").value(nullValue()))
                .andExpect(jsonPath("$.phone").value(nullValue()));
        mvc.perform(get("/api/candidates/" + candidateId, interviewer2)).andExpect(status().isForbidden());

        // assigned interviewers can download the resume, others cannot
        long resumeId = idOf(mvc.perform(MockMvcRequestBuilders.multipart("/api/candidates/" + candidateId + "/resumes")
                .file(new MockMultipartFile("file", "cv.pdf", "application/pdf", TestData.pdfBytes()))
                .header("Authorization", "Bearer " + recruiter)).andExpect(status().isCreated()).andReturn());
        mvc.perform(get("/api/resumes/" + resumeId + "/download", interviewer1)).andExpect(status().isOk());
        mvc.perform(get("/api/resumes/" + resumeId + "/download", interviewer2)).andExpect(status().isForbidden());

        mvc.perform(get("/api/interviews/calendar?from=" + day.minusDays(1) + "&to=" + day.plusDays(1), recruiter))
                .andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/interviews/calendar?from=2026-01-01&to=2027-12-31", recruiter)).andExpect(status().isBadRequest());
    }

    @Test
    void onlyTheAssignedInterviewerCanSubmitFeedbackOnceAndOnlyAfterTheInterviewDate() throws Exception {
        long future = schedule(iv1, day, "10:00", "11:00");
        String feedback = "{\"technicalRating\":4,\"communicationRating\":5,\"problemSolvingRating\":4,\"overallRating\":4,"
                + "\"strengths\":\"Clear thinker\",\"improvements\":\"System design\",\"recommendation\":\"STRONG_YES\"}";

        mvc.perform(post("/api/interviews/" + future + "/feedback", interviewer1, feedback)).andExpect(status().isConflict()); // too early

        // an interview that took place yesterday (inserted directly - the API refuses to schedule in the past)
        jdbc.update("INSERT INTO interviews (application_id, interviewer_id, scheduled_by, interview_date, start_time, end_time, interview_type, status)"
                + " VALUES (?, ?, (SELECT id FROM users WHERE email = 'rec@example.com'), current_date - 1, '10:00', '11:00', 'PHONE', 'SCHEDULED')",
                applicationId, iv1.getId());
        long past = jdbc.queryForObject("SELECT max(id) FROM interviews", Long.class);

        mvc.perform(post("/api/interviews/" + past + "/feedback", interviewer2, feedback)).andExpect(status().isForbidden());
        mvc.perform(post("/api/interviews/" + past + "/feedback", recruiter, feedback)).andExpect(status().isForbidden());
        mvc.perform(post("/api/interviews/" + past + "/feedback", interviewer1, feedback.replace("\"overallRating\":4", "\"overallRating\":9")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.overallRating").exists());
        mvc.perform(post("/api/interviews/" + past + "/feedback", interviewer1, feedback.replace("STRONG_YES", "PERHAPS")))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/interviews/" + past + "/feedback", interviewer1, feedback))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.recommendation").value("STRONG_YES"))
                .andExpect(jsonPath("$.overallRating").value(4));
        mvc.perform(post("/api/interviews/" + past + "/feedback", interviewer1, feedback)).andExpect(status().isConflict()); // twice

        mvc.perform(get("/api/interviews/" + past, recruiter)).andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.rating").value(4)).andExpect(jsonPath("$.feedback.strengths").value("Clear thinker"));
        mvc.perform(get("/api/interviews/" + past + "/feedback", recruiter)).andExpect(status().isOk());
        mvc.perform(get("/api/interviews/" + future + "/feedback", recruiter)).andExpect(status().isNotFound());

        // bucket filter splits Upcoming, Completed, Cancelled cleanly
        mvc.perform(get("/api/interviews?bucket=UPCOMING", recruiter)).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/interviews?bucket=COMPLETED", recruiter)).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/interviews?bucket=CANCELLED", recruiter)).andExpect(jsonPath("$.totalElements").value(0));

        // the scheduling recruiter is notified
        mvc.perform(get("/api/notifications?unread=true", recruiter))
                .andExpect(jsonPath("$.content[?(@.type=='FEEDBACK_SUBMITTED')]", hasSize(1)));
        mvc.perform(get("/api/interviews/summary", interviewer1)).andExpect(jsonPath("$.completed").value(1)).andExpect(jsonPath("$.upcoming").value(1));
    }

    @Test
    void notificationsCanBeReadIndividuallyOrAllAtOnce() throws Exception {
        schedule(iv1, day, "10:00", "11:00");
        schedule(iv1, day, "12:00", "13:00");
        mvc.perform(get("/api/notifications/unread-count", interviewer1)).andExpect(jsonPath("$.count").value(2));

        long first = ((Number) com.jayway.jsonpath.JsonPath.read(mvc.perform(get("/api/notifications", interviewer1)).andReturn()
                .getResponse().getContentAsString(), "$.content[0].id")).longValue();
        mvc.perform(post("/api/notifications/" + first + "/read", interviewer1, "")).andExpect(status().isNoContent());
        mvc.perform(get("/api/notifications/unread-count", interviewer1)).andExpect(jsonPath("$.count").value(1));
        mvc.perform(post("/api/notifications/" + first + "/read", interviewer2, "")).andExpect(status().isNotFound()); // not yours

        mvc.perform(post("/api/notifications/read-all", interviewer1, "")).andExpect(jsonPath("$.updated").value(1));
        mvc.perform(get("/api/notifications?unread=true", interviewer1)).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/notifications", interviewer1)).andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void lookupReturnsOnlyApprovedActiveInterviewers() throws Exception {
        User pending = createUser("pending-iv@example.com", RoleName.INTERVIEWER, false);
        pending.setStatus(AccountStatus.PENDING);
        users.saveAndFlush(pending);

        mvc.perform(get("/api/users/lookup?role=INTERVIEWER", recruiter))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].role", everyItem(is("INTERVIEWER"))))
                .andExpect(jsonPath("$[*].email", not(hasItem("pending-iv@example.com"))))
                .andExpect(jsonPath("$[*].email", not(hasItem("rec@example.com"))));
    }

    @Test
    void databaseConstraintAlsoPreventsOverlapEvenIfTheApplicationCheckWereBypassed() {
        jdbc.update("INSERT INTO interviews (application_id, interviewer_id, interview_date, start_time, end_time, interview_type, status)"
                + " VALUES (?, ?, ?, '10:00', '11:00', 'PHONE', 'SCHEDULED')", applicationId, iv1.getId(), java.sql.Date.valueOf(day));
        org.junit.jupiter.api.Assertions.assertThrows(org.springframework.dao.DataIntegrityViolationException.class, () ->
                jdbc.update("INSERT INTO interviews (application_id, interviewer_id, interview_date, start_time, end_time, interview_type, status)"
                        + " VALUES (?, ?, ?, '10:30', '11:30', 'PHONE', 'SCHEDULED')", applicationId, iv1.getId(), java.sql.Date.valueOf(day)));
    }
}
