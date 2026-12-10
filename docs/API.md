# HireFlow REST API

Base URL: `http://localhost:8080/api` · All endpoints except `/auth/register`, `/auth/login` and `/actuator/health` require
`Authorization: Bearer <JWT>`. JSON everywhere unless noted. Instants are ISO‑8601 UTC (`2026-12-05T10:00:00Z`),
dates `YYYY-MM-DD`, times `HH:mm:ss` (`HH:mm` is also accepted on input). Pages are 0‑based.

## Conventions

**Page response**
```json
{ "content": [], "page": 0, "size": 10, "totalElements": 42, "totalPages": 5 }
```
Query params for every paged list: `page` (default 0), `size` (default 10, max 100), `sort=field,asc|desc`
(only whitelisted fields per endpoint, otherwise 400).

**Error response** (all errors)
```json
{ "timestamp": "...", "status": 400, "error": "Bad Request", "message": "Validation failed",
  "path": "/api/jobs", "fieldErrors": { "title": "must not be blank" } }
```
`fieldErrors` is only present for validation errors. Status codes: 400 validation, 401 unauthenticated / bad credentials,
403 forbidden (wrong role / not your resource / account pending), 404 not found, 409 conflict (duplicate email, duplicate
application, interviewer schedule conflict, invalid state), 413 file too large, 415 unsupported file.

**Shared refs**
```
UserRef   { id, fullName }
StageRef  { code, name, color }
```

## Auth

| Method | Path | Body | Response |
|---|---|---|---|
| POST | `/auth/register` | `{fullName, email, password(min 8, letter+digit), role: "RECRUITER"|"INTERVIEWER"}` | 201 `{user, approved, message}` – accounts are `enabled=false` until an admin approves unless `REGISTRATION_AUTO_APPROVE=true` |
| POST | `/auth/login` | `{email, password}` | `{token, tokenType:"Bearer", expiresAt, user}` |
| POST | `/auth/logout` | – | 204 – invalidates all tokens of the user server‑side |
| GET | `/auth/me` | – | `User` |
| PUT | `/auth/me` | `{fullName}` | `User` |
| POST | `/auth/change-password` | `{currentPassword, newPassword}` | 204 (all existing tokens are invalidated, user must log in again) |

`User { id, fullName, email, role: "ADMIN"|"RECRUITER"|"INTERVIEWER", enabled, createdAt, lastLoginAt }`

## Users (ADMIN) 

| Method | Path | Notes |
|---|---|---|
| GET | `/users?q=&role=&enabled=` | paged `User`, sort: `createdAt,fullName,email` |
| POST | `/users` | `{fullName,email,password,role,enabled}` any role incl. ADMIN |
| PUT | `/users/{id}` | `{fullName, role, enabled}` (admin cannot disable / demote self) |
| POST | `/users/{id}/reset-password` | `{newPassword}` → 204 |
| GET | `/users/lookup?role=` | ADMIN + RECRUITER. `[{id, fullName, email, role}]` of enabled users, optional role filter |

## Stages

`Stage { id, code, name, displayOrder, color, active }` – codes: `APPLIED, SCREENING, SHORTLISTED, INTERVIEW, SELECTED, REJECTED, HIRED`.

| GET `/stages` | any authenticated user → `Stage[]` ordered by displayOrder |
|---|---|
| PUT `/stages/{id}` | ADMIN. `{name, color(#RRGGBB), displayOrder, active}`. Code is immutable. `APPLIED`, `REJECTED`, `HIRED` cannot be deactivated. |

## Jobs (ADMIN, RECRUITER)

```
Job {
  id, title, department, location,
  employmentType: FULL_TIME|PART_TIME|INTERNSHIP|CONTRACT|REMOTE,
  experienceLevel: ENTRY|JUNIOR|MID|SENIOR|LEAD,
  salaryMin, salaryMax, salaryCurrency,          // numbers / ISO‑4217 code, min/max nullable
  description, requiredSkills: string[], responsibilities, requirements,
  status: DRAFT|PUBLISHED|PAUSED|CLOSED,
  closingDate, publishedAt, closedAt, createdAt, updatedAt,
  recruiter: UserRef, applicationCount
}
```
| Method | Path | Notes |
|---|---|---|
| GET | `/jobs?q=&status=&department=&employmentType=&experienceLevel=&recruiterId=` | paged; sort: `createdAt,title,closingDate,status,department` |
| GET | `/jobs/{id}` | `Job` |
| POST | `/jobs` | body = writable fields above (`title, department, location, employmentType, experienceLevel, salaryMin, salaryMax, salaryCurrency, description, requiredSkills, responsibilities, requirements, closingDate`) + optional `recruiterId` (ADMIN only). Created as DRAFT |
| PUT | `/jobs/{id}` | same body. RECRUITER only for own jobs |
| POST | `/jobs/{id}/publish` | DRAFT/PAUSED/CLOSED → PUBLISHED (closing date must not be in the past) |
| POST | `/jobs/{id}/pause` | PUBLISHED → PAUSED |
| POST | `/jobs/{id}/close` | any non‑closed → CLOSED |
| DELETE | `/jobs/{id}` | 204; only if the job has no applications (otherwise 409) |
| GET | `/jobs/options` | `[{id, title, status}]` all jobs, for dropdowns |
| GET | `/jobs/departments` | `string[]` distinct departments |

