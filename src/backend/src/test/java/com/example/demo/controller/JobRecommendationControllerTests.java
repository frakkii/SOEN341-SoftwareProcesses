package com.example.demo.controller;

import com.example.demo.repository.EmployerUserRepository;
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

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// GET /api/jobs/recommendations. Tests run in demo mode (no API key in
// src/test/resources/application.properties), so matching is keyword overlap and never calls
// the Claude API. Other test classes share the database, so each test uses its own made-up
// skill and checks only its own postings.
@SpringBootTest
@AutoConfigureMockMvc
class JobRecommendationControllerTests {

    // job_postings.post_id is picked by the tests; other test classes use 1000, 2000 and 9000 up
    private static final AtomicInteger NEXT_POST_ID = new AtomicInteger(7000);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EmployerUserRepository employerUsers;

    @Autowired
    private JdbcTemplate jdbc;

    private MockHttpSession loggedIn(String role, String email) throws Exception {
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
                .andReturn().getRequest().getSession();
    }

    private static String uniqueEmail() {
        return "user-" + UUID.randomUUID() + "@example.com";
    }

    // A made-up skill no other test uses, e.g. "Skillqwhzk"
    private static String uniqueSkill() {
        StringBuilder s = new StringBuilder("Skill");
        UUID.randomUUID().toString().chars().filter(Character::isLetter).limit(6).forEach(c -> s.append((char) c));
        return s.toString();
    }

    private MockHttpSession jobSeekerWithResume(String... lines) throws Exception {
        MockHttpSession session = loggedIn("Job Seeker", uniqueEmail());
        mockMvc.perform(multipart("/api/resume")
                        .file(new MockMultipartFile("resume", "cv.docx", "application/octet-stream",
                                ResumeOptimizationControllerTests.docx(lines)))
                        .session(session))
                .andExpect(status().isCreated());
        return session;
    }

    // Inserts a posting owned by a new recruiter and returns its id
    private Integer posting(String title, String skills, LocalDate deadline, String status) throws Exception {
        String recruiterEmail = uniqueEmail();
        loggedIn("Recruiter", recruiterEmail);
        Integer employerId = employerUsers.findByEmailIgnoreCase(recruiterEmail).orElseThrow().getId();
        int postId = NEXT_POST_ID.getAndIncrement();
        jdbc.update("INSERT INTO job_postings (employer_id, post_id, title, description, department, "
                        + "application_deadline, salary, required_skills, status, location, job_type) "
                        + "VALUES (?, ?, ?, 'Build and test internal tools', 'Engineering', ?, '60000', ?, ?, 'Montreal', 'Internship')",
                employerId, postId, title, Date.valueOf(deadline), skills, status);
        return postId;
    }

    private Integer openPosting(String title, String skills) throws Exception {
        return posting(title, skills, LocalDate.now().plusDays(30), "Open");
    }

    private ResultActions recommendations(MockHttpSession session) throws Exception {
        return mockMvc.perform(get("/api/jobs/recommendations").session(session));
    }

    private List<Integer> recommendedIds(MockHttpSession session) throws Exception {
        String body = recommendations(session).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.recommendations[*].postId");
    }

