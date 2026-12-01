package com.example.demo.dto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

// The postings that fit a job seeker, best first, each with the reason. The Claude API's
// structured output schema is generated from this record (see ClaudeJobMatcher), so the
// descriptions below are part of the prompt.
public record JobMatches(
        @JsonPropertyDescription("The postings that are a real fit for this job seeker, best fit first. At most 5. Leave out postings that don't fit; an empty list is a valid answer.")
        List<Match> matches
) {

    public record Match(
            @JsonPropertyDescription("The posting's id, copied exactly from its id attribute in the list of postings.")
            Integer postId,

            @JsonPropertyDescription("One or two sentences, addressed to the job seeker as \"you\", on why this posting fits them. Cite only skills, experience, studies or preferences that are actually written in their resume or profile, and only requirements actually written in the posting.")
            String reason,

            @JsonPropertyDescription("Up to 6 skills or keywords, copied word for word from the posting, that the resume or profile also shows.")
            List<String> matchedSkills
    ) {
    }
}
