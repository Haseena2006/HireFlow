package com.hireflow.repository;

import com.hireflow.domain.CandidateNote;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NoteRepository extends JpaRepository<CandidateNote, Long> {
    List<CandidateNote> findByCandidateIdOrderByCreatedAtDescIdDesc(Long candidateId);
}
