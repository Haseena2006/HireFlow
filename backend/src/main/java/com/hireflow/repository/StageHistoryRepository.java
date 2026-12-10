package com.hireflow.repository;

import com.hireflow.domain.ApplicationStageHistory;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StageHistoryRepository extends JpaRepository<ApplicationStageHistory, Long> {

    List<ApplicationStageHistory> findByApplicationIdOrderByEnteredAtAscIdAsc(Long applicationId);

    Optional<ApplicationStageHistory> findFirstByApplicationIdAndExitedAtIsNullOrderByIdDesc(Long applicationId);
}
