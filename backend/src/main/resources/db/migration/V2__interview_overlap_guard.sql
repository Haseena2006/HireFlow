-- Hard guarantee (independent of application code and of concurrent requests) that an interviewer
-- can never hold two overlapping SCHEDULED interviews. btree_gist is a "trusted" extension on
-- PostgreSQL 13+, so the database owner can create it.
CREATE EXTENSION IF NOT EXISTS btree_gist;

ALTER TABLE interviews
    ADD CONSTRAINT excl_interviewer_no_overlap
    EXCLUDE USING gist (
        interviewer_id WITH =,
        tsrange((interview_date + start_time), (interview_date + end_time)) WITH &&
    ) WHERE (status = 'SCHEDULED');
