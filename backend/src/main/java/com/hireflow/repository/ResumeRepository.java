package com.hireflow.repository;

import com.hireflow.domain.Resume;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ResumeRepository extends JpaRepository<Resume, Long> {

    List<Resume> findByCandidateIdOrderByIdDesc(Long candidateId);

    @Query("select distinct r.candidate.id from Resume r where r.candidate.id in :ids")
    List<Long> findCandidateIdsWithResume(@Param("ids") Collection<Long> ids);
}
