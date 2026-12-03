package com.example.demo.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.time.Instant;
import java.sql.Timestamp;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class RecruiterControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    // Registers a new account, logs in and returns the logged-in session
    private MockHttpSession loggedIn(String role) throws Exception {
        String email = "user-" + UUID.randomUUID() + "@example.com";
        String companyName = "Recruiter".equals(role) ? ",\"companyName\":\"Acme Corp\"" : "";
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"" + role + "\",\"name\":\"Jane\",\"surname\":\"Doe\","
                                + "\"email\":\"" + email + "\",\"password\":\"secret123\","
                                + "\"phone\":\"514-555-1234\",\"address\":\"1455 De Maisonneuve Blvd W\","
                                + "\"city\":\"Montreal\",\"provinceState\":\"Quebec\",\"country\":\"Canada\","
                                + "\"postalCodeZip\":\"H3G 1M8\"" + companyName + "}"))
                .andExpect(status().isOk());

        return (MockHttpSession) mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"secret123\"}"))
                .andExpect(status().isOk())
                .andReturn()
                .getRequest()
                .getSession();
    }

    // Creates a posting through the API as this recruiter and returns its id
    private Integer createPosting(MockHttpSession recruiter) throws Exception {
        String body = mockMvc.perform(post("/api/postings/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"QA Tester\",\"department\":\"Engineering\",\"salary\":\"$60k\","
                                + "\"requiredSkills\":\"Selenium\",\"description\":\"Test things\","
                                + "\"location\":\"Montreal, QC\","
                                + "\"applicationDeadline\":\"" + LocalDate.now().plusDays(14) + "\"}")
                        .session(recruiter))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.postId");
    }

    // A job seeker with a resume applies to the posting; returns the application id
    private Long applyTo(Integer postId) throws Exception {
        return applyTo(postId, (String) null);
    }

    private Long applyTo(Integer postId, String coverLetter) throws Exception {
        MockHttpSession jobSeeker = loggedIn("Job Seeker");
        mockMvc.perform(multipart("/api/resume")
                        .file(new MockMultipartFile("resume", "cv.pdf", "application/pdf",
                                ResumeControllerTests.contents("cv.pdf", "my resume")))
                        .session(jobSeeker))
                .andExpect(status().isCreated());
        String applicationRequest = coverLetter == null
                ? "{\"postId\":" + postId + "}"
                : "{\"postId\":" + postId + ",\"coverLetter\":"
                        + objectMapper.writeValueAsString(coverLetter) + "}";
        String body = mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationRequest)
                        .session(jobSeeker))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(body, "$.application.id");
        return id.longValue();
    }

    private Long applyToWithCoverLetterFile(Integer postId, String fileName, String text) throws Exception {
        MockHttpSession jobSeeker = loggedIn("Job Seeker");
        mockMvc.perform(multipart("/api/resume")
                        .file(new MockMultipartFile("resume", "cv.pdf", "application/pdf",
                                ResumeControllerTests.contents("cv.pdf", "my resume")))
                        .session(jobSeeker))
                .andExpect(status().isCreated());

        String body = mockMvc.perform(multipart("/api/applications")
                        .file(new MockMultipartFile("coverLetter", fileName, "application/octet-stream",
                                ResumeControllerTests.contents(fileName, text)))
                        .param("postId", String.valueOf(postId))
                        .session(jobSeeker))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(body, "$.application.id");
        return id.longValue();
    }

    private Long applyTo(Integer postId, MockHttpSession jobSeeker) throws Exception {
        mockMvc.perform(multipart("/api/resume")
                        .file(new MockMultipartFile("resume", "cv.pdf", "application/pdf",
                                ResumeControllerTests.contents("cv.pdf", "my resume")))
                        .session(jobSeeker))
                .andExpect(status().isCreated());
        String body = mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"postId\":" + postId + "}")
                        .session(jobSeeker))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(body, "$.application.id");
        return id.longValue();
    }

    private ResultActions setStatus(MockHttpSession session, Long applicationId, String status) throws Exception {
        return mockMvc.perform(patch("/api/recruiter/applications/" + applicationId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"" + status + "\"}")
                .session(session));
    }

    @Test
    void applicationDashboardShowsCompletedAndActiveStageDurationsForTheOwner() throws Exception {
        MockHttpSession recruiter = loggedIn("Recruiter");
        Integer postId = createPosting(recruiter);
        MockHttpSession jobSeeker = loggedIn("Job Seeker");
        Long applicationId = applyTo(postId, jobSeeker);

        setStatus(recruiter, applicationId, "Under Review").andExpect(status().isOk());
        setStatus(recruiter, applicationId, "Interview").andExpect(status().isOk());

        Instant appliedStart = Instant.now().minusSeconds(172800);
        Instant appliedEnd = appliedStart.plusSeconds(86400);
        jdbc.update("UPDATE application_status_history SET entered_at = ?, exited_at = ? "
                        + "WHERE application_id = ? AND status = 'APPLIED'",
                Timestamp.from(appliedStart), Timestamp.from(appliedEnd), applicationId);

        mockMvc.perform(get("/api/applications/{id}", applicationId).session(jobSeeker))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.historyAvailable").value(true))
                .andExpect(jsonPath("$.stageDurations.length()").value(3))
                .andExpect(jsonPath("$.stageDurations[0].stage").value("Applied"))
                .andExpect(jsonPath("$.stageDurations[0].active").value(false))
                .andExpect(jsonPath("$.stageDurations[0].elapsedSeconds").value(86400))
                .andExpect(jsonPath("$.stageDurations[1].stage").value("Under Review"))
                .andExpect(jsonPath("$.stageDurations[1].active").value(false))
                .andExpect(jsonPath("$.stageDurations[2].stage").value("Interview"))
                .andExpect(jsonPath("$.stageDurations[2].active").value(true))
                .andExpect(jsonPath("$.stageDurations[2].elapsedSeconds").isNumber());
    }

    // ---- Postings ---------------------------------------------------------

    @Test
    void recruiterSeesTheirPostingsWithApplicantCounts() throws Exception {
        MockHttpSession recruiter = loggedIn("Recruiter");
        Integer postId = createPosting(recruiter);
        applyTo(postId);
        applyTo(postId);

        mockMvc.perform(get("/api/postings").session(recruiter))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(postId))
                .andExpect(jsonPath("$[0].location").value("Montreal, QC"))
                .andExpect(jsonPath("$[0].status").value("Open"))
                .andExpect(jsonPath("$[0].applicants").value(2));
    }

    @Test
    void creatingAPostingRequiresAFutureDeadline() throws Exception {
        MockHttpSession recruiter = loggedIn("Recruiter");

        mockMvc.perform(post("/api/postings/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"QA Tester\"}")
                        .session(recruiter))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Application deadline is required"));

        mockMvc.perform(post("/api/postings/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"QA Tester\",\"applicationDeadline\":\"" + LocalDate.now().minusDays(1) + "\"}")
                        .session(recruiter))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Application deadline can't be in the past"));
    }

    @Test
    void closedPostingStopsNewApplicationsAndCanBeReopened() throws Exception {
        MockHttpSession recruiter = loggedIn("Recruiter");
        Integer postId = createPosting(recruiter);

        mockMvc.perform(patch("/api/recruiter/postings/" + postId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"Closed\"}")
                        .session(recruiter))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("Closed"));

        MockHttpSession jobSeeker = loggedIn("Job Seeker");
        mockMvc.perform(multipart("/api/resume")
                        .file(new MockMultipartFile("resume", "cv.pdf", "application/pdf",
                                ResumeControllerTests.contents("cv.pdf", "cv")))
                        .session(jobSeeker))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"postId\":" + postId + "}")
                        .session(jobSeeker))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/recruiter/postings/" + postId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"open\"}")
                        .session(recruiter))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("Open"));
    }

    @Test
    void postingStatusMustBeOpenClosedOrArchived() throws Exception {
        MockHttpSession recruiter = loggedIn("Recruiter");
        Integer postId = createPosting(recruiter);

        mockMvc.perform(patch("/api/recruiter/postings/" + postId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"Paused\"}")
                        .session(recruiter))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Posting status must be Open, Closed or Archived."));
    }

    // ---- Editing and archiving postings (Sprint 3, AT-30) -----------------

    private ResultActions editPosting(MockHttpSession session, Object postId, String json) throws Exception {
        return mockMvc.perform(put("/api/recruiter/postings/" + postId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json)
                .session(session));
    }

    private static String details(String title, LocalDate deadline) {
        return "{\"title\":\"" + title + "\",\"department\":\"Quality\",\"salary\":\"$70k\","
                + "\"requiredSkills\":\"Cypress\",\"description\":\"Lead testing\","
                + "\"location\":\"Toronto, ON\",\"industry\":\"Technology\",\"jobType\":\"Contract\","
                + "\"applicationDeadline\":\"" + deadline + "\"}";
    }

    private ResultActions setPostingStatus(MockHttpSession session, Integer postId, String status) throws Exception {
        return mockMvc.perform(patch("/api/recruiter/postings/" + postId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"" + status + "\"}")
                .session(session));
    }

    @Test
    void recruiterEditsTheirPostingAndJobSeekersSeeTheChange() throws Exception {
        MockHttpSession recruiter = loggedIn("Recruiter");
        Integer postId = createPosting(recruiter);
        LocalDate newDeadline = LocalDate.now().plusDays(30);

        editPosting(recruiter, postId, details("  Senior QA Tester ", newDeadline))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Posting updated."))
                .andExpect(jsonPath("$.title").value("Senior QA Tester"))
                .andExpect(jsonPath("$.status").value("Open"));

        mockMvc.perform(get("/api/postings").session(recruiter))
                .andExpect(jsonPath("$[0].title").value("Senior QA Tester"))
                .andExpect(jsonPath("$[0].department").value("Quality"))
                .andExpect(jsonPath("$[0].salary").value("$70k"))
                .andExpect(jsonPath("$[0].requiredSkills").value("Cypress"))
                .andExpect(jsonPath("$[0].description").value("Lead testing"))
                .andExpect(jsonPath("$[0].location").value("Toronto, ON"))
                .andExpect(jsonPath("$[0].industry").value("Technology"))
                .andExpect(jsonPath("$[0].jobType").value("Contract"))
                .andExpect(jsonPath("$[0].applicationDeadline").value(newDeadline.toString()))
                .andExpect(jsonPath("$[0].status").value("Open"));

        mockMvc.perform(get("/api/jobs/" + postId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Senior QA Tester"));
    }

    @Test
    void editingKeepsExistingApplicationsAndAClosedStatus() throws Exception {
        MockHttpSession recruiter = loggedIn("Recruiter");
        Integer postId = createPosting(recruiter);
        Long applicationId = applyTo(postId);
        setPostingStatus(recruiter, postId, "Closed").andExpect(status().isOk());

        editPosting(recruiter, postId, details("QA Lead", LocalDate.now().plusDays(10)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("Closed"));

        mockMvc.perform(get("/api/recruiter/postings/" + postId + "/applications").session(recruiter))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].applicationId").value(applicationId));
    }

    @Test
    void blankOptionalFieldsGetTheSameDefaultsAsCreating() throws Exception {
        MockHttpSession recruiter = loggedIn("Recruiter");
        Integer postId = createPosting(recruiter);

        editPosting(recruiter, postId, "{\"title\":\"QA\",\"location\":\" \",\"industry\":\"\","
                + "\"applicationDeadline\":\"" + LocalDate.now() + "\"}")
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/postings").session(recruiter))
                .andExpect(jsonPath("$[0].location").value("Not specified"))
                .andExpect(jsonPath("$[0].department").value(""))
                .andExpect(jsonPath("$[0].industry").doesNotExist())
                .andExpect(jsonPath("$[0].jobType").doesNotExist());
    }

    @Test
    void editingNeedsATitleAndAFutureDeadline() throws Exception {
        MockHttpSession recruiter = loggedIn("Recruiter");
        Integer postId = createPosting(recruiter);

        editPosting(recruiter, postId, details("   ", LocalDate.now().plusDays(5)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Job title is required."));
        editPosting(recruiter, postId, "{\"title\":\"QA\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Application deadline is required."));
        editPosting(recruiter, postId, details("QA", LocalDate.now().minusDays(1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Application deadline can't be in the past."));
        mockMvc.perform(put("/api/recruiter/postings/" + postId).session(recruiter))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Posting details are required."));

        // Nothing was saved by the rejected edits
        mockMvc.perform(get("/api/postings").session(recruiter))
                .andExpect(jsonPath("$[0].title").value("QA Tester"));
    }

    @Test
    void editingRejectsFieldsTooLongForTheDatabase() throws Exception {
        MockHttpSession recruiter = loggedIn("Recruiter");
        Integer postId = createPosting(recruiter);

        editPosting(recruiter, postId, details("x".repeat(256), LocalDate.now().plusDays(5)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Job title must be at most 255 characters."));
        editPosting(recruiter, postId, "{\"title\":\"QA\",\"jobType\":\"" + "x".repeat(101) + "\","
                + "\"applicationDeadline\":\"" + LocalDate.now().plusDays(5) + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Job type must be at most 100 characters."));
    }

    @Test
    void recruitersCannotEditAnotherRecruitersPosting() throws Exception {
        MockHttpSession owner = loggedIn("Recruiter");
        Integer postId = createPosting(owner);

        editPosting(loggedIn("Recruiter"), postId, details("Hacked", LocalDate.now().plusDays(5)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Job posting not found."));

        mockMvc.perform(get("/api/postings").session(owner))
                .andExpect(jsonPath("$[0].title").value("QA Tester"));
    }

    @Test
    void editingAPostingRequiresARecruiter() throws Exception {
        Integer postId = createPosting(loggedIn("Recruiter"));
        String body = details("QA", LocalDate.now().plusDays(5));

        editPosting(new MockHttpSession(), postId, body).andExpect(status().isUnauthorized());
        editPosting(loggedIn("Job Seeker"), postId, body).andExpect(status().isForbidden());
    }

    @Test
    void archivedPostingIsHiddenFromJobSeekersAndCanBeRestored() throws Exception {
        MockHttpSession recruiter = loggedIn("Recruiter");
        Integer postId = createPosting(recruiter);
        Long applicationId = applyTo(postId);

        setPostingStatus(recruiter, postId, "archived")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("Archived"));

        // Gone for job seekers: no details page and no new applications
        mockMvc.perform(get("/api/jobs/" + postId)).andExpect(status().isNotFound());
        MockHttpSession jobSeeker = loggedIn("Job Seeker");
        mockMvc.perform(multipart("/api/resume")
                        .file(new MockMultipartFile("resume", "cv.pdf", "application/pdf",
                                ResumeControllerTests.contents("cv.pdf", "cv")))
                        .session(jobSeeker))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"postId\":" + postId + "}")
                        .session(jobSeeker))
                .andExpect(status().isBadRequest());

        // Still the recruiter's, with its applicants kept
        mockMvc.perform(get("/api/postings").session(recruiter))
                .andExpect(jsonPath("$[0].status").value("Archived"));
        mockMvc.perform(get("/api/recruiter/postings/" + postId + "/applications").session(recruiter))
                .andExpect(jsonPath("$[0].applicationId").value(applicationId));

        setPostingStatus(recruiter, postId, "Open").andExpect(status().isOk());
        mockMvc.perform(get("/api/jobs/" + postId)).andExpect(status().isOk());
    }

    @Test
    void recruitersCannotArchiveAnotherRecruitersPosting() throws Exception {
        MockHttpSession owner = loggedIn("Recruiter");
        Integer postId = createPosting(owner);

        setPostingStatus(loggedIn("Recruiter"), postId, "Archived").andExpect(status().isNotFound());

        mockMvc.perform(get("/api/postings").session(owner))
                .andExpect(jsonPath("$[0].status").value("Open"));
    }

    @Test
    void recruitersCannotCloseAnotherRecruitersPosting() throws Exception {
        Integer postId = createPosting(loggedIn("Recruiter"));

        mockMvc.perform(patch("/api/recruiter/postings/" + postId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"Closed\"}")
                        .session(loggedIn("Recruiter")))
                .andExpect(status().isNotFound());
    }

    // ---- Applicants -------------------------------------------------------

    @Test
    void recruiterSeesWhoAppliedToTheirPosting() throws Exception {
        MockHttpSession recruiter = loggedIn("Recruiter");
        Integer postId = createPosting(recruiter);
        String coverLetter = "I am excited to apply.\nMy experience matches this role.";
        Long applicationId = applyTo(postId, coverLetter);

        mockMvc.perform(get("/api/recruiter/postings/" + postId + "/applications").session(recruiter))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].applicationId").value(applicationId))
                .andExpect(jsonPath("$[0].name").value("Jane"))
                .andExpect(jsonPath("$[0].status").value("Applied"))
                .andExpect(jsonPath("$[0].coverLetter").value(coverLetter))
                .andExpect(jsonPath("$[0].hasResume").value(true))
                .andExpect(jsonPath("$[0].password").doesNotExist());
    }

    @Test
    void recruiterCanDownloadTheCoverLetterAttachedToTheirApplicant() throws Exception {
        MockHttpSession recruiter = loggedIn("Recruiter");
        Integer postId = createPosting(recruiter);
        byte[] coverLetter = ResumeControllerTests.contents("application.docx", "Dear employer");
        Long applicationId = applyToWithCoverLetterFile(postId, "application.docx", "Dear employer");

        mockMvc.perform(get("/api/recruiter/postings/" + postId + "/applications").session(recruiter))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].coverLetterFileName").value("application.docx"));
        mockMvc.perform(get("/api/recruiter/applications/" + applicationId + "/cover-letter").session(recruiter))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                .andExpect(content().bytes(coverLetter));

        mockMvc.perform(get("/api/recruiter/applications/" + applicationId + "/cover-letter")
                        .session(loggedIn("Recruiter")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Application not found."));
    }

    @Test
    void recruitersCannotSeeApplicantsForAnotherRecruitersPosting() throws Exception {
        Integer postId = createPosting(loggedIn("Recruiter"));
        applyTo(postId);

        mockMvc.perform(get("/api/recruiter/postings/" + postId + "/applications").session(loggedIn("Recruiter")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Job posting not found."));
    }

    @Test
    void recruiterEndpointsRequireARecruiter() throws Exception {
        mockMvc.perform(get("/api/recruiter/postings/1/applications").session(new MockHttpSession()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/recruiter/postings/1/applications").session(loggedIn("Job Seeker")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Only recruiters can manage applicants."));
    }

    @Test
    void recruiterCanDownloadAnApplicantsResume() throws Exception {
        MockHttpSession recruiter = loggedIn("Recruiter");
        Long applicationId = applyTo(createPosting(recruiter));

        mockMvc.perform(get("/api/recruiter/applications/" + applicationId + "/resume").session(recruiter))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andExpect(content().bytes(ResumeControllerTests.contents("cv.pdf", "my resume")));

        mockMvc.perform(get("/api/recruiter/applications/" + applicationId + "/resume").session(loggedIn("Recruiter")))
                .andExpect(status().isNotFound());
    }

    // ---- Status changes ---------------------------------------------------

    @Test
    void statusMovesThroughTheStagesAndTheJobSeekerSeesIt() throws Exception {
        MockHttpSession recruiter = loggedIn("Recruiter");
        Long applicationId = applyTo(createPosting(recruiter));

        setStatus(recruiter, applicationId, "Under Review")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicant.status").value("Under Review"));
        setStatus(recruiter, applicationId, "INTERVIEW")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicant.status").value("Interview"));
        setStatus(recruiter, applicationId, "Offered")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Status updated to Offered."));
    }

    @Test
    void statusCannotGoBackwards() throws Exception {
        MockHttpSession recruiter = loggedIn("Recruiter");
        Long applicationId = applyTo(createPosting(recruiter));

        setStatus(recruiter, applicationId, "Interview").andExpect(status().isOk());
        setStatus(recruiter, applicationId, "Under Review")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("An application can't move from Interview back to Under Review."));
    }

    @Test
    void finalDecisionsCannotBeChanged() throws Exception {
        MockHttpSession recruiter = loggedIn("Recruiter");
        Long applicationId = applyTo(createPosting(recruiter));

        setStatus(recruiter, applicationId, "Rejected").andExpect(status().isOk());
        setStatus(recruiter, applicationId, "Offered")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("This application is already Rejected and can't be changed."));
    }

    @Test
    void unknownStatusIsRejected() throws Exception {
        MockHttpSession recruiter = loggedIn("Recruiter");
        Long applicationId = applyTo(createPosting(recruiter));

        setStatus(recruiter, applicationId, "Hired")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Status must be one of: Applied, Under Review, Interview, Offered, Rejected."));
    }

    @Test
    void recruitersCannotChangeApplicationsToAnotherRecruitersPosting() throws Exception {
        Long applicationId = applyTo(createPosting(loggedIn("Recruiter")));

        setStatus(loggedIn("Recruiter"), applicationId, "Interview")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Application not found."));
    }

    // ---- Dashboard (Sprint 4, #191, AT-34) ---------------------------------

    @Test
    void dashboardSummarizesOnlyTheRecruitersOwnPostings() throws Exception {
        MockHttpSession recruiter = loggedIn("Recruiter");
        Integer open = createPosting(recruiter);
        Integer closed = createPosting(recruiter);
        Integer archived = createPosting(recruiter);
        applyTo(open);
        Long moved = applyTo(open);
        applyTo(closed);
        setPostingStatus(recruiter, closed, "Closed").andExpect(status().isOk());
        setPostingStatus(recruiter, archived, "Archived").andExpect(status().isOk());
        setStatus(recruiter, moved, "Interview").andExpect(status().isOk());
        applyTo(createPosting(loggedIn("Recruiter")));      // another recruiter's applicant

        mockMvc.perform(get("/api/recruiter/dashboard").session(recruiter))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.openPostings").value(1))
                .andExpect(jsonPath("$.summary.closedPostings").value(1))
                .andExpect(jsonPath("$.summary.archivedPostings").value(1))
                .andExpect(jsonPath("$.summary.totalApplicants").value(3))
                .andExpect(jsonPath("$.summary.newApplicants").value(3))
                .andExpect(jsonPath("$.summary.awaitingReview").value(2))
                .andExpect(jsonPath("$.pipeline.Applied").value(2))
                .andExpect(jsonPath("$.pipeline.Interview").value(1))
                .andExpect(jsonPath("$.pipeline.Offered").value(0))
                .andExpect(jsonPath("$.postings.length()").value(3))
                .andExpect(jsonPath("$.postings[?(@.id == " + open + ")].applicants").value(2))
                .andExpect(jsonPath("$.postings[?(@.id == " + archived + ")].status").value("Archived"))
                .andExpect(jsonPath("$.recentActivity.length()").value(3))
                .andExpect(jsonPath("$.recentActivity[0].applicationId").value(moved))
                .andExpect(jsonPath("$.recentActivity[0].kind").value("STATUS_CHANGED"))
                .andExpect(jsonPath("$.recentActivity[0].status").value("Interview"))
                .andExpect(jsonPath("$.recentActivity[0].applicantName").value("Jane Doe"))
                .andExpect(jsonPath("$.recentActivity[0].email").doesNotExist());
    }

    @Test
    void dashboardForARecruiterWithNoPostingsIsEmpty() throws Exception {
        mockMvc.perform(get("/api/recruiter/dashboard").session(loggedIn("Recruiter")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.openPostings").value(0))
                .andExpect(jsonPath("$.summary.totalApplicants").value(0))
                .andExpect(jsonPath("$.postings.length()").value(0))
                .andExpect(jsonPath("$.recentActivity.length()").value(0))
                .andExpect(jsonPath("$.pipeline.Applied").value(0));
    }

    @Test
    void dashboardRequiresARecruiter() throws Exception {
        mockMvc.perform(get("/api/recruiter/dashboard"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/recruiter/dashboard").session(loggedIn("Job Seeker")))
                .andExpect(status().isForbidden());
    }
}
