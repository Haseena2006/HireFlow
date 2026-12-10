package com.hireflow.integration;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hireflow.TestData;
import com.hireflow.domain.RoleName;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

class ResumeIntegrationTest extends IntegrationTestBase {

    private String recruiter;
    private long candidateId;

    @BeforeEach
    void setUp() throws Exception {
        createUser("rec@example.com", RoleName.RECRUITER);
        recruiter = login("rec@example.com");
        candidateId = candidateWithApplication(recruiter, "asha@example.com", publishedJob(recruiter, "Backend Engineer"))[0];
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder upload(String token, MockMultipartFile file) {
        return MockMvcRequestBuilders.multipart("/api/candidates/" + candidateId + "/resumes").file(file)
                .header("Authorization", "Bearer " + token);
    }

    @Test
    void validPdfCanBeUploadedAndDownloadedIntact() throws Exception {
        MvcResult res = mvc.perform(upload(recruiter, new MockMultipartFile("file", "Asha CV.pdf", "application/pdf", TestData.pdfBytes())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.originalFilename").value("Asha CV.pdf"))
                .andExpect(jsonPath("$.current").value(true))
                .andExpect(jsonPath("$.sizeBytes").value(TestData.pdfBytes().length))
                .andReturn();
        long resumeId = idOf(res);

        MvcResult download = mvc.perform(get("/api/resumes/" + resumeId + "/download", recruiter))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("attachment")))
                .andReturn();
        assertArrayEquals(TestData.pdfBytes(), download.getResponse().getContentAsByteArray());

        mvc.perform(get("/api/candidates/" + candidateId, recruiter)).andExpect(jsonPath("$.hasResume").value(true))
                .andExpect(jsonPath("$.resumes[0].id").value(resumeId));
        // the stored file name is a random UUID, never the client supplied name
        String stored = jdbc.queryForObject("SELECT stored_filename FROM resumes WHERE id = ?", String.class, resumeId);
        org.junit.jupiter.api.Assertions.assertTrue(stored.matches("[0-9a-f-]{36}\\.pdf"));
    }

    @Test
    void invalidUploadsAreRejected() throws Exception {
        byte[] notPdf = "MZ this is an executable pretending to be a pdf %%EOF".getBytes(StandardCharsets.ISO_8859_1);
        mvc.perform(upload(recruiter, new MockMultipartFile("file", "cv.pdf", "application/pdf", notPdf)))
                .andExpect(status().isUnsupportedMediaType());
        mvc.perform(upload(recruiter, new MockMultipartFile("file", "cv.docx", "application/pdf", TestData.pdfBytes())))
                .andExpect(status().isUnsupportedMediaType());
        mvc.perform(upload(recruiter, new MockMultipartFile("file", "cv.pdf", "text/plain", TestData.pdfBytes())))
                .andExpect(status().isUnsupportedMediaType());
        mvc.perform(upload(recruiter, new MockMultipartFile("file", "cv.pdf", "application/pdf", new byte[0])))
                .andExpect(status().isBadRequest());
        org.junit.jupiter.api.Assertions.assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM resumes", Integer.class));
    }

    @Test
    void oversizedFilesAreRejected() throws Exception {
        byte[] big = new byte[5 * 1024 * 1024 + 10];
        System.arraycopy(TestData.pdfBytes(), 0, big, 0, TestData.pdfBytes().length);
        mvc.perform(upload(recruiter, new MockMultipartFile("file", "cv.pdf", "application/pdf", big)))
                .andExpect(status().isPayloadTooLarge());
    }

    @Test
    void anonymousUsersAndUnassignedInterviewersCannotAccessResumes() throws Exception {
        long resumeId = idOf(mvc.perform(upload(recruiter, new MockMultipartFile("file", "cv.pdf", "application/pdf", TestData.pdfBytes())))
                .andExpect(status().isCreated()).andReturn());
        createUser("int@example.com", RoleName.INTERVIEWER);
        String interviewer = login("int@example.com");

        mvc.perform(get("/api/resumes/" + resumeId + "/download", null)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/resumes/" + resumeId + "/download", interviewer)).andExpect(status().isForbidden());
        mvc.perform(get("/api/candidates/" + candidateId + "/resumes", interviewer)).andExpect(status().isForbidden());
        mvc.perform(get("/api/candidates/" + candidateId, interviewer)).andExpect(status().isForbidden());
        mvc.perform(upload(interviewer, new MockMultipartFile("file", "cv.pdf", "application/pdf", TestData.pdfBytes())))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/resumes/" + resumeId, interviewer)).andExpect(status().isForbidden());

        mvc.perform(delete("/api/resumes/" + resumeId, recruiter)).andExpect(status().isNoContent());
        mvc.perform(get("/api/resumes/" + resumeId + "/download", recruiter)).andExpect(status().isNotFound());
    }
}
