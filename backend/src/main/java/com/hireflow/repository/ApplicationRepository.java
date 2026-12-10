package com.hireflow.repository;

import com.hireflow.domain.Application;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ApplicationRepository extends JpaRepository<Application, Long>, JpaSpecificationExecutor<Application> {

    boolean existsByCandidateIdAndJobId(Long candidateId, Long jobId);

    boolean existsByJobId(Long jobId);

    List<Application> findByCandidateIdOrderByAppliedAtDesc(Long candidateId);

    List<Application> findByCandidateIdInOrderByAppliedAtDesc(Collection<Long> candidateIds);

    @Query("select a.job.id, count(a) from Application a where a.job.id in :ids group by a.job.id")
    List<Object[]> countByJobIds(@Param("ids") Collection<Long> ids);
}
