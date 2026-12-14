
package com.hireflow.repository;

import com.hireflow.dto.ReportDtos.*;
import com.hireflow.dto.CommonDtos.StageRef;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ReportRepository {

    private final JdbcTemplate jdbc;

    // ---------------------------------------------------------
    // SUMMARY
    // ---------------------------------------------------------

    public RecruitmentSummary summary(
            LocalDate from,
            LocalDate to,
            Long jobId,
            Integer stageId,
            String department) {

        long totalJobs = countJobs(jobId, department, false);

        long activeJobs = countJobs(jobId, department, true);

        long totalCandidates =
                countCandidates(jobId, stageId, department);

        long totalApplications =
                countApplications(null, null, jobId, stageId, department);

        long newApplications =
                countApplications(from, to, jobId, stageId, department);

        long interviewsScheduled = jdbc.queryForObject(
                """
                SELECT count(*)
                FROM interviews
                WHERE status = 'SCHEDULED'
                  AND interview_date >= ?
                  AND interview_date < ?
                """,
                Long.class,
                startTimestamp(from),
                endTimestamp(to)
        );

        long selected =
                countByStage("SELECTED", jobId, stageId, department);

        long hired =
                countByStage("HIRED", jobId, stageId, department);

        long rejected =
                countByStage("REJECTED", jobId, stageId, department);

        BigDecimal avg =
                averageDaysToHire(jobId, stageId, department);

        double conversion = totalApplications == 0
                ? 0.0
                : round1(hired * 100.0 / totalApplications);

        return new RecruitmentSummary(
                totalJobs,
                activeJobs,
                totalCandidates,
                totalApplications,
                newApplications,
                interviewsScheduled,
                selected,
                hired,
                rejected,
                conversion,
                avg == null ? null : round1(avg.doubleValue())
        );
    }

    // ---------------------------------------------------------
    // APPLICATIONS
    // ---------------------------------------------------------

    public List<ApplicationReportRow> applications(
            LocalDate from,
            LocalDate to,
            Long jobId,
            Integer stageId,
            String department,
            int offset,
            int limit) {

        StringBuilder sql = new StringBuilder("""
                SELECT
                    a.id,
                    c.full_name AS candidate_name,
                    c.email AS candidate_email,
                    j.title AS job_title,
                    j.department AS department,
                    s.code AS stage_code,
                    s.name AS stage_name,
                    s.color AS stage_color,
                    a.applied_at AS applied_at,
                    extract(epoch FROM (now() - a.stage_entered_at))
                        / 86400.0 AS days_in_stage
                FROM applications a
                JOIN candidates c ON c.id = a.candidate_id
                JOIN jobs j ON j.id = a.job_id
                JOIN recruitment_stages s ON s.id = a.stage_id
                WHERE a.applied_at >= ?
                  AND a.applied_at < ?
                """);

        List<Object> params = new ArrayList<>();

        // Parameter 1: From date
        params.add(startTimestamp(from));

        // Parameter 2: Exclusive To date
        params.add(endTimestamp(to));

        // Parameters 3 onwards: Optional filters
        appendApplicationFilters(
                sql,
                params,
                jobId,
                stageId,
                department
        );

        // Pagination
        sql.append("""
                 ORDER BY a.applied_at DESC
                 LIMIT ? OFFSET ?
                """);

        params.add(limit);
        params.add(offset);

        return jdbc.query(
                sql.toString(),
                (rs, i) -> new ApplicationReportRow(
                        rs.getLong("id"),
                        rs.getString("candidate_name"),
                        rs.getString("candidate_email"),
                        rs.getString("job_title"),
                        rs.getString("department"),
                        new StageRef(
                                rs.getString("stage_code"),
                                rs.getString("stage_name"),
                                rs.getString("stage_color")
                        ),
                        rs.getDate("applied_at").toLocalDate(),
                        Math.max(
                                0,
                                Math.round(
                                        rs.getBigDecimal("days_in_stage") == null
                                                ? 0
                                                : rs.getBigDecimal("days_in_stage")
                                                        .doubleValue()
                                )
                        )
                ),
                params.toArray()
        );
    }

    public long applicationsCount(
            LocalDate from,
            LocalDate to,
            Long jobId,
            Integer stageId,
            String department) {

        StringBuilder sql = new StringBuilder("""
                SELECT count(*)
                FROM applications a
                JOIN jobs j ON j.id = a.job_id
                WHERE a.applied_at >= ?
                  AND a.applied_at < ?
                """);

        List<Object> params = new ArrayList<>();

        params.add(startTimestamp(from));
        params.add(endTimestamp(to));

        appendApplicationFilters(
                sql,
                params,
                jobId,
                stageId,
                department
        );

        return jdbc.queryForObject(
                sql.toString(),
                Long.class,
                params.toArray()
        );
    }

    // ---------------------------------------------------------
    // CANDIDATES
    // ---------------------------------------------------------

    public List<CandidateReportRow> candidates(
            LocalDate from,
            LocalDate to,
            Long jobId,
            Integer stageId,
            String department,
            int offset,
            int limit) {

        StringBuilder sql = new StringBuilder("""
                SELECT
                    c.id,
                    c.full_name,
                    c.email,
                    c.location,
                    c.experience_years,
                    c.skills,
                    count(DISTINCT a.id) AS application_count,
                    s.code AS stage_code,
                    s.name AS stage_name,
                    s.color AS stage_color
                FROM candidates c
                LEFT JOIN applications a
                    ON a.candidate_id = c.id
                LEFT JOIN jobs j
                    ON j.id = a.job_id
                LEFT JOIN recruitment_stages s
                    ON s.id = a.stage_id
                WHERE c.created_at >= ?
                  AND c.created_at < ?
                """);

        List<Object> params = new ArrayList<>();

        params.add(startTimestamp(from));
        params.add(endTimestamp(to));

        appendApplicationFilters(
                sql,
                params,
                jobId,
                stageId,
                department
        );

        sql.append("""
                 GROUP BY
                    c.id,
                    c.full_name,
                    c.email,
                    c.location,
                    c.experience_years,
                    c.skills,
                    s.code,
                    s.name,
                    s.color
                 ORDER BY application_count DESC, c.full_name
                 LIMIT ? OFFSET ?
                """);

        params.add(limit);
        params.add(offset);

        return jdbc.query(
                sql.toString(),
                (rs, i) -> {

                    String skillsRaw = rs.getString("skills");

                    List<String> skills =
                            skillsRaw == null || skillsRaw.isBlank()
                                    ? List.of()
                                    : parseSkills(skillsRaw);

                    return new CandidateReportRow(
                            rs.getLong("id"),
                            rs.getString("full_name"),
                            rs.getString("email"),
                            rs.getString("location"),
                            rs.getBigDecimal("experience_years") == null
                                    ? null
                                    : rs.getBigDecimal("experience_years")
                                            .doubleValue(),
                            skills,
                            rs.getLong("application_count"),
                            rs.getString("stage_code") == null
                                    ? null
                                    : new StageRef(
                                            rs.getString("stage_code"),
                                            rs.getString("stage_name"),
                                            rs.getString("stage_color")
                                    )
                    );
                },
                params.toArray()
        );
    }

    public long candidatesCount(
            LocalDate from,
            LocalDate to,
            Long jobId,
            Integer stageId,
            String department) {

        StringBuilder sql = new StringBuilder("""
                SELECT count(DISTINCT c.id)
                FROM candidates c
                LEFT JOIN applications a
                    ON a.candidate_id = c.id
                LEFT JOIN jobs j
                    ON j.id = a.job_id
                WHERE c.created_at >= ?
                  AND c.created_at < ?
                """);

        List<Object> params = new ArrayList<>();

        params.add(startTimestamp(from));
        params.add(endTimestamp(to));

        appendApplicationFilters(
                sql,
                params,
                jobId,
                stageId,
                department
        );

        return jdbc.queryForObject(
                sql.toString(),
                Long.class,
                params.toArray()
        );
    }

    // ---------------------------------------------------------
    // HIRING AND REJECTION
    // ---------------------------------------------------------

    public HiringRejectionStats hiringRejection(
            LocalDate from,
            LocalDate to,
            Long jobId,
            Integer stageId,
            String department) {

        long total =
                countApplications(null, null, jobId, stageId, department);

        long hired =
                countByStage("HIRED", jobId, stageId, department);

        long rejected =
                countByStage("REJECTED", jobId, stageId, department);

        double hiringRate = total == 0
                ? 0.0
                : round1(hired * 100.0 / total);

        double rejectionRate = total == 0
                ? 0.0
                : round1(rejected * 100.0 / total);

        List<StageCount> byStage =
                stageBreakdown(from, to, jobId, stageId, department);

        return new HiringRejectionStats(
                total,
                hired,
                rejected,
                hiringRate,
                rejectionRate,
                byStage
        );
    }

    // ---------------------------------------------------------
    // STAGE BREAKDOWN
    // ---------------------------------------------------------

    public List<StageCount> stageBreakdown(
            LocalDate from,
            LocalDate to,
            Long jobId,
            Integer stageId,
            String department) {

        StringBuilder sql = new StringBuilder("""
                SELECT
                    s.code,
                    s.name,
                    s.color,
                    count(a.id) AS cnt
                FROM recruitment_stages s
                LEFT JOIN applications a
                    ON a.stage_id = s.id
                   AND a.applied_at >= ?
                   AND a.applied_at < ?
                LEFT JOIN jobs j
                    ON j.id = a.job_id
                WHERE (
                    s.active
                    OR EXISTS (
                        SELECT 1
                        FROM applications x
                        WHERE x.stage_id = s.id
                    )
                )
                """);

        List<Object> params = new ArrayList<>();

        params.add(startTimestamp(from));
        params.add(endTimestamp(to));

        // Apply optional filters only once.
        appendApplicationFilters(
                sql,
                params,
                jobId,
                stageId,
                department
        );

        // The helper always adds trailing whitespace.
        sql.append("""
                 GROUP BY
                    s.id,
                    s.code,
                    s.name,
                    s.color,
                    s.display_order
                 ORDER BY s.display_order, s.id
                """);

        return jdbc.query(
                sql.toString(),
                (rs, i) -> new StageCount(
                        rs.getString("code"),
                        rs.getString("name"),
                        rs.getString("color"),
                        rs.getLong("cnt")
                ),
                params.toArray()
        );
    }

    // ---------------------------------------------------------
    // JOBS DROPDOWN
    // ---------------------------------------------------------

    public List<JobOption> jobs() {

        return jdbc.query(
                """
                SELECT id, title, department
                FROM jobs
                ORDER BY title
                """,
                (rs, i) -> new JobOption(
                        rs.getLong("id"),
                        rs.getString("title"),
                        rs.getString("department")
                )
        );
    }

    // ---------------------------------------------------------
    // DEPARTMENTS DROPDOWN
    // ---------------------------------------------------------

    public List<String> departments() {

        return jdbc.query(
                """
                SELECT DISTINCT department
                FROM jobs
                WHERE department IS NOT NULL
                ORDER BY department
                """,
                (rs, i) -> rs.getString("department")
        );
    }

    // ---------------------------------------------------------
    // DATE RANGE HELPERS
    // ---------------------------------------------------------

    private Timestamp startTimestamp(LocalDate date) {

        return Timestamp.valueOf(
                date.atStartOfDay()
        );
    }

    private Timestamp endTimestamp(LocalDate date) {

        return Timestamp.valueOf(
                date.plusDays(1).atStartOfDay()
        );
    }

    // ---------------------------------------------------------
    // APPLICATION FILTERS
    // ---------------------------------------------------------

    private void appendApplicationFilters(
            StringBuilder sql,
            List<Object> params,
            Long jobId,
            Integer stageId,
            String department) {

        if (jobId != null) {

            sql.append(" AND a.job_id = ? ");

            params.add(jobId);
        }

        if (stageId != null) {

            sql.append(" AND a.stage_id = ? ");

            params.add(stageId);
        }

        if (department != null && !department.isBlank()) {

            sql.append(" AND j.department = ? ");

            params.add(department.trim());
        }
    }

    // ---------------------------------------------------------
    // JOB COUNTS
    // ---------------------------------------------------------

    private long countJobs(
            Long jobId,
            String department,
            boolean activeOnly) {

        StringBuilder sql = new StringBuilder(
                "SELECT count(*) FROM jobs j WHERE 1=1 "
        );

        List<Object> params = new ArrayList<>();

        if (activeOnly) {

            sql.append(" AND j.status = 'PUBLISHED' ");
        }

        if (jobId != null) {

            sql.append(" AND j.id = ? ");

            params.add(jobId);
        }

        if (department != null && !department.isBlank()) {

            sql.append(" AND j.department = ? ");

            params.add(department.trim());
        }

        return jdbc.queryForObject(
                sql.toString(),
                Long.class,
                params.toArray()
        );
    }

    // ---------------------------------------------------------
    // CANDIDATE COUNT
    // ---------------------------------------------------------

    private long countCandidates(
            Long jobId,
            Integer stageId,
            String department) {

        StringBuilder sql = new StringBuilder("""
                SELECT count(DISTINCT c.id)
                FROM candidates c
                LEFT JOIN applications a
                    ON a.candidate_id = c.id
                LEFT JOIN jobs j
                    ON j.id = a.job_id
                WHERE 1=1
                """);

        List<Object> params = new ArrayList<>();

        appendApplicationFilters(
                sql,
                params,
                jobId,
                stageId,
                department
        );

        return jdbc.queryForObject(
                sql.toString(),
                Long.class,
                params.toArray()
        );
    }

    // ---------------------------------------------------------
    // APPLICATION COUNT
    // ---------------------------------------------------------

    private long countApplications(
            LocalDate from,
            LocalDate to,
            Long jobId,
            Integer stageId,
            String department) {

        StringBuilder sql = new StringBuilder("""
                SELECT count(*)
                FROM applications a
                JOIN jobs j ON j.id = a.job_id
                WHERE 1=1
                """);

        List<Object> params = new ArrayList<>();

        if (from != null && to != null) {

            sql.append("""
                     AND a.applied_at >= ?
                     AND a.applied_at < ?
                    """);

            params.add(startTimestamp(from));
            params.add(endTimestamp(to));
        }

        appendApplicationFilters(
                sql,
                params,
                jobId,
                stageId,
                department
        );

        return jdbc.queryForObject(
                sql.toString(),
                Long.class,
                params.toArray()
        );
    }

    // ---------------------------------------------------------
    // STAGE COUNTS
    // ---------------------------------------------------------

    private long countByStage(
            String stageCode,
            Long jobId,
            Integer stageId,
            String department) {

        StringBuilder sql = new StringBuilder("""
                SELECT count(*)
                FROM applications a
                JOIN recruitment_stages s
                    ON s.id = a.stage_id
                JOIN jobs j
                    ON j.id = a.job_id
                WHERE s.code = ?
                """);

        List<Object> params = new ArrayList<>();

        params.add(stageCode);

        appendApplicationFilters(
                sql,
                params,
                jobId,
                stageId,
                department
        );

        return jdbc.queryForObject(
                sql.toString(),
                Long.class,
                params.toArray()
        );
    }

    // ---------------------------------------------------------
    // AVERAGE DAYS TO HIRE
    // ---------------------------------------------------------

    private BigDecimal averageDaysToHire(
            Long jobId,
            Integer stageId,
            String department) {

        StringBuilder sql = new StringBuilder("""
                SELECT avg(
                    extract(epoch FROM (h.entered_at - a.applied_at))
                    / 86400.0
                )
                FROM application_stage_history h
                JOIN applications a
                    ON a.id = h.application_id
                JOIN recruitment_stages s
                    ON s.id = h.to_stage_id
                JOIN jobs j
                    ON j.id = a.job_id
                WHERE s.code = 'HIRED'
                """);

        List<Object> params = new ArrayList<>();

        appendApplicationFilters(
                sql,
                params,
                jobId,
                stageId,
                department
        );

        return jdbc.queryForObject(
                sql.toString(),
                BigDecimal.class,
                params.toArray()
        );
    }

    // ---------------------------------------------------------
    // ROUNDING
    // ---------------------------------------------------------

    private static double round1(double value) {

        return BigDecimal.valueOf(value)
                .setScale(1, RoundingMode.HALF_UP)
                .doubleValue();
    }

    // ---------------------------------------------------------
    // SKILLS JSON PARSER
    // ---------------------------------------------------------

    private List<String> parseSkills(String raw) {

        String trimmed = raw.trim();

        if (!trimmed.startsWith("[") || !trimmed.endsWith("]")) {

            return List.of(trimmed);
        }

        String inner = trimmed.substring(
                1,
                trimmed.length() - 1
        ).trim();

        if (inner.isEmpty()) {

            return List.of();
        }

        List<String> result = new ArrayList<>();

        boolean inQuote = false;

        StringBuilder current = new StringBuilder();

        for (char c : inner.toCharArray()) {

            if (c == '"') {

                inQuote = !inQuote;

            } else if (c == ',' && !inQuote) {

                result.add(
                        current.toString()
                                .trim()
                                .replaceAll("^\"|\"$", "")
                );

                current.setLength(0);

            } else {

                current.append(c);
            }
        }

        result.add(
                current.toString()
                        .trim()
                        .replaceAll("^\"|\"$", "")
        );

        return result;
    }
}
