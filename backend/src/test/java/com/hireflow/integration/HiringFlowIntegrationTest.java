package com.hireflow.integration;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hireflow.domain.RoleName;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Job -> publish -> candidate -> application -> pipeline stages -> history, end to end through HTTP. */
class HiringFlowIntegrationTest extends IntegrationTestBase {

    private String recruiter;

    @BeforeEach
    void setUp() throws Exception {
        createUser("rec@example.com", RoleName.RECRUITER);
        recruiter = login("rec@example.com");
    }

    @Test
    void jobLifecycleCreatePublishPauseCloseDelete() throws Exception {
        long id = idOf(mvc.perform(post("/api/jobs", recruiter, jobJson("Backend Engineer")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.requiredSkills", contains("Java", "Spring")))
                .andReturn());

        mvc.perform(post("/api/jobs/" + id + "/pause", recruiter, "")).andExpect(status().isConflict()); // not published yet
        mvc.perform(post("/api/jobs/" + id + "/publish", recruiter, "")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED")).andExpect(jsonPath("$.publishedAt").exists());
        mvc.perform(post("/api/jobs/" + id + "/pause", recruiter, "")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAUSED"));
        mvc.perform(post("/api/jobs/" + id + "/close", recruiter, "")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));

        mvc.perform(delete("/api/jobs/" + id, recruiter)).andExpect(status().isNoContent());
        mvc.perform(get("/api/jobs/" + id, recruiter)).andExpect(status().isNotFound());
    }

    @Test
    void jobValidationAndSearchFilterSortPagination() throws Exception {
        mvc.perform(post("/api/jobs", recruiter, "{\"title\":\"\",\"department\":\"x\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.title").exists());
        mvc.perform(post("/api/jobs", recruiter, jobJson("Bad Salary").replace("\"salaryMin\":800000,\"salaryMax\":1500000", "\"salaryMin\":2000000,\"salaryMax\":1000000")))
                .andExpect(status().isBadRequest());

        publishedJob(recruiter, "Alpha Java Developer");
        publishedJob(recruiter, "Beta Data Analyst");
        mvc.perform(post("/api/jobs", recruiter, jobJson("Gamma Draft Role"))).andExpect(status().isCreated());

        mvc.perform(get("/api/jobs?q=java", recruiter)).andExpect(jsonPath("$.totalElements").value(3)); // skills include Java
        mvc.perform(get("/api/jobs?q=alpha", recruiter)).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/jobs?status=DRAFT", recruiter)).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/jobs?size=2&page=1&sort=title,asc", recruiter))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content[0].title").value("Gamma Draft Role"));
        mvc.perform(get("/api/jobs?sort=passwordHash,asc", recruiter)).andExpect(status().isBadRequest()); // not whitelisted
    }

    @Test
    void candidateWithApplicationMovesThroughThePipelineAndHistoryIsRecorded() throws Exception {
        long jobId = publishedJob(recruiter, "Backend Engineer");
        long[] ids = candidateWithApplication(recruiter, "asha@example.com", jobId);
        long candidateId = ids[0], applicationId = ids[1];

        mvc.perform(get("/api/candidates/" + candidateId, recruiter))
                .andExpect(jsonPath("$.currentApplication.stage.code").value("APPLIED"))
                .andExpect(jsonPath("$.applicationCount").value(1))
                .andExpect(jsonPath("$.hasResume").value(false))
                .andExpect(jsonPath("$.currentDesignation").value("Software Engineer"))
                .andExpect(jsonPath("$.previousCompany").value("Acme Corp"))
                .andExpect(jsonPath("$.githubUrl").value("https://github.com/asha"))
                .andExpect(jsonPath("$.stageHistories", hasSize(1)));

        mvc.perform(put("/api/applications/" + applicationId + "/stage", recruiter, "{\"stage\":\"SCREENING\",\"comment\":\"Phone screen done\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.stage.code").value("SCREENING"));
        mvc.perform(put("/api/applications/" + applicationId + "/stage", recruiter, "{\"stage\":\"SCREENING\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/applications/" + applicationId + "/stage", recruiter, "{\"stage\":\"INTERVIEW_SCHEDULED\"}"))
                .andExpect(status().isBadRequest()); // duplicate stage deactivated
        mvc.perform(put("/api/applications/" + applicationId + "/stage", recruiter, "{\"stage\":\"BOGUS\"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/api/applications/" + applicationId + "/history", recruiter))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].toStage.code").value("APPLIED"))
                .andExpect(jsonPath("$[0].exitedAt").isNotEmpty())
                .andExpect(jsonPath("$[1].fromStage.code").value("APPLIED"))
                .andExpect(jsonPath("$[1].toStage.code").value("SCREENING"))
                .andExpect(jsonPath("$[1].comment").value("Phone screen done"))
                .andExpect(jsonPath("$[1].exitedAt").value(nullValue()));

        mvc.perform(get("/api/pipeline?jobId=" + jobId, recruiter))
                .andExpect(jsonPath("$.columns", hasSize(7)))
                .andExpect(jsonPath("$.columns[?(@.stage.code=='SCREENING')].count").value(contains(1)))
                .andExpect(jsonPath("$.columns[?(@.stage.code=='APPLIED')].count").value(contains(0)))
                .andExpect(jsonPath("$.columns[?(@.stage.code=='SCREENING')].cards[0].candidateName").value(contains("Asha Rao")));

        // Hold status toggles independently of pipeline stages
        mvc.perform(put("/api/applications/" + applicationId + "/hold", recruiter, "{\"onHold\":true,\"reason\":\"Waiting on client\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.onHold").value(true))
                .andExpect(jsonPath("$.holdReason").value("Waiting on client"));
        mvc.perform(get("/api/pipeline?jobId=" + jobId + "&onHold=true", recruiter))
                .andExpect(jsonPath("$.columns[?(@.stage.code=='SCREENING')].count").value(contains(1)));
        mvc.perform(get("/api/pipeline?jobId=" + jobId + "&onHold=false", recruiter))
                .andExpect(jsonPath("$.columns[?(@.stage.code=='SCREENING')].count").value(contains(0)));
        mvc.perform(put("/api/applications/" + applicationId + "/hold", recruiter, "{\"onHold\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.onHold").value(false));

        // persisted in PostgreSQL
        org.junit.jupiter.api.Assertions.assertEquals("SCREENING", jdbc.queryForObject(
                "SELECT s.code FROM applications a JOIN recruitment_stages s ON s.id = a.stage_id WHERE a.id = ?", String.class, applicationId));

        // HIRED is terminal
        mvc.perform(put("/api/applications/" + applicationId + "/stage", recruiter, "{\"stage\":\"HIRED\"}")).andExpect(status().isOk());
        mvc.perform(put("/api/applications/" + applicationId + "/stage", recruiter, "{\"stage\":\"INTERVIEW\"}")).andExpect(status().isConflict());
    }

