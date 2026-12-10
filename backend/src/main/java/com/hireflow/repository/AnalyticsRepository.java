package com.hireflow.repository;

import com.hireflow.dto.AnalyticsDtos.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Read-only analytics queries. Every figure is computed by PostgreSQL from live data; nothing is cached,
 * hard-coded or randomised.
 */
@Repository
@RequiredArgsConstructor
public class AnalyticsRepository {

    private final JdbcTemplate jdbc;

    public Summary summary(Instant sinceInstant, LocalDate today) {
        Timestamp since = Timestamp.from(sinceInstant);
        String sql = """
                SELECT
                  (SELECT count(*) FROM jobs) AS total_jobs,
                  (SELECT count(*) FROM jobs WHERE status = 'PUBLISHED') AS active_jobs,
                  (SELECT count(*) FROM candidates) AS total_candidates,
                  (SELECT count(*) FROM applications) AS total_applications,
                  (SELECT count(*) FROM applications WHERE applied_at >= ?) AS new_applications,
                  (SELECT count(*) FROM interviews WHERE status = 'SCHEDULED' AND interview_date >= ?) AS interviews_scheduled,
                  (SELECT count(*) FROM applications a JOIN recruitment_stages s ON s.id = a.stage_id WHERE s.code = 'SELECTED') AS selected,
                  (SELECT count(*) FROM applications a JOIN recruitment_stages s ON s.id = a.stage_id WHERE s.code = 'HIRED') AS hired,
                  (SELECT count(*) FROM applications a JOIN recruitment_stages s ON s.id = a.stage_id WHERE s.code = 'REJECTED') AS rejected,
                  (SELECT avg(extract(epoch FROM (h.entered_at - a.applied_at)) / 86400.0)
                     FROM application_stage_history h
                     JOIN applications a ON a.id = h.application_id
                     JOIN recruitment_stages s ON s.id = h.to_stage_id
                    WHERE s.code = 'HIRED') AS avg_days_to_hire
                """;
        return jdbc.queryForObject(sql, (rs, i) -> {
            long totalApplications = rs.getLong("total_applications");
            long hired = rs.getLong("hired");
            double conversion = totalApplications == 0 ? 0.0 : round1(hired * 100.0 / totalApplications);
            BigDecimal avg = rs.getBigDecimal("avg_days_to_hire");
            return new Summary(rs.getLong("total_jobs"), rs.getLong("active_jobs"), rs.getLong("total_candidates"),
                    totalApplications, rs.getLong("new_applications"), rs.getLong("interviews_scheduled"),
                    rs.getLong("selected"), hired, rs.getLong("rejected"), conversion,
                    avg == null ? null : round1(avg.doubleValue()));
        }, since, Date.valueOf(today));
    }

    public List<DailyCount> applicationsOverTime(LocalDate from, LocalDate to, String zone) {
        String sql = """
                SELECT d::date AS day, count(a.id) AS cnt
                  FROM generate_series(?::date, ?::date, interval '1 day') AS d
                  LEFT JOIN applications a ON (a.applied_at AT TIME ZONE ?::text)::date = d::date
                 GROUP BY d ORDER BY d
                """;
        return jdbc.query(sql, (rs, i) -> new DailyCount(rs.getDate("day").toLocalDate(), rs.getLong("cnt")),
                Date.valueOf(from), Date.valueOf(to), zone);
    }

    public List<StageCount> candidatesByStage() {
        String sql = """
                SELECT s.code, s.name, s.color, count(a.id) AS cnt
                  FROM recruitment_stages s
                  LEFT JOIN applications a ON a.stage_id = s.id
                 WHERE s.active OR EXISTS (SELECT 1 FROM applications x WHERE x.stage_id = s.id)
                 GROUP BY s.id, s.code, s.name, s.color, s.display_order
                 ORDER BY s.display_order, s.id
                """;
        return jdbc.query(sql, (rs, i) -> new StageCount(rs.getString("code"), rs.getString("name"),
                rs.getString("color"), rs.getLong("cnt")));
    }

    public List<JobCount> applicationsByJob() {
        String sql = """
                SELECT j.id, j.title, count(a.id) AS cnt
                  FROM jobs j JOIN applications a ON a.job_id = j.id
                 GROUP BY j.id, j.title
                 ORDER BY cnt DESC, j.title
                 LIMIT 10
                """;
        return jdbc.query(sql, (rs, i) -> new JobCount(rs.getLong("id"), rs.getString("title"), rs.getLong("cnt")));
    }

