package com.hireflow.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hireflow.config.AdminInitializer;
import com.hireflow.config.AppProperties;
import com.hireflow.domain.RoleName;
import com.hireflow.service.ReminderService;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Infrastructure-level checks: migrations, health, admin bootstrap, reminders, search. */
class ApplicationContextIntegrationTest extends IntegrationTestBase {

    @Autowired AdminInitializer adminInitializer;
    @Autowired AppProperties props;
    @Autowired ReminderService reminderService;

    @Test
    void healthEndpointIsPublicAndReportsUp() throws Exception {
        mvc.perform(get("/actuator/health", null)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/actuator/env", null)).andExpect(status().isUnauthorized()); // nothing else is exposed
    }

    @Test
    void flywayCreatedTheSchemaAndReferenceData() {
        assertEquals(4, jdbc.queryForObject("SELECT count(*) FROM roles", Integer.class));
        assertEquals(10, jdbc.queryForObject("SELECT count(*) FROM recruitment_stages", Integer.class));
        assertEquals(7, jdbc.queryForObject("SELECT count(*) FROM recruitment_stages WHERE active", Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM users WHERE email LIKE '%@hireflow.dev'", Integer.class),
                "demo accounts must never be present outside the dev profile");
        assertEquals(5, jdbc.queryForObject("SELECT count(*) FROM flyway_schema_history WHERE success", Integer.class));
    }

    @Test
    void firstAdminIsCreatedFromEnvironmentOnlyWhenNoAdminExists() throws Exception {
        props.getAdmin().setEmail("Boss@Example.com");
        props.getAdmin().setPassword("Str0ngPassword");
        try {
            adminInitializer.run(null);
            assertEquals(1, users.count());
            assertEquals(RoleName.ADMIN, users.findByEmailIgnoreCase("boss@example.com").orElseThrow().getRoleName());
            String hash = users.findByEmailIgnoreCase("boss@example.com").orElseThrow().getPasswordHash();
            assertTrue(hash.startsWith("$2"));
            assertNotEquals("Str0ngPassword", hash);

            // running again (e.g. a restart) never creates a second admin or resets the password
            props.getAdmin().setPassword("AnotherPass123");
            adminInitializer.run(null);
            assertEquals(1, users.count());
            assertTrue(encoder.matches("Str0ngPassword", users.findByEmailIgnoreCase("boss@example.com").orElseThrow().getPasswordHash()));

            mvc.perform(post("/api/auth/login", null, "{\"email\":\"boss@example.com\",\"password\":\"Str0ngPassword\"}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.user.role").value("ADMIN"));
        } finally {
            props.getAdmin().setEmail("");
            props.getAdmin().setPassword("");
        }
    }

    @Test
    void noAdminIsCreatedWithoutCredentialsAndWeakPasswordsAreRefused() throws Exception {
        adminInitializer.run(null);
        assertEquals(0, users.count());

        props.getAdmin().setEmail("boss@example.com");
        props.getAdmin().setPassword("weak");
        try {
            assertThrows(IllegalStateException.class, () -> adminInitializer.run(null));
            assertEquals(0, users.count());
        } finally {
            props.getAdmin().setEmail("");
            props.getAdmin().setPassword("");
        }
    }

    @Test
    void jobClosingRemindersAreCreatedOnceAndDeduplicated() throws Exception {
        createUser("rec@example.com", RoleName.RECRUITER);
        String recruiter = login("rec@example.com");
        long soon = publishedJob(recruiter, "Closing Soon");
        long later = publishedJob(recruiter, "Closing Later");
        jdbc.update("UPDATE jobs SET closing_date = ? WHERE id = ?", java.sql.Date.valueOf(LocalDate.now().plusDays(2)), soon);
        jdbc.update("UPDATE jobs SET closing_date = ? WHERE id = ?", java.sql.Date.valueOf(LocalDate.now().plusDays(30)), later);

        assertEquals(1, reminderService.sendJobClosingReminders());
        assertEquals(1, reminderService.sendJobClosingReminders()); // runs again, but...
        mvc.perform(get("/api/notifications?unread=true", recruiter))
                .andExpect(jsonPath("$.totalElements").value(1)) // ...no duplicate is stored
                .andExpect(jsonPath("$.content[0].type").value("JOB_CLOSING"));
    }

    @Test
    void globalSearchReturnsCandidatesAndJobsForStaffAndOnlyAssignedCandidatesForInterviewers() throws Exception {
        createUser("rec@example.com", RoleName.RECRUITER);
        createUser("int@example.com", RoleName.INTERVIEWER);
        String recruiter = login("rec@example.com");
        String interviewer = login("int@example.com");
        long jobId = publishedJob(recruiter, "Searchable Engineer");
        candidateWithApplication(recruiter, "asha@example.com", jobId);

        mvc.perform(get("/api/search?q=asha", recruiter)).andExpect(jsonPath("$.candidates[0].fullName").value("Asha Rao"));
        mvc.perform(get("/api/search?q=searchable", recruiter)).andExpect(jsonPath("$.jobs[0].title").value("Searchable Engineer"));
        mvc.perform(get("/api/search?q=a", recruiter)).andExpect(jsonPath("$.candidates").isEmpty()); // too short
        mvc.perform(get("/api/search?q=asha", interviewer)).andExpect(jsonPath("$.candidates").isEmpty()); // not assigned
    }
}