    @Test
    void duplicateCandidatesAndApplicationsAreRejected() throws Exception {
        long jobId = publishedJob(recruiter, "Backend Engineer");
        long[] ids = candidateWithApplication(recruiter, "asha@example.com", jobId);

        mvc.perform(post("/api/candidates", recruiter, candidateJson("ASHA@example.com", null))).andExpect(status().isConflict());
        mvc.perform(post("/api/applications", recruiter, "{\"candidateId\":" + ids[0] + ",\"jobId\":" + jobId + "}"))
                .andExpect(status().isConflict());

        long job2 = publishedJob(recruiter, "Frontend Engineer");
        mvc.perform(post("/api/applications", recruiter, "{\"candidateId\":" + ids[0] + ",\"jobId\":" + job2 + "}"))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/candidates/" + ids[0], recruiter)).andExpect(jsonPath("$.applicationCount").value(2));
    }

    @Test
    void applicationsRequireAPublishedJobAndJobsWithApplicationsCannotBeDeleted() throws Exception {
        long draft = idOf(mvc.perform(post("/api/jobs", recruiter, jobJson("Draft Role"))).andReturn());
        mvc.perform(post("/api/candidates", recruiter, candidateJson("a@example.com", draft))).andExpect(status().isConflict());

        long jobId = publishedJob(recruiter, "Live Role");
        candidateWithApplication(recruiter, "b@example.com", jobId);
        mvc.perform(delete("/api/jobs/" + jobId, recruiter)).andExpect(status().isConflict());
    }