    @Test
    void needsLogin() throws Exception {
        mockMvc.perform(get("/api/jobs/recommendations"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Please sign in first."));
    }

    @Test
    void recruitersCantGetRecommendations() throws Exception {
        recommendations(loggedIn("Recruiter", uniqueEmail()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(containsString("Only job seekers")));
    }

    @Test
    void withoutAResumeAsksForOne() throws Exception {
        openPosting("Data Analyst", uniqueSkill());
        recommendations(loggedIn("Job Seeker", uniqueEmail()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("NO_RESUME"))
                .andExpect(jsonPath("$.message").value(containsString("Upload a resume")))
                .andExpect(jsonPath("$.recommendations.length()").value(0));
    }

    @Test
    void demoModeRecommendsPostingsThatShareKeywordsWithTheResume() throws Exception {
        String skill = uniqueSkill();
        Integer match = openPosting("Tools Intern", skill + ", Git");
        Integer noMatch = openPosting("Tools Intern", uniqueSkill());
        MockHttpSession session = jobSeekerWithResume("JANE DOE", "SKILLS", "- " + skill + " and Git");

        String body = recommendations(session)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("OK"))
                .andExpect(jsonPath("$.demo").value(true))
                .andExpect(jsonPath("$.notice").value(containsString("AI-generated")))
                .andReturn().getResponse().getContentAsString();

        List<Integer> ids = JsonPath.read(body, "$.recommendations[*].postId");
        assertThat(ids).contains(match).doesNotContain(noMatch);
        List<String> reason = JsonPath.read(body, "$.recommendations[?(@.postId == " + match + ")].reason");
        assertThat(reason.get(0)).startsWith("Demo match").contains(skill).contains("Git");
        List<List<String>> skills = JsonPath.read(body, "$.recommendations[?(@.postId == " + match + ")].matchedSkills");
        assertThat(skills.get(0)).containsExactly(skill, "Git");
        List<String> title = JsonPath.read(body, "$.recommendations[?(@.postId == " + match + ")].title");
        assertThat(title).containsExactly("Tools Intern");
    }

    @Test
    void profileSkillsCountToo() throws Exception {
        String skill = uniqueSkill();
        Integer match = openPosting("Support Analyst", skill);
        MockHttpSession session = jobSeekerWithResume("JANE DOE", "EXPERIENCE", "- Ran the campus help desk");
        mockMvc.perform(put("/api/profile").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"headline\":\"Student\",\"about\":\"\",\"skills\":[\"" + skill + "\"]}"))
                .andExpect(status().isOk());

        assertThat(recommendedIds(session)).contains(match);
    }

    @Test
    void closedExpiredAndAppliedPostingsAreNeverRecommended() throws Exception {
        String skill = uniqueSkill();
        Integer open = openPosting("Platform Intern", skill);
        Integer closed = posting("Platform Intern", skill, LocalDate.now().plusDays(30), "Closed");
        Integer archived = posting("Platform Intern", skill, LocalDate.now().plusDays(30), "Archived");
        Integer expired = posting("Platform Intern", skill, LocalDate.now().minusDays(1), "Open");
        Integer appliedTo = openPosting("Platform Intern", skill);
        // The deadline day itself still counts as open
        Integer lastDay = posting("Platform Intern", skill, LocalDate.now(), "Open");
        MockHttpSession session = jobSeekerWithResume("JANE DOE", "- Built tools in " + skill);

        assertThat(recommendedIds(session)).contains(open, appliedTo, lastDay)
                .doesNotContain(closed, archived, expired);

        // Applying changes the candidates, so the stored result isn't reused
        mockMvc.perform(post("/api/applications").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"postId\":" + appliedTo + "}"))
                .andExpect(status().is2xxSuccessful());
        assertThat(recommendedIds(session)).contains(open, lastDay).doesNotContain(appliedTo, closed, archived, expired);
    }

    @Test
    void noMatchesIsAnEmptyListWithAMessage() throws Exception {
        openPosting("Tools Intern", uniqueSkill());
        MockHttpSession session = jobSeekerWithResume("JANE DOE", "- Zqxvy wrbbl " + uniqueSkill());

        recommendations(session)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("NO_MATCHES"))
                .andExpect(jsonPath("$.message").value(containsString("None of the open postings")))
                .andExpect(jsonPath("$.recommendations.length()").value(0));
    }

    @Test
    void aResumeTheAiCantReadGivesAClearError() throws Exception {
        openPosting("Tools Intern", uniqueSkill());
        MockHttpSession session = loggedIn("Job Seeker", uniqueEmail());
        // An old Word .doc: it can be uploaded, but the AI features only read PDF and DOCX
        byte[] doc = { (byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0, (byte) 0xA1, (byte) 0xB1, 0x1A, (byte) 0xE1, 0 };
        mockMvc.perform(multipart("/api/resume")
                        .file(new MockMultipartFile("resume", "cv.doc", "application/msword", doc))
                        .session(session))
                .andExpect(status().isCreated());

        recommendations(session)
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.message").value(containsString("The AI job matcher works with PDF and DOCX")));
    }
}
