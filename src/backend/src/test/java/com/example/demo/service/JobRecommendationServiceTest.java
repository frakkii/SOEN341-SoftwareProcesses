package com.example.demo.service;

import com.example.demo.dto.JobMatches;
import com.example.demo.dto.JobMatches.Match;
import com.example.demo.model.Application;
import com.example.demo.model.JobPosting;
import com.example.demo.model.Resume;
import com.example.demo.repository.ApplicationRepository;
import com.example.demo.repository.JobPostingRepository;
import com.example.demo.repository.PersonUserRepository;
import com.example.demo.repository.ResumeRepository;
import com.example.demo.service.JobMatcher.Candidate;
import com.example.demo.service.JobMatcher.MatchRequest;
import com.example.demo.service.JobRecommendationService.Recommendation;
import com.example.demo.service.JobRecommendationService.State;
import com.example.demo.service.JobRecommendationService.StoredRecommendations;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// The ranking rules of AI job matching, with the database and the AI replaced by mocks
class JobRecommendationServiceTest {

    private static final int PERSON = 42;

    private final ResumeRepository resumes = mock(ResumeRepository.class);
    private final JobPostingRepository postings = mock(JobPostingRepository.class);
    private final ApplicationRepository applications = mock(ApplicationRepository.class);
    private final PersonUserRepository people = mock(PersonUserRepository.class);
    private final JobMatcher matcher = mock(JobMatcher.class);
    private final JobRecommendationService service =
            new JobRecommendationService(resumes, postings, applications, people, matcher);

    @BeforeEach
    void setUp() throws IOException {
        Resume resume = new Resume(PERSON, "cv.docx", "application/octet-stream", docx("Java developer with SQL"));
        ReflectionTestUtils.setField(resume, "id", 7L);
        when(resumes.findFirstByPersonIdAndCurrentTrueOrderByUploadedAtDesc(PERSON)).thenReturn(Optional.of(resume));
        when(applications.findByPersonIdOrderByAppliedAtDesc(PERSON)).thenReturn(List.of());
        when(people.findById(PERSON)).thenReturn(Optional.empty());
        when(matcher.isDemo()).thenReturn(false);
    }