    @Test
    void candidateSearchFilterAndNotes() throws Exception {
        long jobId = publishedJob(recruiter, "Backend Engineer");
        long[] ids = candidateWithApplication(recruiter, "asha@example.com", jobId);
        mvc.perform(post("/api/candidates", recruiter,
                "{\"fullName\":\"Ravi Kumar\",\"email\":\"ravi@example.com\",\"skills\":[\"Python\"],\"location\":\"Delhi\"}"))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/candidates?q=asha", recruiter)).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/candidates?skill=python", recruiter)).andExpect(jsonPath("$.content[0].fullName").value("Ravi Kumar"));
        mvc.perform(get("/api/candidates?stage=APPLIED", recruiter)).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/candidates?jobId=" + jobId + "&location=pune", recruiter)).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/candidates?sort=fullName,asc", recruiter)).andExpect(jsonPath("$.content[0].fullName").value("Asha Rao"));

        long noteId = idOf(mvc.perform(post("/api/candidates/" + ids[0] + "/notes", recruiter, "{\"content\":\"Great communicator\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.author.fullName").exists()).andReturn());
        mvc.perform(get("/api/candidates/" + ids[0] + "/notes", recruiter)).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(post("/api/candidates/" + ids[0] + "/notes", recruiter, "{\"content\":\"  \"}")).andExpect(status().isBadRequest());
        mvc.perform(delete("/api/notes/" + noteId, recruiter)).andExpect(status().isNoContent());
    }

    @Test
    void candidateCanBeEdited() throws Exception {
        long[] ids = candidateWithApplication(recruiter, "asha@example.com", publishedJob(recruiter, "Backend Engineer"));
        mvc.perform(put("/api/candidates/" + ids[0], recruiter,
                "{\"fullName\":\"Asha R. Rao\",\"email\":\"asha@example.com\",\"skills\":[\"Kotlin\"],\"experienceYears\":5,\"currentDesignation\":\"Senior Engineer\",\"previousCompany\":\"Beta Tech\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fullName").value("Asha R. Rao"))
                .andExpect(jsonPath("$.skills", contains("Kotlin")))
                .andExpect(jsonPath("$.currentDesignation").value("Senior Engineer"))
                .andExpect(jsonPath("$.previousCompany").value("Beta Tech"));
    }

    @Test
    void stageConfigurationAffectsThePipeline() throws Exception {
        createUser("admin@example.com", RoleName.ADMIN);
        String admin = login("admin@example.com");
        long jobId = publishedJob(recruiter, "Backend Engineer");
        long[] ids = candidateWithApplication(recruiter, "asha@example.com", jobId);

        mvc.perform(put("/api/stages/3", admin, "{\"name\":\"Shortlisted\",\"color\":\"#8b5cf6\",\"displayOrder\":3,\"active\":false}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/pipeline", recruiter)).andExpect(jsonPath("$.columns", hasSize(6)));
        mvc.perform(put("/api/applications/" + ids[1] + "/stage", recruiter, "{\"stage\":\"SHORTLISTED\"}")).andExpect(status().isBadRequest());
        mvc.perform(put("/api/stages/1", admin, "{\"name\":\"Applied\",\"color\":\"#64748b\",\"displayOrder\":1,\"active\":false}"))
                .andExpect(status().isBadRequest()); // mandatory stage
        mvc.perform(get("/api/admin/audit-logs", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", greaterThan(0)));
    }
}
