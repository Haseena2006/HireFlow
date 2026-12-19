package com.hireflow.integration;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hireflow.domain.RoleName;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Verifies authorization is enforced by the backend, independent of what the UI shows. */
class RolePermissionsIntegrationTest extends IntegrationTestBase {

    private String admin;
    private String recruiter;
    private String recruiter2;
    private String interviewer;

    @BeforeEach
    void users() throws Exception {
        createUser("admin@example.com", RoleName.ADMIN);
        createUser("rec1@example.com", RoleName.RECRUITER);
        createUser("rec2@example.com", RoleName.RECRUITER);
        createUser("int@example.com", RoleName.INTERVIEWER);
        admin = login("admin@example.com");
        recruiter = login("rec1@example.com");
        recruiter2 = login("rec2@example.com");
        interviewer = login("int@example.com");
    }

    @Test
    void userManagementAndStageConfigurationAreAdminOnly() throws Exception {
        mvc.perform(get("/api/users", admin)).andExpect(status().isOk());
        mvc.perform(get("/api/admin/overview", admin)).andExpect(status().isOk());
        mvc.perform(get("/api/admin/audit-logs", admin)).andExpect(status().isOk());
        mvc.perform(get("/api/users", recruiter)).andExpect(status().isForbidden());
        mvc.perform(get("/api/users", interviewer)).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/overview", recruiter)).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/overview", interviewer)).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/audit-logs", recruiter)).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/audit-logs", interviewer)).andExpect(status().isForbidden());
        mvc.perform(post("/api/users/1/approve", recruiter, "")).andExpect(status().isForbidden());
        mvc.perform(post("/api/users/1/reject", interviewer, "")).andExpect(status().isForbidden());
        mvc.perform(post("/api/users/1/disable", recruiter, "")).andExpect(status().isForbidden());
        mvc.perform(post("/api/users", recruiter, "{\"fullName\":\"X\",\"email\":\"x@example.com\",\"password\":\"Password1\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/stages/2", recruiter, "{\"name\":\"X\",\"color\":\"#112233\",\"displayOrder\":2,\"active\":true}"))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/stages/2", admin, "{\"name\":\"Phone Screen\",\"color\":\"#112233\",\"displayOrder\":2,\"active\":true}"))
                .andExpect(status().isOk());
    }

    @Test
    void interviewersCannotReachRecruitingDataOrAnalytics() throws Exception {
        for (String url : new String[]{"/api/jobs", "/api/candidates", "/api/pipeline", "/api/applications",
                "/api/analytics/overview", "/api/users/lookup", "/api/jobs/options"}) {
            mvc.perform(get(url, interviewer)).andExpect(status().isForbidden());
        }
        mvc.perform(post("/api/jobs", interviewer, jobJson("Hack"))).andExpect(status().isForbidden());
        mvc.perform(post("/api/candidates", interviewer, candidateJson("c@example.com", null))).andExpect(status().isForbidden());
    }

    @Test
    void staffCanReachRecruitingDataAndAnalytics() throws Exception {
        for (String token : new String[]{admin, recruiter}) {
            mvc.perform(get("/api/jobs", token)).andExpect(status().isOk());
            mvc.perform(get("/api/candidates", token)).andExpect(status().isOk());
            mvc.perform(get("/api/pipeline", token)).andExpect(status().isOk());
            mvc.perform(get("/api/analytics/overview", token)).andExpect(status().isOk());
        }
    }

    @Test
    void feedbackAndSchedulingAreRestrictedToTheRightRoles() throws Exception {
        String feedback = "{\"technicalRating\":4,\"communicationRating\":4,\"problemSolvingRating\":4,\"overallRating\":4,\"recommendation\":\"YES\"}";
        mvc.perform(post("/api/interviews/1/feedback", recruiter, feedback)).andExpect(status().isForbidden());
        mvc.perform(post("/api/interviews/1/feedback", admin, feedback)).andExpect(status().isForbidden());
        mvc.perform(post("/api/interviews", interviewer,
                "{\"applicationId\":1,\"interviewerId\":1,\"interviewDate\":\"2030-01-01\",\"startTime\":\"10:00\",\"endTime\":\"11:00\",\"type\":\"PHONE\",\"roundType\":\"TECHNICAL_ROUND_1\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void recruitersCanOnlyModifyTheirOwnJobsWhileAdminsCanModifyAny() throws Exception {
        long jobId = idOf(mvc.perform(post("/api/jobs", recruiter, jobJson("Owned Job"))).andExpect(status().isCreated()).andReturn());

        mvc.perform(put("/api/jobs/" + jobId, recruiter2, jobJson("Hijacked"))).andExpect(status().isForbidden());
        mvc.perform(post("/api/jobs/" + jobId + "/publish", recruiter2, "")).andExpect(status().isForbidden());
        mvc.perform(delete("/api/jobs/" + jobId, recruiter2)).andExpect(status().isForbidden());

        mvc.perform(post("/api/jobs/" + jobId + "/publish", admin, "")).andExpect(status().isOk());
        mvc.perform(put("/api/jobs/" + jobId, recruiter, jobJson("Renamed By Owner"))).andExpect(status().isOk());
    }

    @Test
    void anAdminCannotDemoteOrDisableThemselves() throws Exception {
        long adminId = jdbc.queryForObject("SELECT id FROM users WHERE email = 'admin@example.com'", Long.class);
        mvc.perform(put("/api/users/" + adminId, admin, "{\"fullName\":\"Admin\",\"role\":\"RECRUITER\",\"enabled\":true}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/users/" + adminId, admin, "{\"fullName\":\"Admin\",\"role\":\"ADMIN\",\"enabled\":false}"))
                .andExpect(status().isBadRequest());
    }
}
