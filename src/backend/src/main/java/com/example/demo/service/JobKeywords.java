package com.example.demo.service;

import com.example.demo.service.JobMatcher.Candidate;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

// Keyword overlap between a job seeker's resume and profile and one posting. Demo mode ranks
// with it, and with a real API key it picks which postings are sent to the AI when there are
// more than the cap.
final class JobKeywords {

    // Words in job titles that say nothing about the work itself
    private static final Set<String> TITLE_NOISE = Set.of(
            "junior", "senior", "intern", "internship", "co-op", "coop", "lead", "associate", "assistant",
            "entry", "level", "student", "graduate", "grad", "new", "staff", "principal", "head", "chief",
            "full", "part", "time", "contract", "remote", "hybrid", "summer", "fall", "winter", "spring",
            "with", "and", "the", "for", "from");
    private static final Pattern SKILL_SEPARATOR = Pattern.compile("[,;/|\\n]+");
    private static final Pattern WORD_SEPARATOR = Pattern.compile("[^\\p{L}\\p{N}+#.-]+");
    // A letter, digit, + or # right before or after a keyword means it's part of a longer word
    // ("Java" is not in "JavaScript"; "C" is not in "C++")
    private static final String EDGE = "[\\p{L}\\p{N}+#]";

    // Skills from the posting's required skills, and words from its title, that the seeker's text
    // also contains; each in the posting's own spelling
    record Overlap(List<String> skills, List<String> titleWords) {
        int score() {
            return 2 * skills.size() + titleWords.size();
        }

        boolean isEmpty() {
            return skills.isEmpty() && titleWords.isEmpty();
        }
    }

    private JobKeywords() {
    }

    static Overlap overlap(String seekerText, Candidate posting) {
        String seeker = seekerText == null ? "" : seekerText.toLowerCase(Locale.ROOT);
        List<String> skills = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (String raw : SKILL_SEPARATOR.split(posting.requiredSkills() == null ? "" : posting.requiredSkills())) {
            String skill = raw.strip();
            if (skill.length() >= 1 && skill.length() <= 40 && seen.add(skill.toLowerCase(Locale.ROOT))
                    && contains(seeker, skill)) {
                skills.add(skill);
            }
        }
        List<String> titleWords = new ArrayList<>();
        for (String raw : WORD_SEPARATOR.split(posting.title() == null ? "" : posting.title())) {
            String word = raw.replaceAll("^[.-]+|[.-]+$", "");
            String lower = word.toLowerCase(Locale.ROOT);
            if (word.length() >= 3 && !TITLE_NOISE.contains(lower) && seen.add(lower) && contains(seeker, word)) {
                titleWords.add(word);
            }
        }
        return new Overlap(List.copyOf(skills), List.copyOf(titleWords));
    }

    // Whole-word match ignoring case; text must already be lower case
    static boolean contains(String lowerText, String keyword) {
        String k = keyword.strip().toLowerCase(Locale.ROOT);
        if (k.isEmpty()) {
            return false;
        }
        return Pattern.compile("(?<!" + EDGE + ")" + Pattern.quote(k) + "(?!" + EDGE + ")").matcher(lowerText).find();
    }
}
