package com.hireflow.repository;

import com.hireflow.domain.RecruitmentStage;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StageRepository extends JpaRepository<RecruitmentStage, Integer> {

    Optional<RecruitmentStage> findByCode(String code);

    List<RecruitmentStage> findAllByOrderByDisplayOrderAscIdAsc();
}
