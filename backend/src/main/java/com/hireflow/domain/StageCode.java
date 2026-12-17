package com.hireflow.domain;

/** Fixed pipeline stage codes. Names, colours, order and activation are configurable by admins. */
public enum StageCode {
    APPLIED,
    SCREENING,
    SHORTLISTED,
    INTERVIEW_SCHEDULED,
    INTERVIEW_COMPLETED,
    INTERVIEW,
    SELECTED,
    HIRED,
    ON_HOLD,
    REJECTED
}