    public List<MonthlyTrend> hiringTrends(LocalDate today, String zone) {
        String sql = """
                WITH months AS (
                  SELECT generate_series(date_trunc('month', ?::timestamp) - interval '11 months',
                                         date_trunc('month', ?::timestamp), interval '1 month') AS m)
                SELECT to_char(m.m, 'YYYY-MM') AS month,
                       (SELECT count(*) FROM applications a
                         WHERE date_trunc('month', a.applied_at AT TIME ZONE ?::text) = m.m) AS applications,
                       (SELECT count(*) FROM application_stage_history h
                          JOIN recruitment_stages s ON s.id = h.to_stage_id
                         WHERE s.code = 'HIRED'
                           AND date_trunc('month', h.entered_at AT TIME ZONE ?::text) = m.m) AS hires
                  FROM months m ORDER BY m.m
                """;
        return jdbc.query(sql, (rs, i) -> new MonthlyTrend(rs.getString("month"), rs.getLong("applications"),
                rs.getLong("hires")), Date.valueOf(today), Date.valueOf(today), zone, zone);
    }

    public List<StatusCount> interviewsByStatus() {
        return jdbc.query("SELECT status, count(*) AS cnt FROM interviews GROUP BY status ORDER BY status",
                (rs, i) -> new StatusCount(rs.getString("status"), rs.getLong("cnt")));
    }

    public List<StatusCount> jobsByStatus() {
        return jdbc.query("SELECT status, count(*) AS cnt FROM jobs GROUP BY status ORDER BY status",
                (rs, i) -> new StatusCount(rs.getString("status"), rs.getLong("cnt")));
    }

    public List<RecommendationCount> feedbackByRecommendation() {
        return jdbc.query("""
                SELECT recommendation, count(*) AS cnt FROM interview_feedback
                 GROUP BY recommendation
                 ORDER BY array_position(ARRAY['STRONG_YES','YES','MAYBE','NO']::text[], recommendation::text)
                """, (rs, i) -> new RecommendationCount(rs.getString("recommendation"), rs.getLong("cnt")));
    }

    /** Mean overall rating across all submitted feedback, or null when there is none. */
    public Double averageRating() {
        BigDecimal avg = jdbc.queryForObject(
                "SELECT round(avg(overall_rating)::numeric, 2) FROM interview_feedback", BigDecimal.class);
        return avg == null ? null : avg.doubleValue();
    }

    /** Number of applications that reached each stage or any later (non-rejected) stage. */
    public List<StageCount> funnel() {
        String sql = """
                WITH reached AS (
                  SELECT h.application_id,
                         max(CASE s.code WHEN 'APPLIED' THEN 1 WHEN 'SCREENING' THEN 2 WHEN 'SHORTLISTED' THEN 3
                                         WHEN 'INTERVIEW' THEN 4 WHEN 'SELECTED' THEN 5 WHEN 'HIRED' THEN 6 ELSE 0 END) AS rnk
                    FROM application_stage_history h
                    JOIN recruitment_stages s ON s.id = h.to_stage_id
                   GROUP BY h.application_id)
                SELECT s.code, s.name, s.color,
                       (SELECT count(*) FROM reached r WHERE r.rnk >= f.rnk) AS cnt
                  FROM (VALUES ('APPLIED', 1), ('SCREENING', 2), ('SHORTLISTED', 3),
                               ('INTERVIEW', 4), ('SELECTED', 5), ('HIRED', 6)) AS f(code, rnk)
                  JOIN recruitment_stages s ON s.code = f.code
                 ORDER BY f.rnk
                """;
        return jdbc.query(sql, (rs, i) -> new StageCount(rs.getString("code"), rs.getString("name"),
                rs.getString("color"), rs.getLong("cnt")));
    }

    public List<JobPerformance> jobPerformance() {
        String sql = """
                SELECT j.id, j.title, j.status,
                       count(a.id) AS applications,
                       (SELECT count(*) FROM interviews i JOIN applications a2 ON a2.id = i.application_id
                         WHERE a2.job_id = j.id) AS interviews,
                       count(a.id) FILTER (WHERE s.code = 'HIRED') AS hired,
                       (SELECT avg(extract(epoch FROM (h.entered_at - a3.applied_at)) / 86400.0)
                          FROM application_stage_history h
                          JOIN applications a3 ON a3.id = h.application_id
                          JOIN recruitment_stages hs ON hs.id = h.to_stage_id
                         WHERE a3.job_id = j.id AND hs.code = 'HIRED') AS avg_days
                  FROM jobs j
                  LEFT JOIN applications a ON a.job_id = j.id
                  LEFT JOIN recruitment_stages s ON s.id = a.stage_id
                 GROUP BY j.id, j.title, j.status
                 ORDER BY applications DESC, j.title
                 LIMIT 10
                """;
        return jdbc.query(sql, (rs, i) -> {
            long applications = rs.getLong("applications");
            long hired = rs.getLong("hired");
            BigDecimal avg = rs.getBigDecimal("avg_days");
            return new JobPerformance(rs.getLong("id"), rs.getString("title"), rs.getString("status"), applications,
                    rs.getLong("interviews"), hired, applications == 0 ? 0.0 : round1(hired * 100.0 / applications),
                    avg == null ? null : round1(avg.doubleValue()));
        });
    }

    private static double round1(double v) {
        return BigDecimal.valueOf(v).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }
}
