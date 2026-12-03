package com.example.demo.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class FeedPostControllerTests {

    // A 1x1 PNG
    private static final String TINY_PNG = "data:image/png;base64,"
            + "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg==";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    private MockHttpSession register(String role, String extra) throws Exception {
        String email = "feed-" + UUID.randomUUID() + "@example.com";
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"" + role + "\",\"name\":\"Jane\",\"surname\":\"Doe\"," + extra
                                + "\"email\":\"" + email + "\",\"password\":\"secret123\","
                                + "\"phone\":\"514-555-1234\",\"address\":\"1455 De Maisonneuve Blvd W\","
                                + "\"city\":\"Montreal\",\"provinceState\":\"Quebec\",\"country\":\"Canada\","
                                + "\"postalCodeZip\":\"H3G 1M8\"}"))
                .andExpect(status().isOk());
        return login(email, "secret123");
    }

    private MockHttpSession login(String email, String password) throws Exception {
        return (MockHttpSession) mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession();
    }

    private MockHttpSession jobSeeker() throws Exception {
        return register("Job Seeker", "");
    }

    private MockHttpSession recruiter() throws Exception {
        return register("Recruiter", "\"companyName\":\"Acme\",");
    }

    private long createPost(MockHttpSession session, String json) throws Exception {
        String body = mockMvc.perform(post("/api/posts").session(session)
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    @Test
    void signedOutUsersCannotReadOrPost() throws Exception {
        mockMvc.perform(get("/api/posts")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/posts").contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"Hi\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void sampleAccountsAndPostsAreSeeded() throws Exception {
        Integer seeded = jdbc.queryForObject("SELECT COUNT(*) FROM feed_post", Integer.class);
        assertThat(seeded).isGreaterThanOrEqualTo(8);

        mockMvc.perform(get("/api/posts").session(jobSeeker()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].authorName", hasItem("Sofia Marchetti")))
                .andExpect(jsonPath("$[*].authorHeadline", hasItem("Recruiter at Lumen Labs")))
                .andExpect(jsonPath("$[*].authorName", hasItem("Dev Patel")))
                .andExpect(jsonPath("$[*].event.title", hasItem("Free CV review night")));
    }

    @Test
    void sampleAccountsCannotLogIn() throws Exception {
        for (String password : List.of("sample-account-no-login", "{pbkdf2}sample-account-no-login", "")) {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"sofia.marchetti@example.com\",\"password\":\"" + password + "\"}"))
                    .andExpect(status().is4xxClientError());
        }
    }

    @Test
    void aSavedPostIsListedForEveryoneAndMarkedAsMineForItsAuthor() throws Exception {
        MockHttpSession author = jobSeeker();
        long id = createPost(author, "{\"text\":\"  Looking for a study group for interviews  \",\"jobLead\":true}");

        Integer rows = jdbc.queryForObject("SELECT COUNT(*) FROM feed_post WHERE id = ?", Integer.class, id);
        assertThat(rows).isEqualTo(1);

        mockMvc.perform(get("/api/posts").session(author))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].text").value("Looking for a study group for interviews"))
                .andExpect(jsonPath("$[0].authorName").value("Jane Doe"))
                .andExpect(jsonPath("$[0].authorHeadline").value("Job seeker"))
                .andExpect(jsonPath("$[0].jobLead").value(true))
                .andExpect(jsonPath("$[0].mine").value(true));

        mockMvc.perform(get("/api/posts").session(jobSeeker()))
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].mine").value(false));
    }

    @Test
    void recruitersCanPostAndShowTheirCompany() throws Exception {
        MockHttpSession session = recruiter();
        mockMvc.perform(post("/api/posts").session(session)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"We're hiring interns\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.authorRole").value("Recruiter"))
                .andExpect(jsonPath("$.authorHeadline").value("Recruiter at Acme"))
                .andExpect(jsonPath("$.mine").value(true));
    }

    @Test
    void aPostCanHaveAnImage() throws Exception {
        mockMvc.perform(post("/api/posts").session(jobSeeker())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"My new desk setup\",\"image\":\"" + TINY_PNG + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.image").value(TINY_PNG));
    }

    @Test
    void invalidPostsAreRefused() throws Exception {
        MockHttpSession session = jobSeeker();
        for (String json : List.of(
                "{\"text\":\"   \"}",
                "{}",
                "{\"text\":\"" + "a".repeat(2001) + "\"}",
                "{\"text\":\"Hi\",\"image\":\"javascript:alert(1)\"}",
                "{\"text\":\"Hi\",\"image\":\"data:text/html;base64,PHNjcmlwdD4=\"}",
                "{\"text\":\"Hi\",\"image\":\"data:image/png;base64,abc\\\" onerror=\\\"alert(1)\"}")) {
            mockMvc.perform(post("/api/posts").session(session)
                            .contentType(MediaType.APPLICATION_JSON).content(json))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void onlyTheAuthorCanDeleteAPost() throws Exception {
        MockHttpSession author = jobSeeker();
        long id = createPost(author, "{\"text\":\"Temporary post\"}");

        mockMvc.perform(delete("/api/posts/" + id).session(jobSeeker())).andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/posts/" + id).session(recruiter())).andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/posts/" + id).session(author)).andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/posts/" + id).session(author)).andExpect(status().isNotFound());
    }
}
