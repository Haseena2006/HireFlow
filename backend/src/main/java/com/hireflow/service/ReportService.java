package com.hireflow.service;

import com.hireflow.dto.ReportDtos.*;
import java.time.LocalDate;
import java.util.List;

public interface ReportService {

    RecruitmentSummary summary(LocalDate fromDate, LocalDate toDate, Long jobId, Integer stageId, String department);

    ReportPage<ApplicationReportRow> applications(LocalDate fromDate, LocalDate toDate, Long jobId,
                                                  Integer stageId, String department, int page, int size);

    ReportPage<CandidateReportRow> candidates(LocalDate fromDate, LocalDate toDate, Long jobId,
                                              Integer stageId, String department, int page, int size);

    HiringRejectionStats hiringRejection(LocalDate fromDate, LocalDate toDate, Long jobId,
                                         Integer stageId, String department);

    List<JobOption> jobs();

    List<String> departments();
}
