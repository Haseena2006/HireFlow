package com.hireflow.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hireflow.domain.AccountStatus;
import com.hireflow.domain.RoleName;
import com.hireflow.domain.User;
import com.hireflow.repository.RoleRepository;
import com.hireflow.repository.UserRepository;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Boots the full application against the PostgreSQL test database (Flyway migrations included).
 * Every test starts from empty business tables; reference data (roles, stages) comes from the migrations.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class IntegrationTestBase {

    static final String PASSWORD = "Password1";

    @Autowired protected MockMvc mvc;
    @Autowired protected JdbcTemplate jdbc;
    @Autowired protected UserRepository users;
    @Autowired protected RoleRepository roles;
    @Autowired protected PasswordEncoder encoder;
    @Autowired protected ObjectMapper objectMapper;

    @BeforeEach
    void cleanDatabase() {
        jdbc.execute("TRUNCATE audit_logs, notifications, candidate_notes, interview_feedback, interviews, resumes, "
                + "application_stage_history, applications, candidates, jobs, users RESTART IDENTITY CASCADE");
        jdbc.update("UPDATE recruitment_stages SET active = (code NOT IN ('INTERVIEW_SCHEDULED', 'INTERVIEW_COMPLETED', 'ON_HOLD')), "
                + "name = CASE code "
                + "WHEN 'APPLIED' THEN 'Applied' "
                + "WHEN 'SCREENING' THEN 'Screening' "
                + "WHEN 'SHORTLISTED' THEN 'Shortlisted' "
                + "WHEN 'INTERVIEW' THEN 'Interview' "
                + "WHEN 'SELECTED' THEN 'Selected' "
                + "WHEN 'REJECTED' THEN 'Rejected' "
                + "WHEN 'HIRED' THEN 'Hired' "
                + "ELSE initcap(replace(code, '_', ' ')) END");
    }

    protected User createUser(String email, RoleName role) {
        return createUser(email, role, true);
    }

    protected User createUser(String email, RoleName role, boolean enabled) {
        User u = new User();
        u.setFullName(role.name().substring(0, 1) + role.name().substring(1).toLowerCase() + " " + email.split("@")[0]);
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(PASSWORD));
        u.setRole(roles.findByName(role).orElseThrow());
        u.setEnabled(enabled);
        u.setStatus(enabled ? AccountStatus.APPROVED : AccountStatus.DISABLED);
        return users.saveAndFlush(u);
    }

    protected String login(String email) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/login", null, "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.token");
    }

    // ---------------------------------------------------------------- request helpers

    protected MockHttpServletRequestBuilder post(String url, String token, String json) {
        return withAuth(MockMvcRequestBuilders.post(url), token).contentType(MediaType.APPLICATION_JSON).content(json);
    }

    protected MockHttpServletRequestBuilder put(String url, String token, String json) {
        return withAuth(MockMvcRequestBuilders.put(url), token).contentType(MediaType.APPLICATION_JSON).content(json);
    }

    protected MockHttpServletRequestBuilder get(String url, String token) {
        return withAuth(MockMvcRequestBuilders.get(url), token);
    }

    protected MockHttpServletRequestBuilder delete(String url, String token) {
        return withAuth(MockMvcRequestBuilders.delete(url), token);
    }

    private MockHttpServletRequestBuilder withAuth(MockHttpServletRequestBuilder builder, String token) {
        return token == null ? builder : builder.header("Authorization", "Bearer " + token);
    }

    protected long idOf(MvcResult result) throws Exception {
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.id")).longValue();
    }

    // ---------------------------------------------------------------- domain helpers

    protected static String jobJson(String title) {
        return "{\"title\":\"" + title + "\",\"department\":\"Engineering\",\"location\":\"Pune\","
                + "\"workMode\":\"ONSITE\","
                + "\"employmentType\":\"FULL_TIME\","
                + "\"experienceLevel\":\"MID\","
                + "\"salaryMin\":800000,"
                + "\"salaryMax\":1500000,"
                + "\"salaryCurrency\":\"INR\",\"description\":\"Build great APIs\",\"requiredSkills\":[\"Java\",\"Spring\"],"
                + "\"responsibilities\":\"Own services\",\"requirements\":\"3+ years\"}";
    }

    protected static String candidateJson(String email, Long jobId) {
        return "{\"fullName\":\"Asha Rao\",\"email\":\"" + email + "\",\"phone\":\"+91 9876543210\",\"location\":\"Pune\","
                + "\"skills\":[\"Java\",\"SQL\"],\"experienceYears\":3.5,\"education\":\"B.Tech\","
                + "\"currentDesignation\":\"Software Engineer\",\"previousCompany\":\"Acme Corp\","
                + "\"githubUrl\":\"https://github.com/asha\""
                + (jobId == null ? "" : ",\"jobId\":" + jobId) + "}";
    }

    /** Creates and publishes a job through the API; returns its id. */
    protected long publishedJob(String recruiterToken, String title) throws Exception {
        long id = idOf(mvc.perform(post("/api/jobs", recruiterToken, jobJson(title))).andExpect(status().isCreated()).andReturn());
        mvc.perform(post("/api/jobs/" + id + "/publish", recruiterToken, "")).andExpect(status().isOk());
        return id;
    }

    /** Creates a candidate applied to the job; returns {candidateId, applicationId}. */
    protected long[] candidateWithApplication(String token, String email, long jobId) throws Exception {
        MvcResult res = mvc.perform(post("/api/candidates", token, candidateJson(email, jobId))).andExpect(status().isCreated()).andReturn();
        String body = res.getResponse().getContentAsString(StandardCharsets.UTF_8);
        return new long[]{idOf(res), ((Number) JsonPath.read(body, "$.applications[0].id")).longValue()};
    }
}