    private static byte[] docx(String text) throws IOException {
        String xml = "<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body>"
                + "<w:p><w:r><w:t>" + text + "</w:t></w:r></w:p></w:body></w:document>";
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            zip.putNextEntry(new ZipEntry("[Content_Types].xml"));
            zip.write("<Types/>".getBytes(StandardCharsets.UTF_8));
            zip.putNextEntry(new ZipEntry("word/document.xml"));
            zip.write(xml.getBytes(StandardCharsets.UTF_8));
        }
        return bytes.toByteArray();
    }

    private static JobPosting posting(int id, String title, String skills, LocalDate deadline, String status) {
        JobPosting p = new JobPosting(1, title, "Engineering", "60000", skills, "Write code for " + title,
                deadline, "Montreal", null, "Full-time");
        ReflectionTestUtils.setField(p, "id", id);
        p.setStatus(status);
        return p;
    }

    private static JobPosting open(int id, String title, String skills) {
        return posting(id, title, skills, LocalDate.now().plusDays(10), JobPosting.OPEN);
    }

    private void openPostings(JobPosting... list) {
        when(postings.findActivePostings(anyString(), anyString(), anyString(), anyString(), any()))
                .thenReturn(Arrays.asList(list));
    }

    private void aiReturns(Match... matches) {
        when(matcher.match(any())).thenReturn(new JobMatches(Arrays.asList(matches)));
    }

    private static List<Integer> ids(StoredRecommendations stored) {
        return stored.view().recommendations().stream().map(Recommendation::postId).toList();
    }

    private List<Integer> sentIds() {
        ArgumentCaptor<MatchRequest> request = ArgumentCaptor.forClass(MatchRequest.class);
        verify(matcher).match(request.capture());
        return request.getValue().candidates().stream().map(Candidate::postId).toList();
    }

    @Test
    void noResumeMeansNoAiCall() {
        when(resumes.findFirstByPersonIdAndCurrentTrueOrderByUploadedAtDesc(PERSON)).thenReturn(Optional.empty());
        openPostings(open(1, "Java Developer", "Java"));

        StoredRecommendations stored = service.recommend(PERSON, null);

        assertThat(stored.view().state()).isEqualTo(State.NO_RESUME);
        assertThat(stored.view().recommendations()).isEmpty();
        verify(matcher, never()).match(any());
    }

    @Test
    void noOpenPostingsMeansNoAiCall() {
        openPostings();

        StoredRecommendations stored = service.recommend(PERSON, null);

        assertThat(stored.view().state()).isEqualTo(State.NO_OPEN_POSTINGS);
        verify(matcher, never()).match(any());
    }

    @Test
    void closedExpiredAndAppliedPostingsAreNotSentToTheAi() {
        Application applied = new Application(PERSON, 4);
        when(applications.findByPersonIdOrderByAppliedAtDesc(PERSON)).thenReturn(List.of(applied));
        openPostings(open(1, "Java Developer", "Java"),
                posting(2, "Java Developer", "Java", LocalDate.now().plusDays(10), JobPosting.CLOSED),
                posting(3, "Java Developer", "Java", LocalDate.now().minusDays(1), JobPosting.OPEN),
                open(4, "Java Developer", "Java"),
                posting(5, "Java Developer", "Java", LocalDate.now(), JobPosting.OPEN));
        aiReturns();

        service.recommend(PERSON, null);

        assertThat(sentIds()).containsExactly(1, 5);
    }

    @Test
    void onlyAppliedPostingsLeftMeansNoOpenPostings() {
        when(applications.findByPersonIdOrderByAppliedAtDesc(PERSON)).thenReturn(List.of(new Application(PERSON, 1)));
        openPostings(open(1, "Java Developer", "Java"));

        assertThat(service.recommend(PERSON, null).view().state()).isEqualTo(State.NO_OPEN_POSTINGS);
        verify(matcher, never()).match(any());
    }

    @Test
    void idsTheAiMadeUpOrWasntGivenAreDropped() {
        openPostings(open(1, "Java Developer", "Java"), open(2, "SQL Analyst", "SQL"));
        aiReturns(new Match(999, "Not a real posting", List.of()),
                new Match(2, "You know SQL.", List.of("SQL")),
                new Match(null, "No id", List.of()),
                new Match(2, "Same posting again", List.of()),
                new Match(1, "You know Java.", List.of("Java")));

        StoredRecommendations stored = service.recommend(PERSON, null);

        assertThat(ids(stored)).containsExactly(2, 1);
        assertThat(stored.view().state()).isEqualTo(State.OK);
        assertThat(stored.view().demo()).isFalse();
        assertThat(stored.view().notice()).contains("AI-generated");
        assertThat(stored.view().recommendations().get(0).reason()).isEqualTo("You know SQL.");
        assertThat(stored.view().recommendations().get(0).title()).isEqualTo("SQL Analyst");
    }

    @Test
    void matchesWithoutAReasonAreDroppedAndLongReasonsCut() {
        openPostings(open(1, "Java Developer", "Java"), open(2, "SQL Analyst", "SQL"));
        aiReturns(new Match(1, "   ", List.of()), new Match(2, "x".repeat(1000), List.of()));

        List<Recommendation> recs = service.recommend(PERSON, null).view().recommendations();

        assertThat(recs).extracting(Recommendation::postId).containsExactly(2);
        assertThat(recs.get(0).reason()).hasSize(JobRecommendationService.MAX_REASON_CHARS).endsWith("…");
    }

    @Test
    void keywordsNotInThePostingAreDropped() {
        openPostings(open(1, "Java Developer", "Java, Spring"));
        aiReturns(new Match(1, "You know Java.", List.of("Java", "Kubernetes", "java", "Spring", "Developer")));

        assertThat(service.recommend(PERSON, null).view().recommendations().get(0).matchedSkills())
                .containsExactly("Java", "Spring", "Developer");
    }

    @Test
    void atMostFiveRecommendations() {
        JobPosting[] list = IntStream.rangeClosed(1, 8).mapToObj(i -> open(i, "Java Developer", "Java"))
                .toArray(JobPosting[]::new);
        openPostings(list);
        aiReturns(IntStream.rangeClosed(1, 8).mapToObj(i -> new Match(i, "Fits", List.of())).toArray(Match[]::new));

        assertThat(ids(service.recommend(PERSON, null))).containsExactly(1, 2, 3, 4, 5);
    }

    @Test
    void anEmptyAiAnswerMeansNoMatches() {
        openPostings(open(1, "Java Developer", "Java"));
        when(matcher.match(any())).thenReturn(new JobMatches(null));

        StoredRecommendations stored = service.recommend(PERSON, null);

        assertThat(stored.view().state()).isEqualTo(State.NO_MATCHES);
        assertThat(stored.view().message()).contains("None of the open postings");
    }

    @Test
    void withManyPostingsOnlyTheMostRelevantAreSent() {
        List<JobPosting> list = new ArrayList<>();
        for (int i = 1; i <= 40; i++) {
            // Only the oldest five mention a skill from the resume
            list.add(i <= 5 ? open(i, "Backend Developer", "Java, SQL") : open(i, "Nurse", "Patient care"));
        }
        openPostings(list.toArray(JobPosting[]::new));
        aiReturns();

        service.recommend(PERSON, null);

        List<Integer> sent = sentIds();
        assertThat(sent).hasSize(JobRecommendationService.MAX_CANDIDATES);
        assertThat(sent.subList(0, 5)).containsExactly(1, 2, 3, 4, 5);
    }

    @Test
    void theSameInputsReuseTheLastResult() {
        openPostings(open(1, "Java Developer", "Java"));
        aiReturns(new Match(1, "You know Java.", List.of()));

        StoredRecommendations first = service.recommend(PERSON, null);
        StoredRecommendations second = service.recommend(PERSON, first);

        assertThat(second).isSameAs(first);
        verify(matcher, times(1)).match(any());

        // A new posting changes the candidates, so the AI runs again
        openPostings(open(1, "Java Developer", "Java"), open(2, "SQL Analyst", "SQL"));
        service.recommend(PERSON, second);
        verify(matcher, times(2)).match(any());
    }

    @Test
    void anotherPersonsResultIsNeverReused() {
        openPostings(open(1, "Java Developer", "Java"));
        aiReturns(new Match(1, "You know Java.", List.of()));
        StoredRecommendations someoneElse = new StoredRecommendations(7, 7L, List.of(1),
                new JobMatcher.SeekerProfile(null, null, null), java.time.Instant.now(),
                new JobRecommendationService.RecommendationsView(State.OK, false, "", "", List.of()));

        assertThat(service.recommend(PERSON, someoneElse)).isNotSameAs(someoneElse);
        verify(matcher).match(any());
    }
}
