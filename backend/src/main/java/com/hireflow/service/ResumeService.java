package com.hireflow.service;

import com.hireflow.dto.CandidateDtos.ResumeResponse;
import com.hireflow.security.UserPrincipal;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface ResumeService {

    record ResumeFile(Resource resource, String filename, long sizeBytes) { }

    ResumeResponse upload(UserPrincipal actor, Long candidateId, MultipartFile file);
    List<ResumeResponse> list(UserPrincipal actor, Long candidateId);
    ResumeFile download(UserPrincipal actor, Long resumeId);
    void delete(UserPrincipal actor, Long resumeId);
}
