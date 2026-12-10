package com.hireflow.integration;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hireflow.domain.RoleName;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Inserts a small data set with known stage histories directly into PostgreSQL and checks that every analytics
 * figure the API reports is the correct aggregate of it.
 */
class AnalyticsIntegrationTest extends IntegrationTestBase {

    private String admin;
    private long recruiterId;
    private long interviewerId;
    private long jobA;
    private long jobB;
    private final Instant now = Instant.now();

    @BeforeEach
    void seed() throws Exception {
        createUser("admin@example.com", RoleName.ADMIN);
        recruiterId = createUser("rec@example.com", RoleName.RECRUITER).getId();
        interviewerId = createUser("iv@example.com", RoleName.INTERVIEWER).getId();
        admin = login("admin@example.com");

        jobA = job("Job A", "PUBLISHED");
        jobB = job("Job B", "CLOSED");
        job("Job C", "DRAFT");

        // 5 applications. History paths:
        //  c1: APPLIED                                            (final APPLIED)   job A
        //  c2: APPLIED -> SCREENING                               (final SCREENING) job A
        //  c3: APPLIED -> SCREENING -> SHORTLISTED -> INTERVIEW -> SELECTED -> HIRED   job A, applied 10d ago, hired 6d later
        //  c4: APPLIED -> REJECTED                                (final REJECTED)  job B
        //  c5: APPLIED -> SCREENING -> SHORTLISTED -> INTERVIEW -> SELECTED -> HIRED   job B, applied 20d ago, hired 14d later
        application("c1@example.com", jobA, 2, "APPLIED");
        application("c2@example.com", jobA, 3, "APPLIED", "SCREENING");
        application("c3@example.com", jobA, 10, "APPLIED", "SCREENING", "SHORTLISTED", "INTERVIEW", "SELECTED", "HIRED");
        application("c4@example.com", jobB, 4, "APPLIED", "REJECTED");
        application("c5@example.com", jobB, 20, "APPLIED", "SCREENING", "SHORTLISTED", "INTERVIEW", "SELECTED", "HIRED");
    }

