package com.example.demo.service;

import com.example.demo.dto.JobMatches;
import com.example.demo.dto.JobMatches.Match;
import com.example.demo.service.JobMatcher.Candidate;
import com.example.demo.service.JobMatcher.MatchRequest;
import com.example.demo.service.JobMatcher.SeekerProfile;
import com.example.demo.service.ResumeAdvisor.ResumeContent;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// Demo mode's keyword matching (JobKeywords and DemoJobMatcher)
class DemoJobMatcherTest {

    private static final SeekerProfile NO_PROFILE = new SeekerProfile(null, null, null);

    private static Candidate posting(int id, String title, String skills) {
        return new Candidate(id, title, "Acme", "Montreal", "Technology", "Full-time", skills, "Description");
    }

    private static JobMatches match(String resume, SeekerProfile profile, Candidate... postings) {
        return new DemoJobMatcher().match(new MatchRequest(ResumeContent.ofText("cv.docx", resume), resume,
                profile, List.of(postings)));
    }

    @Test
    void skillsMatchWholeWordsOnly() {
        String resume = "javascript, c++ and react native";
        assertThat(JobKeywords.overlap(resume, posting(1, "Dev", "Java, C++, C, React")).skills())
                .containsExactly("C++", "React");
        assertThat(JobKeywords.contains("built apps in c# and .net", "C#")).isTrue();
        assertThat(JobKeywords.contains("built apps in c# and .net", "C")).isFalse();
    }

    @Test
    void titleWordsCountButSeniorityWordsDont() {
        JobKeywords.Overlap overlap = JobKeywords.overlap("junior data analyst intern", posting(1, "Junior Data Analyst Intern", ""));
        assertThat(overlap.titleWords()).containsExactly("Data", "Analyst");
        assertThat(overlap.skills()).isEmpty();
    }

    @Test
    void ranksByHowManyKeywordsAreShared() {
        JobMatches matches = match("Java, SQL and Git on a team project",
                NO_PROFILE,
                posting(1, "Cook", "Cooking"),
                posting(2, "Backend Developer", "Java"),
                posting(3, "Backend Developer", "Java, SQL, Git"));

        assertThat(matches.matches()).extracting(Match::postId).containsExactly(3, 2);
        assertThat(matches.matches().get(0).matchedSkills()).containsExactly("Java", "SQL", "Git");
    }

    @Test
    void theReasonNamesOnlySharedKeywordsAndSaysItIsADemo() {
        Match match = match("I know Python", NO_PROFILE, posting(1, "Python Analyst", "Python, Excel")).matches().get(0);

        assertThat(match.reason())
                .startsWith(DemoJobMatcher.PREFIX)
                .contains("“Python”")
                .doesNotContain("Excel")
                .doesNotContain("Analyst");
    }

    @Test
    void profileSkillsAreUsedToo() {
        JobMatches matches = match("", new SeekerProfile("Student", "Figma,UX research", null),
                posting(1, "Designer", "Figma"));

        assertThat(matches.matches()).extracting(Match::postId).containsExactly(1);
    }

    @Test
    void nothingSharedMeansNoMatches() {
        assertThat(match("Gardening and pottery", NO_PROFILE, posting(1, "Java Developer", "Java")).matches()).isEmpty();
        assertThat(match("", NO_PROFILE, posting(1, "Java Developer", "Java")).matches()).isEmpty();
    }

    @Test
    void atMostFiveMatches() {
        Candidate[] postings = new Candidate[8];
        for (int i = 0; i < postings.length; i++) {
            postings[i] = posting(i + 1, "Developer", "Java");
        }
        assertThat(match("Java", NO_PROFILE, postings).matches()).hasSize(JobRecommendationService.MAX_RECOMMENDATIONS);
    }

    @Test
    void isLabelledAsDemo() {
        assertThat(new DemoJobMatcher().isDemo()).isTrue();
    }
}
