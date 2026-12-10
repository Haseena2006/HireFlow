package com.hireflow.repository;

import com.hireflow.domain.Job;
import com.hireflow.domain.JobStatus;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface JobRepository extends JpaRepository<Job, Long>, JpaSpecificationExecutor<Job> {

    @Query("select distinct j.department from Job j order by j.department")
    List<String> findDistinctDepartments();

    List<Job> findAllByOrderByTitleAsc();

    List<Job> findByStatusAndClosingDateBetween(JobStatus status, LocalDate from, LocalDate to);
}
