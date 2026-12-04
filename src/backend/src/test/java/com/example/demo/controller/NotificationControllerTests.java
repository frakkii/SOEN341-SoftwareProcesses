package com.example.demo.controller;

import com.example.demo.service.NotificationService;
import com.example.demo.service.DeadlineReminderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.MockMvc;

import java.sql.Date;
import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class NotificationControllerTests {

    private static final AtomicInteger NEXT_POST_ID = new AtomicInteger(9000);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private NotificationService notifications;

    @Autowired
    private DeadlineReminderService deadlineReminders;

    @Autowired
    private JdbcTemplate jdbc;

    private MockHttpSession loggedInJobSeeker() throws Exception {
        String email = "notify-" + UUID.randomUUID() + "@example.com";
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"Job Seeker\",\"name\":\"Jane\",\"surname\":\"Doe\","
                                + "\"email\":\"" + email + "\",\"password\":\"secret123\","
                                + "\"phone\":\"514-555-1234\",\"address\":\"1455 De Maisonneuve Blvd W\","
                                + "\"city\":\"Montreal\",\"provinceState\":\"Quebec\",\"country\":\"Canada\","
                                + "\"postalCodeZip\":\"H3G 1M8\"}"))
                .andExpect(status().isOk());

        return (MockHttpSession) mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"secret123\"}"))
                .andExpect(status().isOk())
                .andReturn()
                .getRequest()
                .getSession();
    }

    private MockHttpSession loggedInRecruiter() throws Exception {
        String email = "recruiter-" + UUID.randomUUID() + "@example.com";
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"Recruiter\",\"name\":\"Riley\",\"surname\":\"Recruiter\","
                                + "\"companyName\":\"Acme\",\"email\":\"" + email + "\","
                                + "\"password\":\"secret123\",\"phone\":\"514-555-1234\","
                                + "\"address\":\"1455 De Maisonneuve Blvd W\",\"city\":\"Montreal\","
                                + "\"provinceState\":\"Quebec\",\"country\":\"Canada\","
                                + "\"postalCodeZip\":\"H3G 1M8\"}"))
                .andExpect(status().isOk());

        return (MockHttpSession) mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"secret123\"}"))
                .andExpect(status().isOk())
                .andReturn()
                .getRequest()
                .getSession();
    }

    private int insertSavedPosting(Integer personId, Integer employerId, LocalDate deadline) {
        int postId = NEXT_POST_ID.getAndIncrement();
        jdbc.update("INSERT INTO job_postings (employer_id, post_id, title, description, department, "
                        + "application_deadline, salary, required_skills, status) "
                        + "VALUES (?, ?, 'Saved posting', 'Description', 'Engineering', ?, '60000', 'Java', 'Open')",
                employerId, postId, Date.valueOf(deadline));
        jdbc.update("INSERT INTO fav_postings (person_id, post_id, status) VALUES (?, ?, TRUE)",
                personId, postId);
        return postId;
    }

    @Test
    void userCanListFilterAndMarkOnlyTheirOwnNotificationsRead() throws Exception {
        MockHttpSession session = loggedInJobSeeker();
        Integer userId = (Integer) session.getAttribute(AuthController.SESSION_USER_ID);
        notifications.create("Job Seeker", userId, "Interview update", "Your application changed.",
                NotificationService.APPLICATION_STATUS_UPDATED, "/applications.html", null);

        String listResponse = mockMvc.perform(get("/api/notifications").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Interview update"))
                .andExpect(jsonPath("$[0].read").value(false))
                .andReturn().getResponse().getContentAsString();

        mockMvc.perform(get("/api/notifications").param("unreadOnly", "true").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/notifications/unread-count").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1));
        Number notificationId = com.jayway.jsonpath.JsonPath.read(listResponse, "$[0].id");
        long id = notificationId.longValue();

        mockMvc.perform(patch("/api/notifications/{id}/read", id).session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read").value(true))
                .andExpect(jsonPath("$.readAt").isNotEmpty());

        mockMvc.perform(get("/api/notifications/unread-count").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(0));
    }

    @Test
    void notificationEndpointsRequireLogin() throws Exception {
        mockMvc.perform(get("/api/notifications"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/notifications/stream"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/notifications/preferences"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/notifications/preferences")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[]"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void notificationPreferencesDefaultOnAndAreLimitedToTheSignedInRole() throws Exception {
        MockHttpSession seeker = loggedInJobSeeker();
        mockMvc.perform(get("/api/notifications/preferences").session(seeker))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].type").value(NotificationService.APPLICATION_STATUS_UPDATED))
                .andExpect(jsonPath("$[0].enabled").value(true))
                .andExpect(jsonPath("$[1].type").value(NotificationService.INTERVIEW_INVITATION))
                .andExpect(jsonPath("$[1].enabled").value(true))
                .andExpect(jsonPath("$[2].type").value(NotificationService.DEADLINE_REMINDER))
                .andExpect(jsonPath("$[2].enabled").value(true))
                .andExpect(jsonPath("$[3].type").value(NotificationService.NEW_JOB_POSTING))
                .andExpect(jsonPath("$[3].enabled").value(true));

        MockHttpSession recruiter = loggedInRecruiter();
        mockMvc.perform(get("/api/notifications/preferences").session(recruiter))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value(NotificationService.NEW_APPLICATION))
                .andExpect(jsonPath("$[0].enabled").value(true));

        mockMvc.perform(put("/api/notifications/preferences")
                        .session(recruiter)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"type\":\"APPLICATION_STATUS_UPDATED\",\"enabled\":false}]"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void disablingCategoryPreservesExistingNotificationsAndOnlyAffectsThatUser() throws Exception {
        MockHttpSession owner = loggedInJobSeeker();
        Integer ownerId = (Integer) owner.getAttribute(AuthController.SESSION_USER_ID);
        notifications.create("Job Seeker", ownerId, "Already received", "Existing update.",
                NotificationService.APPLICATION_STATUS_UPDATED, null, null).orElseThrow();

        mockMvc.perform(put("/api/notifications/preferences")
                        .session(owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"type\":\"APPLICATION_STATUS_UPDATED\",\"enabled\":false}]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].enabled").value(false))
                .andExpect(jsonPath("$[1].enabled").value(true));

        org.assertj.core.api.Assertions.assertThat(notifications.create(
                "Job Seeker", ownerId, "Future update", "Should be suppressed.",
                NotificationService.APPLICATION_STATUS_UPDATED, null, null)).isEmpty();
        mockMvc.perform(get("/api/notifications").session(owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Already received"));

        MockHttpSession anotherUser = loggedInJobSeeker();
        Integer anotherUserId = (Integer) anotherUser.getAttribute(AuthController.SESSION_USER_ID);
        org.assertj.core.api.Assertions.assertThat(notifications.create(
                "Job Seeker", anotherUserId, "Their update", "Still enabled.",
                NotificationService.APPLICATION_STATUS_UPDATED, null, null)).isPresent();
        mockMvc.perform(get("/api/notifications/preferences").session(anotherUser))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].enabled").value(true));
    }

    @Test
    void disabledPreferencesSuppressRecruiterStatusAndNewPostingEvents() throws Exception {
        MockHttpSession seeker = loggedInJobSeeker();
        MockHttpSession recruiter = loggedInRecruiter();
        mockMvc.perform(put("/api/notifications/preferences")
                        .session(seeker)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"type\":\"INTERVIEW_INVITATION\",\"enabled\":false},"
                                + "{\"type\":\"NEW_JOB_POSTING\",\"enabled\":false}]"))
                .andExpect(status().isOk());

        String posting = mockMvc.perform(post("/api/postings/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"QA Tester\",\"department\":\"Engineering\",\"salary\":\"$60k\","
                                + "\"requiredSkills\":\"Selenium\",\"description\":\"Test things\","
                                + "\"location\":\"Montreal, QC\","
                                + "\"applicationDeadline\":\"" + LocalDate.now().plusDays(14) + "\"}")
                        .session(recruiter))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Integer postId = com.jayway.jsonpath.JsonPath.read(posting, "$.postId");

        mockMvc.perform(multipart("/api/resume")
                        .file(new MockMultipartFile("resume", "cv.pdf", "application/pdf",
                                ResumeControllerTests.contents("cv.pdf", "my resume")))
                        .session(seeker))
                .andExpect(status().isCreated());
        String application = mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"postId\":" + postId + "}")
                        .session(seeker))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number applicationId = com.jayway.jsonpath.JsonPath.read(application, "$.application.id");

        mockMvc.perform(patch("/api/recruiter/applications/" + applicationId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"UNDER_REVIEW\"}")
                        .session(recruiter))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/recruiter/applications/" + applicationId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INTERVIEW\"}")
                        .session(recruiter))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/notifications").session(seeker))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value(NotificationService.APPLICATION_STATUS_UPDATED));
    }

    @Test
    void userCannotMarkAnotherUsersNotificationRead() throws Exception {
        MockHttpSession ownerSession = loggedInJobSeeker();
        Integer ownerId = (Integer) ownerSession.getAttribute(AuthController.SESSION_USER_ID);
        Long notificationId = notifications.create("Job Seeker", ownerId, "Private", "Private message.",
                NotificationService.APPLICATION_STATUS_UPDATED, null, null).orElseThrow().getId();
        MockHttpSession anotherSession = loggedInJobSeeker();

        mockMvc.perform(patch("/api/notifications/{id}/read", notificationId).session(anotherSession))
                .andExpect(status().isNotFound());
    }

    @Test
    void savedPostingNearDeadlineGetsOneReminderEvenWhenSchedulerRunsTwice() throws Exception {
        MockHttpSession seeker = loggedInJobSeeker();
        Integer personId = (Integer) seeker.getAttribute(AuthController.SESSION_USER_ID);
        MockHttpSession recruiter = loggedInRecruiter();
        Integer employerId = (Integer) recruiter.getAttribute(AuthController.SESSION_USER_ID);
        insertSavedPosting(personId, employerId, LocalDate.now().plusDays(1));

        deadlineReminders.createUpcomingDeadlineReminders();
        deadlineReminders.createUpcomingDeadlineReminders();

        var result = notifications.list("Job Seeker", personId, false);
        org.assertj.core.api.Assertions.assertThat(result)
                .filteredOn(notification -> notification.type().equals(NotificationService.DEADLINE_REMINDER))
                .hasSize(1);
    }

    @Test
    void savingPostingPersistsItAndMakesItEligibleForDeadlineReminder() throws Exception {
        MockHttpSession seeker = loggedInJobSeeker();
        Integer personId = (Integer) seeker.getAttribute(AuthController.SESSION_USER_ID);
        MockHttpSession recruiter = loggedInRecruiter();
        Integer employerId = (Integer) recruiter.getAttribute(AuthController.SESSION_USER_ID);
        int postId = insertSavedPosting(personId, employerId, LocalDate.now());
        jdbc.update("DELETE FROM fav_postings WHERE person_id = ? AND post_id = ?", personId, postId);

        mockMvc.perform(get("/api/jobs/saved").session(seeker))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(put("/api/jobs/{id}/saved", postId).session(seeker))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saved").value(true));
        mockMvc.perform(put("/api/jobs/{id}/saved", postId).session(seeker))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/jobs/saved").session(seeker))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0]").value(postId));
        org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM fav_postings WHERE person_id = ? AND post_id = ? AND status = TRUE",
                Integer.class, personId, postId)).isEqualTo(1);

        org.assertj.core.api.Assertions.assertThat(notifications.list("Job Seeker", personId, false))
                .filteredOn(notification -> notification.type().equals(NotificationService.DEADLINE_REMINDER))
                .hasSize(1);

        mockMvc.perform(delete("/api/jobs/{id}/saved", postId).session(seeker))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saved").value(false));
        mockMvc.perform(get("/api/jobs/saved").session(seeker))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void expiredDeadlinesAreIgnoredAndRemindersStayWithTheSavedJobOwner() throws Exception {
        MockHttpSession ownerSession = loggedInJobSeeker();
        Integer ownerId = (Integer) ownerSession.getAttribute(AuthController.SESSION_USER_ID);
        MockHttpSession anotherSession = loggedInJobSeeker();
        Integer anotherUserId = (Integer) anotherSession.getAttribute(AuthController.SESSION_USER_ID);
        MockHttpSession recruiter = loggedInRecruiter();
        Integer employerId = (Integer) recruiter.getAttribute(AuthController.SESSION_USER_ID);

        insertSavedPosting(ownerId, employerId, LocalDate.now().plusDays(1));
        insertSavedPosting(ownerId, employerId, LocalDate.now().minusDays(1));

        deadlineReminders.createUpcomingDeadlineReminders();

        var ownerNotifications = notifications.list("Job Seeker", ownerId, false);
        org.assertj.core.api.Assertions.assertThat(ownerNotifications)
                .filteredOn(notification -> notification.type().equals(NotificationService.DEADLINE_REMINDER))
                .hasSize(1)
                .allSatisfy(notification ->
                        org.assertj.core.api.Assertions.assertThat(notification.message())
                                .contains("Saved posting")
                                .contains(LocalDate.now().plusDays(1).toString()));
        org.assertj.core.api.Assertions.assertThat(notifications.list("Job Seeker", anotherUserId, false))
                .noneMatch(notification -> notification.type().equals(NotificationService.DEADLINE_REMINDER));
    }

    @Test
    void newPostingNotifiesEveryJobSeekerAndNoRecruiters() throws Exception {
        MockHttpSession firstSeeker = loggedInJobSeeker();
        MockHttpSession secondSeeker = loggedInJobSeeker();
        MockHttpSession recruiter = loggedInRecruiter();
        int eligibleSeekerCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM person_user p WHERE NOT EXISTS (SELECT 1 FROM notification_preference np "
                        + "WHERE np.recipient_role = 'Job Seeker' AND np.recipient_id = p.person_id "
                        + "AND np.type = ? AND np.enabled = FALSE)",
                Integer.class, NotificationService.NEW_JOB_POSTING);
        MvcResult notificationStream = mockMvc.perform(get("/api/notifications/stream").session(firstSeeker))
                .andExpect(request().asyncStarted())
                .andReturn();

        String posting = mockMvc.perform(post("/api/postings/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Data Analyst\",\"department\":\"Analytics\",\"salary\":\"$80k\","
                                + "\"requiredSkills\":\"SQL\",\"description\":\"Analyze data\","
                                + "\"applicationDeadline\":\"" + LocalDate.now().plusDays(14) + "\"}")
                        .session(recruiter))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notifiedJobSeekers").value(eligibleSeekerCount))
                .andReturn().getResponse().getContentAsString();
        Integer postId = com.jayway.jsonpath.JsonPath.read(posting, "$.postId");

        for (MockHttpSession seeker : new MockHttpSession[] {firstSeeker, secondSeeker}) {
            mockMvc.perform(get("/api/notifications").session(seeker))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].type").value(NotificationService.NEW_JOB_POSTING))
                    .andExpect(jsonPath("$[0].title").value("New job posted: Data Analyst"))
                    .andExpect(jsonPath("$[0].message").value(
                            "Applications are open until " + LocalDate.now().plusDays(14) + "."))
                    .andExpect(jsonPath("$[0].link").value("/job.html?id=" + postId))
                    .andExpect(jsonPath("$[0].read").value(false));
        }
        org.assertj.core.api.Assertions.assertThat(notificationStream.getResponse().getContentAsString())
                    .contains("event:notification")
                    .contains("New job posted: Data Analyst");

        mockMvc.perform(get("/api/notifications").session(recruiter))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // Uses the types the notifications page knows; it hides any other type
    @Test
    void applyingAndStatusChangesNotifyTheRightUserWithTheTypesThePageShows() throws Exception {
        MockHttpSession recruiter = loggedInRecruiter();
        MockHttpSession otherRecruiter = loggedInRecruiter();
        MockHttpSession seeker = loggedInJobSeeker();

        String posting = mockMvc.perform(post("/api/postings/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"QA Tester\",\"department\":\"Engineering\",\"salary\":\"$60k\","
                                + "\"requiredSkills\":\"Selenium\",\"description\":\"Test things\","
                                + "\"location\":\"Montreal, QC\","
                                + "\"applicationDeadline\":\"" + LocalDate.now().plusDays(14) + "\"}")
                        .session(recruiter))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Integer postId = com.jayway.jsonpath.JsonPath.read(posting, "$.postId");

        mockMvc.perform(multipart("/api/resume")
                        .file(new MockMultipartFile("resume", "cv.pdf", "application/pdf",
                                ResumeControllerTests.contents("cv.pdf", "my resume")))
                        .session(seeker))
                .andExpect(status().isCreated());
        String application = mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"postId\":" + postId + "}")
                        .session(seeker))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number applicationId = com.jayway.jsonpath.JsonPath.read(application, "$.application.id");

        mockMvc.perform(get("/api/notifications").session(recruiter))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value(NotificationService.NEW_APPLICATION))
                .andExpect(jsonPath("$[0].message").value("A candidate applied to QA Tester."));
        mockMvc.perform(get("/api/notifications").session(otherRecruiter))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        for (String next : new String[] {"UNDER_REVIEW", "INTERVIEW"}) {
            mockMvc.perform(patch("/api/recruiter/applications/" + applicationId + "/status")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":\"" + next + "\"}")
                            .session(recruiter))
                    .andExpect(status().isOk());
        }

        // Newest first: the interview invitation, then the status update
        mockMvc.perform(get("/api/notifications").session(seeker))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].type").value(NotificationService.INTERVIEW_INVITATION))
                .andExpect(jsonPath("$[0].message").value("You have been invited to an interview for QA Tester."))
                .andExpect(jsonPath("$[1].type").value(NotificationService.APPLICATION_STATUS_UPDATED))
                .andExpect(jsonPath("$[1].message").value("Your application for QA Tester is now Under Review."));
    }
}
