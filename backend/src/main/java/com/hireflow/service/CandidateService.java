package com.hireflow.service;

import com.hireflow.dto.CandidateDtos.*;
import com.hireflow.dto.CommonDtos.PageResponse;
import com.hireflow.security.UserPrincipal;
import java.util.List;
import org.springframework.data.domain.Pageable;

public interface CandidateService {
    PageResponse<CandidateResponse> list(String q, String stage, Long jobId, String location, String skill, Pageable pageable);
    CandidateDetailResponse get(UserPrincipal actor, Long id);
    CandidateDetailResponse create(UserPrincipal actor, CandidateRequest request);
    CandidateDetailResponse update(UserPrincipal actor, Long id, CandidateRequest request);
    List<NoteResponse> listNotes(Long candidateId);
    NoteResponse addNote(UserPrincipal actor, Long candidateId, NoteRequest request);
    void deleteNote(UserPrincipal actor, Long noteId);
}
