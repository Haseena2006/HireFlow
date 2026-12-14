package com.hireflow.service.impl;

import com.hireflow.dto.ReportDtos.*;
import java.util.List;
import com.hireflow.exception.BadRequestException;
import com.hireflow.repository.ReportRepository;
import com.hireflow.service.ReportService;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private static final int MAX_PAGE_SIZE = 100;

    private final ReportRepository reportRepository;

    @Override
    @Transactional(readOnly = true)
    public RecruitmentSummary summary(LocalDate fromDate, LocalDate toDate, Long jobId,
                                      Integer stageId, String department) {
        validateRange(fromDate, toDate);
        return reportRepository.summary(fromDate, toDate, jobId, stageId, department);
    }

    @Override
    @Transactional(readOnly = true)
    public ReportPage<ApplicationReportRow> applications(LocalDate fromDate, LocalDate toDate, Long jobId,
                                                         Integer stageId, String department, int page, int size) {
        validateRange(fromDate, toDate);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        int safePage = Math.max(page, 0);
        int offset = safePage * safeSize;
        List<ApplicationReportRow> content = reportRepository.applications(fromDate, toDate, jobId, stageId,
                department, offset, safeSize);
        long total = reportRepository.applicationsCount(fromDate, toDate, jobId, stageId, department);
        int totalPages = (int) Math.ceil((double) total / safeSize);
        return new ReportPage<>(content, safePage, safeSize, total, totalPages);
    }

    @Override
    @Transactional(readOnly = true)
    public ReportPage<CandidateReportRow> candidates(LocalDate fromDate, LocalDate toDate, Long jobId,
                                                     Integer stageId, String department, int page, int size) {
        validateRange(fromDate, toDate);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        int safePage = Math.max(page, 0);
        int offset = safePage * safeSize;
        List<CandidateReportRow> content = reportRepository.candidates(fromDate, toDate, jobId, stageId,
                department, offset, safeSize);
        long total = reportRepository.candidatesCount(fromDate, toDate, jobId, stageId, department);
        int totalPages = (int) Math.ceil((double) total / safeSize);
        return new ReportPage<>(content, safePage, safeSize, total, totalPages);
    }

    @Override
    @Transactional(readOnly = true)
    public HiringRejectionStats hiringRejection(LocalDate fromDate, LocalDate toDate, Long jobId,
                                                Integer stageId, String department) {
        validateRange(fromDate, toDate);
        return reportRepository.hiringRejection(fromDate, toDate, jobId, stageId, department);
    }

    @Override
    @Transactional(readOnly = true)
    public List<JobOption> jobs() {
        return reportRepository.jobs();
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> departments() {
        return reportRepository.departments();
    }

    /* ------------------------------------------------------------------ helpers */

    private void validateRange(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new BadRequestException("fromDate and toDate are required");
        }
        if (to.isBefore(from)) {
            throw new BadRequestException("toDate must not be before fromDate");
        }
        if (ChronoUnit.DAYS.between(from, to) > 365) {
            throw new BadRequestException("Date range must not exceed 365 days");
        }
    }
}