## Candidates

```
Candidate { id, fullName, email, phone, location, skills: string[], experienceYears, education,
            linkedinUrl, portfolioUrl, createdAt, updatedAt,
            applicationCount, hasResume, currentApplication: ApplicationSummary|null }
ApplicationSummary { id, jobId, jobTitle, stage: StageRef, appliedAt, stageEnteredAt }
CandidateDetail = Candidate + { applications: Application[], resumes: Resume[] }
```
| Method | Path | Notes |
|---|---|---|
| GET | `/candidates?q=&stage=&jobId=&location=&skill=` | ADMIN, RECRUITER. paged; sort: `createdAt,fullName,experienceYears,location`. `q` matches name, email, skills |
| GET | `/candidates/{id}` | `CandidateDetail`. INTERVIEWER allowed only if assigned an interview for the candidate; then `email`/`phone` are null and only the applications the interviewer is assigned to are returned |
| POST | `/candidates` | `{fullName,email,phone,location,skills[],experienceYears,education,linkedinUrl,portfolioUrl, jobId?}` → 201 `CandidateDetail`; with `jobId` an Application in stage APPLIED is created. 409 if email exists |
| PUT | `/candidates/{id}` | same body without `jobId` |
| GET | `/candidates/{id}/notes` | `Note[]` newest first (ADMIN, RECRUITER) |
| POST | `/candidates/{id}/notes` | `{content, applicationId?}` → 201 `Note` |
| DELETE | `/notes/{id}` | author or ADMIN → 204 |
| POST | `/candidates/{id}/resumes` | multipart field `file` (PDF, ≤ 5 MB, validated by magic bytes) → 201 `Resume` |
| GET | `/candidates/{id}/resumes` | `Resume[]` |
| GET | `/resumes/{id}/download?inline=false` | binary `application/pdf`; ADMIN/RECRUITER, or INTERVIEWER assigned to the candidate |
| DELETE | `/resumes/{id}` | ADMIN, RECRUITER → 204 |

`Note { id, candidateId, applicationId, content, author: UserRef, createdAt }`
`Resume { id, candidateId, originalFilename, contentType, sizeBytes, uploadedAt, uploadedBy: UserRef, current }`

## Applications & pipeline (ADMIN, RECRUITER)

```
Application { id, candidate:{id,fullName,email}, job:{id,title,department}, stage: StageRef,
              appliedAt, stageEnteredAt, secondsInStage, recruiter: UserRef }
StageHistory { id, fromStage: StageRef|null, toStage: StageRef, changedBy: UserRef|null, comment,
               enteredAt, exitedAt|null, durationSeconds }   // open entry: duration so far
```
| Method | Path | Notes |
|---|---|---|
| POST | `/applications` | `{candidateId, jobId}` → 201 `Application`. 409 duplicate; job must be PUBLISHED |
| GET | `/applications?jobId=&stage=&q=` | paged `Application`; sort `appliedAt,stageEnteredAt` |
| PUT | `/applications/{id}/stage` | `{stage: "SCREENING", comment?}` → `Application`. Writes history, notifies the job's recruiter if someone else moved it. HIRED is terminal. |
| GET | `/applications/{id}/history` | `StageHistory[]` oldest first |
| GET | `/pipeline?jobId=&recruiterId=` | `{ columns: [{ stage: Stage, count, cards: PipelineCard[] }] }` ordered by stage displayOrder; inactive stages only included if they hold cards |

`PipelineCard { applicationId, candidateId, candidateName, email, location, skills, jobId, jobTitle, recruiter: UserRef, appliedAt, stageEnteredAt, secondsInStage }`

## Interviews

```
Interview {
  id, applicationId, candidate:{id,fullName,email}, job:{id,title},
  interviewer:{id,fullName,email}, scheduledBy: UserRef,
  interviewDate, startTime, endTime, type: ONLINE|OFFLINE|PHONE, meetingLink, location,
  status: SCHEDULED|COMPLETED|CANCELLED, cancelReason, rescheduleCount, notes,
  feedback: Feedback|null, rating: number|null, createdAt
}
Feedback { id, interviewId, interviewer: UserRef, technicalRating, communicationRating, problemSolvingRating,
           overallRating, strengths, improvements, recommendation: STRONG_YES|YES|MAYBE|NO, submittedAt }
```
INTERVIEWERs automatically only see their own interviews. Email is null in `candidate` for INTERVIEWERs.