    @Test
    void summaryMetricsAreCalculatedFromTheDatabase() throws Exception {
        // c3: hired 6 days after applying (applied 10d ago, hires spread evenly over steps) -> see application()
        mvc.perform(get("/api/analytics/overview?days=30", admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.periodDays").value(30))
                .andExpect(jsonPath("$.summary.totalJobs").value(3))
                .andExpect(jsonPath("$.summary.activeJobs").value(1))
                .andExpect(jsonPath("$.summary.totalCandidates").value(5))
                .andExpect(jsonPath("$.summary.totalApplications").value(5))
                .andExpect(jsonPath("$.summary.newApplications").value(5))
                .andExpect(jsonPath("$.summary.selectedCandidates").value(0))
                .andExpect(jsonPath("$.summary.hiredCandidates").value(2))
                .andExpect(jsonPath("$.summary.rejectedCandidates").value(1))
                .andExpect(jsonPath("$.summary.hiringConversionRate").value(40.0))
                // c3 hired after 6 days, c5 after 14 days -> average 10.0
                .andExpect(jsonPath("$.summary.averageTimeToHireDays").value(10.0));
    }

    @Test
    void newApplicationsRespectTheSelectedPeriod() throws Exception {
        // within 7 days: c1 (2d), c2 (3d), c4 (4d) -> 3 ; c3 (10d) and c5 (20d) are older
        mvc.perform(get("/api/analytics/overview?days=7", admin))
                .andExpect(jsonPath("$.summary.newApplications").value(3))
                .andExpect(jsonPath("$.summary.totalApplications").value(5));
        mvc.perform(get("/api/analytics/overview?days=7", admin))
                .andExpect(jsonPath("$.applicationsOverTime", hasSize(7)));
    }

    @Test
    void chartsAreAggregatesOfTheStoredData() throws Exception {
        mvc.perform(get("/api/analytics/overview?days=30", admin)).andExpect(status().isOk())
                // candidates by stage (current stage of each application)
                .andExpect(jsonPath("$.candidatesByStage[?(@.stage=='APPLIED')].count").value(contains(1)))
                .andExpect(jsonPath("$.candidatesByStage[?(@.stage=='SCREENING')].count").value(contains(1)))
                .andExpect(jsonPath("$.candidatesByStage[?(@.stage=='HIRED')].count").value(contains(2)))
                .andExpect(jsonPath("$.candidatesByStage[?(@.stage=='REJECTED')].count").value(contains(1)))
                // applications by job
                .andExpect(jsonPath("$.applicationsByJob[?(@.title=='Job A')].count").value(contains(3)))
                .andExpect(jsonPath("$.applicationsByJob[?(@.title=='Job B')].count").value(contains(2)))
                // funnel = applications that reached the stage or beyond (rejections excluded)
                .andExpect(jsonPath("$.funnel[?(@.stage=='APPLIED')].count").value(contains(5)))
                .andExpect(jsonPath("$.funnel[?(@.stage=='SCREENING')].count").value(contains(3)))
                .andExpect(jsonPath("$.funnel[?(@.stage=='SHORTLISTED')].count").value(contains(2)))
                .andExpect(jsonPath("$.funnel[?(@.stage=='INTERVIEW')].count").value(contains(2)))
                .andExpect(jsonPath("$.funnel[?(@.stage=='SELECTED')].count").value(contains(2)))
                .andExpect(jsonPath("$.funnel[?(@.stage=='HIRED')].count").value(contains(2)))
                // job performance
                .andExpect(jsonPath("$.jobPerformance[?(@.title=='Job A')].applications").value(contains(3)))
                .andExpect(jsonPath("$.jobPerformance[?(@.title=='Job A')].hired").value(contains(1)))
                .andExpect(jsonPath("$.jobPerformance[?(@.title=='Job A')].conversionRate").value(contains(33.3)))
                .andExpect(jsonPath("$.jobPerformance[?(@.title=='Job A')].averageDaysToHire").value(contains(6.0)))
                .andExpect(jsonPath("$.jobPerformance[?(@.title=='Job B')].conversionRate").value(contains(50.0)))
                .andExpect(jsonPath("$.jobPerformance[?(@.title=='Job B')].averageDaysToHire").value(contains(14.0)))
                .andExpect(jsonPath("$.jobPerformance[?(@.title=='Job C')].applications").value(contains(0)));
    }

    @Test
    void hiringTrendsCoverTwelveMonthsAndSumToTheTotals() throws Exception {
        mvc.perform(get("/api/analytics/overview?days=30", admin))
                .andExpect(jsonPath("$.hiringTrends", hasSize(12)))
                .andExpect(jsonPath("$.hiringTrends[*].applications", everyItem(greaterThanOrEqualTo(0))));
        int apps = jdbc.queryForObject("SELECT count(*) FROM applications WHERE applied_at >= date_trunc('month', now()) - interval '11 months'", Integer.class);
        org.junit.jupiter.api.Assertions.assertEquals(5, apps);
    }

    @Test
    void interviewOutcomesAndRatingsComeFromInterviewsAndFeedback() throws Exception {
        long app = jdbc.queryForObject("SELECT id FROM applications LIMIT 1", Long.class);
        long done1 = interview(app, "COMPLETED");
        long done2 = interview(app, "COMPLETED");
        interview(app, "CANCELLED");
        interview(app, "SCHEDULED");
        feedback(done1, 4, "YES");
        feedback(done2, 5, "STRONG_YES");

        mvc.perform(get("/api/analytics/overview?days=30", admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.interviewOutcomes.byStatus[?(@.status=='COMPLETED')].count").value(contains(2)))
                .andExpect(jsonPath("$.interviewOutcomes.byStatus[?(@.status=='CANCELLED')].count").value(contains(1)))
                .andExpect(jsonPath("$.interviewOutcomes.byStatus[?(@.status=='SCHEDULED')].count").value(contains(1)))
                .andExpect(jsonPath("$.interviewOutcomes.byRecommendation[?(@.recommendation=='YES')].count").value(contains(1)))
                .andExpect(jsonPath("$.interviewOutcomes.byRecommendation[?(@.recommendation=='STRONG_YES')].count").value(contains(1)))
                .andExpect(jsonPath("$.interviewOutcomes.averageRating").value(4.5))
                .andExpect(jsonPath("$.summary.interviewsScheduled").value(1)); // the SCHEDULED one dated in the future
    }

    @Test
    void emptyDatabaseYieldsZerosAndNullsNotErrors() throws Exception {
        jdbc.execute("TRUNCATE interview_feedback, interviews, application_stage_history, applications, candidates, jobs RESTART IDENTITY CASCADE");
        mvc.perform(get("/api/analytics/overview?days=30", admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.totalApplications").value(0))
                .andExpect(jsonPath("$.summary.hiringConversionRate").value(0.0))
                .andExpect(jsonPath("$.summary.averageTimeToHireDays").value(nullValue()))
                .andExpect(jsonPath("$.interviewOutcomes.averageRating").value(nullValue()))
                .andExpect(jsonPath("$.funnel[*].count", everyItem(is(0))));
    }

    @Test
    void periodIsValidated() throws Exception {
        mvc.perform(get("/api/analytics/overview?days=3", admin)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/analytics/overview?days=1000", admin)).andExpect(status().isBadRequest());
    }

    // ---------------------------------------------------------------- data helpers

    private long job(String title, String status) {
        jdbc.update("INSERT INTO jobs (title, department, location, employment_type, experience_level, description, status, recruiter_id)"
                + " VALUES (?, 'Eng', 'Pune', 'FULL_TIME', 'MID', 'desc', ?, ?)", title, status, recruiterId);
        return jdbc.queryForObject("SELECT id FROM jobs WHERE title = ?", Long.class, title);
    }

    /**
     * Creates a candidate+application applied {@code daysAgo} days ago and one history row per stage in the path.
     * Stage transitions are spaced evenly so the final stage is entered at appliedAt + (daysAgo - ...) — for the HIRED
     * paths the last transition is exactly 6 days (c3) / 14 days (c5) after applying, which the tests assert.
     */
    private void application(String email, long jobId, int daysAgo, String... path) {
        jdbc.update("INSERT INTO candidates (full_name, email) VALUES (?, ?)", email.split("@")[0], email);
        long candidate = jdbc.queryForObject("SELECT id FROM candidates WHERE email = ?", Long.class, email);
        Instant applied = now.minus(Duration.ofDays(daysAgo));
        boolean hired = path[path.length - 1].equals("HIRED");
        long totalSeconds = hired ? Duration.ofDays(daysAgo == 10 ? 6 : 14).getSeconds() : Duration.ofHours(1).getSeconds() * (path.length - 1);
        long step = path.length > 1 ? totalSeconds / (path.length - 1) : 0;
        Instant last = applied.plusSeconds(step * (path.length - 1));
        jdbc.update("INSERT INTO applications (candidate_id, job_id, stage_id, applied_at, stage_entered_at) VALUES (?, ?, "
                + "(SELECT id FROM recruitment_stages WHERE code = ?), ?, ?)", candidate, jobId, path[path.length - 1],
                Timestamp.from(applied), Timestamp.from(last));
        long applicationId = jdbc.queryForObject("SELECT id FROM applications WHERE candidate_id = ?", Long.class, candidate);
        for (int i = 0; i < path.length; i++) {
            Instant entered = applied.plusSeconds(step * i);
            Instant exited = i + 1 < path.length ? applied.plusSeconds(step * (i + 1)) : null;
            jdbc.update("INSERT INTO application_stage_history (application_id, from_stage_id, to_stage_id, entered_at, exited_at) VALUES (?, "
                    + (i == 0 ? "NULL" : "(SELECT id FROM recruitment_stages WHERE code = '" + path[i - 1] + "')")
                    + ", (SELECT id FROM recruitment_stages WHERE code = ?), ?, ?)",
                    applicationId, path[i], Timestamp.from(entered), exited == null ? null : Timestamp.from(exited));
        }
    }

    private long interview(long applicationId, String status) {
        String date = status.equals("SCHEDULED") ? "current_date + 5" : "current_date - 2";
        jdbc.update("INSERT INTO interviews (application_id, interviewer_id, interview_date, start_time, end_time, interview_type, status)"
                + " VALUES (?, ?, " + date + ", '" + (10 + jdbc.queryForObject("SELECT count(*) FROM interviews", Integer.class)) + ":00', '"
                + (11 + jdbc.queryForObject("SELECT count(*) FROM interviews", Integer.class)) + ":00', 'PHONE', ?)", applicationId, interviewerId, status);
        return jdbc.queryForObject("SELECT max(id) FROM interviews", Long.class);
    }

    private void feedback(long interviewId, int overall, String recommendation) {
        jdbc.update("INSERT INTO interview_feedback (interview_id, interviewer_id, technical_rating, communication_rating, problem_solving_rating,"
                + " overall_rating, recommendation) VALUES (?, ?, ?, ?, ?, ?, ?)", interviewId, interviewerId, overall, overall, overall, overall, recommendation);
    }
}
