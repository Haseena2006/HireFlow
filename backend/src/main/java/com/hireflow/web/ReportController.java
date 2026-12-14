package com.hireflow.web;

import com.hireflow.dto.ReportDtos.*;
import com.hireflow.service.ReportService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize(Roles.STAFF)
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/summary")
    public RecruitmentSummary summary(
            @RequestParam LocalDate fromDate,
            @RequestParam LocalDate toDate,
            @RequestParam(required = false) Long jobId,
            @RequestParam(required = false) Integer stageId,
            @RequestParam(required = false) String department) {
        return reportService.summary(fromDate, toDate, jobId, stageId, department);
    }

    @GetMapping("/applications")
    public ReportPage<ApplicationReportRow> applications(
            @RequestParam LocalDate fromDate,
            @RequestParam LocalDate toDate,
            @RequestParam(required = false) Long jobId,
            @RequestParam(required = false) Integer stageId,
            @RequestParam(required = false) String department,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return reportService.applications(fromDate, toDate, jobId, stageId, department, page, size);
    }

    @GetMapping("/candidates")
    public ReportPage<CandidateReportRow> candidates(
            @RequestParam LocalDate fromDate,
            @RequestParam LocalDate toDate,
            @RequestParam(required = false) Long jobId,
            @RequestParam(required = false) Integer stageId,
            @RequestParam(required = false) String department,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return reportService.candidates(fromDate, toDate, jobId, stageId, department, page, size);
    }

    @GetMapping("/hiring-rejection")
    public HiringRejectionStats hiringRejection(
            @RequestParam LocalDate fromDate,
            @RequestParam LocalDate toDate,
            @RequestParam(required = false) Long jobId,
            @RequestParam(required = false) Integer stageId,
            @RequestParam(required = false) String department) {
        return reportService.hiringRejection(fromDate, toDate, jobId, stageId, department);
    }

    @GetMapping("/jobs")
    public List<JobOption> jobs() {
        return reportService.jobs();
    }

    @GetMapping("/departments")
    public List<String> departments() {
        return reportService.departments();
    }
    @GetMapping("/export/csv")
    public void exportCsv(
            @RequestParam LocalDate fromDate,
            @RequestParam LocalDate toDate,
            @RequestParam(required = false) Long jobId,
            @RequestParam(required = false) Integer stageId,
            @RequestParam(required = false) String department,
            HttpServletResponse response) throws IOException {
        var page = reportService.applications(fromDate, toDate, jobId, stageId, department, 0, 1000);
        String filename = "hireflow-applications-report.csv";
        response.setContentType("text/csv");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader("Content-Disposition", "attachment; filename=\"" + URLEncoder.encode(filename, StandardCharsets.UTF_8) + "\"");

        var out = response.getWriter();
        out.write("Id,Candidate Name,Candidate Email,Job Title,Department,Stage,Applied Date,Days in Stage\n");
        for (var row : page.content()) {
            out.write(escapeCsv(String.valueOf(row.id())));
            out.write(",");
            out.write(escapeCsv(row.candidateName()));
            out.write(",");
            out.write(escapeCsv(row.candidateEmail()));
            out.write(",");
            out.write(escapeCsv(row.jobTitle()));
            out.write(",");
            out.write(escapeCsv(row.department()));
            out.write(",");
            out.write(escapeCsv(row.stage() != null ? row.stage().name() : ""));
            out.write(",");
            out.write(escapeCsv(row.appliedAt().toString()));
            out.write(",");
            out.write(escapeCsv(String.valueOf(row.daysInStage())));
            out.write("\n");
        }
        out.flush();
    }

    @GetMapping("/export/excel")
    public void exportExcel(
            @RequestParam LocalDate fromDate,
            @RequestParam LocalDate toDate,
            @RequestParam(required = false) Long jobId,
            @RequestParam(required = false) Integer stageId,
            @RequestParam(required = false) String department,
            HttpServletResponse response) throws IOException {
        var page = reportService.applications(fromDate, toDate, jobId, stageId, department, 0, 1000);
        String filename = "hireflow-applications-report.xlsx";

        try (var workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook();
             var baos = new java.io.ByteArrayOutputStream()) {
            var sheet = workbook.createSheet("Applications");

            var headerStyle = workbook.createCellStyle();
            var headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);

            String[] headers = {"Id", "Candidate Name", "Candidate Email", "Job Title", "Department",
                    "Stage", "Applied Date", "Days in Stage"};
            var headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                var cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowNum = 1;
            for (var row : page.content()) {
                var dataRow = sheet.createRow(rowNum++);
                dataRow.createCell(0).setCellValue(row.id());
                dataRow.createCell(1).setCellValue(row.candidateName());
                dataRow.createCell(2).setCellValue(row.candidateEmail());
                dataRow.createCell(3).setCellValue(row.jobTitle());
                dataRow.createCell(4).setCellValue(row.department());
                dataRow.createCell(5).setCellValue(row.stage() != null ? row.stage().name() : "");
                dataRow.createCell(6).setCellValue(row.appliedAt().toString());
                dataRow.createCell(7).setCellValue(row.daysInStage());
            }

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(baos);
            byte[] bytes = baos.toByteArray();

            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename=\"" + URLEncoder.encode(filename, StandardCharsets.UTF_8) + "\"");
            response.setContentLength(bytes.length);
            response.getOutputStream().write(bytes);
            response.getOutputStream().flush();
        }
    }

    private static String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}