| Method | Path | Notes |
|---|---|---|
| GET | `/interviews?status=&interviewerId=&candidateId=&from=&to=` | paged; sort `interviewDate,createdAt` (default `interviewDate,desc`) |
| GET | `/interviews/calendar?from=&to=` | un‑paged `Interview[]` in range (max 62 days), ordered by date/time |
| GET | `/interviews/summary` | `{upcoming, today, pendingFeedback, completed}` for the current user (all interviews for ADMIN/RECRUITER) |
| GET | `/interviews/{id}` | `Interview` |
| POST | `/interviews` | ADMIN, RECRUITER. `{applicationId, interviewerId, interviewDate, startTime, endTime, type, meetingLink?, location?, notes?}` → 201. 409 if interviewer has an overlapping SCHEDULED interview that day. Interviewer must have role INTERVIEWER and be enabled. `meetingLink` (optional, must be http/https URL) is supplied by the user – never generated |
| PUT | `/interviews/{id}/reschedule` | ADMIN, RECRUITER. `{interviewDate, startTime, endTime, interviewerId?, meetingLink?, location?, reason?}` → `Interview` (only SCHEDULED) |
| POST | `/interviews/{id}/cancel` | ADMIN, RECRUITER. `{reason}` → `Interview` |
| POST | `/interviews/{id}/feedback` | assigned INTERVIEWER only. `{technicalRating, communicationRating, problemSolvingRating, overallRating (1‑5), strengths, improvements, recommendation}` → 201 `Feedback`; interview becomes COMPLETED; not allowed before the interview date or twice |
| GET | `/interviews/{id}/feedback` | `Feedback` (ADMIN, RECRUITER, assigned INTERVIEWER) or 404 |

## Notifications

`Notification { id, type, title, message, link, referenceType, referenceId, read, createdAt }`
Types: `NEW_APPLICATION, INTERVIEW_ASSIGNED, INTERVIEW_RESCHEDULED, INTERVIEW_CANCELLED, FEEDBACK_SUBMITTED, STAGE_CHANGED, JOB_CLOSING`

| GET `/notifications?unread=true` | paged, newest first (current user only) |
|---|---|
| GET `/notifications/unread-count` | `{count}` |
| POST `/notifications/{id}/read` | 204 |
| POST `/notifications/read-all` | `{updated}` |

## Analytics (ADMIN, RECRUITER)

`GET /analytics/overview?days=90` (days: 7‑365) – every number is computed in SQL from live data.

```json
{
  "periodDays": 90,
  "summary": { "totalJobs":0, "activeJobs":0, "totalCandidates":0, "totalApplications":0, "newApplications":0,
               "interviewsScheduled":0, "selectedCandidates":0, "hiredCandidates":0, "rejectedCandidates":0,
               "hiringConversionRate":0.0, "averageTimeToHireDays":null },
  "applicationsOverTime": [ {"date":"2026-11-01","count":3} ],
  "candidatesByStage":    [ {"stage":"APPLIED","name":"Applied","color":"#64748b","count":9} ],
  "applicationsByJob":    [ {"jobId":1,"title":"...","count":7} ],
  "hiringTrends":         [ {"month":"2026-11","applications":12,"hires":2} ],
  "interviewOutcomes":    { "byStatus":[{"status":"COMPLETED","count":5}],
                            "byRecommendation":[{"recommendation":"YES","count":3}], "averageRating":3.8 },
  "funnel":               [ {"stage":"APPLIED","name":"Applied","count":40} ],
  "jobPerformance":       [ {"jobId":1,"title":"...","status":"PUBLISHED","applications":7,"interviews":3,"hired":1,
                             "conversionRate":14.3,"averageDaysToHire":21.5} ]
}
```
Definitions: `newApplications` = applications created in the period; `interviewsScheduled` = interviews in status SCHEDULED dated today or later;
`selected/hired/rejected` = applications currently in that stage; `hiringConversionRate` = hired ÷ total applications × 100 (1 decimal);
`averageTimeToHireDays` = average(days between applied_at and entering HIRED) or null; `applicationsOverTime` has one entry per day (zero filled);
`hiringTrends` = last 12 calendar months; `funnel` = number of applications that reached each stage or beyond (REJECTED excluded).

## Search

`GET /search?q=` (min 2 chars) → `{ candidates:[{id,fullName,email,subtitle}], jobs:[{id,title,status,subtitle}] }`, max 5 each. ADMIN/RECRUITER
get both; INTERVIEWER only candidates they are assigned to (email null).

## Health

`GET /actuator/health` (public) → `{"status":"UP"}`.
