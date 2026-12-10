#!/usr/bin/env python3
"""
Runs the exact SQL text blocks found in AnalyticsRepository.java against a seeded PostgreSQL database and
cross-checks the results with independently written queries.

Usage: python3 scripts/verify_analytics_sql.py [dsn]
       (default dsn: host=localhost dbname=hireflow_verify user=hireflow password=hireflow)
Requires: pip install psycopg2-binary
"""
import datetime as dt
import re
import sys
from pathlib import Path

import psycopg2

DSN = sys.argv[1] if len(sys.argv) > 1 else "host=localhost dbname=hireflow_verify user=hireflow password=hireflow"
SRC = Path(__file__).resolve().parent.parent / "backend/src/main/java/com/hireflow/repository/AnalyticsRepository.java"
blocks = re.findall(r'"""(.*?)"""', SRC.read_text(), re.S)
names = ["summary", "over_time", "by_stage", "by_job", "trends", "recommendation", "funnel", "job_performance"]
assert len(blocks) == len(names), f"expected {len(names)} SQL blocks, found {len(blocks)}"
sql = {n: b.replace("?", "%s") for n, b in zip(names, blocks)}

conn = psycopg2.connect(DSN)
cur = conn.cursor()
today = dt.date.today()
days = 90
since_date = today - dt.timedelta(days=days - 1)
since_ts = dt.datetime.combine(since_date, dt.time.min, tzinfo=dt.timezone.utc)
failures = []


def check(label, got, expected):
    ok = got == expected
    print(("PASS " if ok else "FAIL ") + f"{label}: got={got} expected={expected}")
    if not ok:
        failures.append(label)


def scalar(q, *a):
    cur.execute(q, a)
    return cur.fetchone()[0]


# --- summary
cur.execute(sql["summary"], (since_ts, today))
(total_jobs, active_jobs, total_cand, total_apps, new_apps, interviews_sched, selected, hired, rejected, avg_days) = cur.fetchone()
check("summary.totalJobs", total_jobs, scalar("select count(*) from jobs"))
check("summary.activeJobs", active_jobs, scalar("select count(*) from jobs where status='PUBLISHED'"))
check("summary.totalCandidates", total_cand, scalar("select count(*) from candidates"))
check("summary.totalApplications", total_apps, scalar("select count(*) from applications"))
check("summary.newApplications", new_apps, scalar("select count(*) from applications where applied_at >= %s", since_ts))
check("summary.interviewsScheduled", interviews_sched,
      scalar("select count(*) from interviews where status='SCHEDULED' and interview_date >= %s", today))
check("summary.hired", hired, scalar("select count(*) from applications where stage_id=(select id from recruitment_stages where code='HIRED')"))
check("summary.selected", selected, scalar("select count(*) from applications where stage_id=(select id from recruitment_stages where code='SELECTED')"))
check("summary.rejected", rejected, scalar("select count(*) from applications where stage_id=(select id from recruitment_stages where code='REJECTED')"))
cur.execute("""select a.applied_at, h.entered_at from application_stage_history h join applications a on a.id=h.application_id
               where h.to_stage_id=(select id from recruitment_stages where code='HIRED')""")
pairs = cur.fetchall()
manual_avg = sum((e - a).total_seconds() for a, e in pairs) / len(pairs) / 86400 if pairs else None
check("summary.avgTimeToHire(days, 3dp)", round(float(avg_days), 3) if avg_days is not None else None,
      round(manual_avg, 3) if manual_avg is not None else None)

# --- applications over time
cur.execute(sql["over_time"], (since_date, today, "UTC"))
rows = cur.fetchall()
check("overTime.days", len(rows), days)
check("overTime.sum == new applications", sum(r[1] for r in rows), new_apps)
check("overTime.contiguous", all((rows[i + 1][0] - rows[i][0]).days == 1 for i in range(len(rows) - 1)), True)

# --- by stage / by job
cur.execute(sql["by_stage"]); rows = cur.fetchall()
check("byStage.sum == total applications", sum(r[3] for r in rows), total_apps)
cur.execute(sql["by_job"]); rows = cur.fetchall()
check("byJob.sorted desc", [r[2] for r in rows] == sorted((r[2] for r in rows), reverse=True), True)
check("byJob.top == max per job", rows[0][2], scalar("select max(c) from (select count(*) c from applications group by job_id) x"))

# --- trends
cur.execute(sql["trends"], (today, today, "UTC", "UTC")); rows = cur.fetchall()
check("trends.12 months", len(rows), 12)
check("trends.total hires == hired history", sum(r[2] for r in rows), scalar(
    "select count(*) from application_stage_history where to_stage_id=(select id from recruitment_stages where code='HIRED') "
    "and entered_at >= date_trunc('month', now()) - interval '11 months'"))
check("trends.total applications", sum(r[1] for r in rows), scalar(
    "select count(*) from applications where applied_at >= date_trunc('month', now()) - interval '11 months'"))

# --- recommendation ordering + funnel
cur.execute(sql["recommendation"]); rows = cur.fetchall()
order = ["STRONG_YES", "YES", "MAYBE", "NO"]
check("recommendation.ordered", [r[0] for r in rows] == sorted((r[0] for r in rows), key=order.index), True)
check("recommendation.sum == feedback rows", sum(r[1] for r in rows), scalar("select count(*) from interview_feedback"))
cur.execute(sql["funnel"]); rows = cur.fetchall()
counts = [r[3] for r in rows]
check("funnel.monotonic non-increasing", counts == sorted(counts, reverse=True), True)
check("funnel.first == all applications with history", counts[0], scalar("select count(distinct application_id) from application_stage_history"))
check("funnel.last(HIRED) == hired", counts[-1], hired)

# --- job performance
cur.execute(sql["job_performance"]); rows = cur.fetchall()
check("jobPerformance.hired total <= hired", sum(r[5] for r in rows) <= hired, True)
check("jobPerformance.apps for job1", next(r[3] for r in rows if r[0] == 1), scalar("select count(*) from applications where job_id=1"))
check("jobPerformance.interviews for job1", next(r[4] for r in rows if r[0] == 1), scalar(
    "select count(*) from interviews i join applications a on a.id=i.application_id where a.job_id=1"))

print("\nALL PASSED" if not failures else f"\n{len(failures)} FAILED: {failures}")
sys.exit(1 if failures else 0)
