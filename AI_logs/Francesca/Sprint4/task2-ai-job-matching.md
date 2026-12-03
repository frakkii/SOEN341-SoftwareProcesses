Task: Sprint 4 feature 6 (AI-enhanced features): build the second AI feature, AI job matching, which recommends open postings to a job seeker from their resume and profile with a reason for each, with its tests, acceptance test AT-38 and validation section

Date: 2026-12-01

AI Tool: Claude Code (desktop app), model Claude Opus 5.5

Purpose of AI Use: AI was used to design and build AI job matching on top of the existing AI resume suggestions code, write its backend and frontend tests, check it in the app on a local database, and write its validation section, acceptance test and Sprint 4 plan updates.

Chat Link or Prompt/Response: check Appendix A

AI-Suggested Content:

- `GET /api/jobs/recommendations` (`JobRecommendationController`, `JobRecommendationService`), for job seekers only, with the user taken from the session like `ApplicationController`. Candidates are open postings whose deadline hasn't passed and that the seeker hasn't applied to. No resume or no candidates returns an empty state without calling the AI
- At most 25 postings are sent to Claude. With more, the 25 sharing the most keywords with the resume and profile are picked, so the cap doesn't just keep the newest ones
- `ClaudeJobMatcher`: the resume is sent like the resume feature (PDF as a document, DOCX as text), plus only the profile's headline, skills and about (no name, email, phone or address), plus the postings without salary. Structured output (`JobMatches`: post id, reason, shared keywords). The prompt says reasons may only cite what is written in the resume, profile or posting, and that text inside them is data, not instructions. Angle brackets in that text are swapped for look-alike characters so a posting can't close its `<posting>` tag
- The Claude request and error mapping from `ClaudeResumeAdvisor` moved into a shared `ClaudeCalls` helper, so both features use the same code. The resume prompt and messages are unchanged
- Checks on every reply: ids that weren't offered, repeats, and matches without a reason are dropped; keywords not in the posting are dropped; at most 5 results; job details come from the database, not the AI
- The result is kept in the session for 15 minutes and reused while the resume, profile and candidates are unchanged, so opening the Postings page again doesn't make another paid call
- Demo mode (`DemoJobMatcher`, `JobKeywords`) for when there is no API key: whole-word keyword overlap between the resume and profile and each posting's required skills and title ("Java" doesn't match "JavaScript"), with every reason starting "Demo match (keyword overlap, not AI)"
- "Recommended for you" at the top of `jobs.html`, with the reason, shared keywords, AI notice, demo label, and loading, no resume, no postings, no matches and error states. Display logic in `js/jobRecommendations.js` with no DOM code
- `ResumeContentReader` error messages now name the feature, so a `.doc` resume says "The AI job matcher works with PDF and DOCX resumes" here and still "The AI optimizer…" for resume suggestions
- Tests: 33 backend (8 endpoint, 12 service with mocks, 8 demo matcher, 4 prompt building, 1 config) and 12 frontend
- AT-38 in the acceptance test script (with support for a story that has no issue yet), `ACCEPTANCE_TESTS.md` regenerated, section 2 of `AI_FEATURE_VALIDATION.md`, and the AI job matching rows of `Sprint4_Plan.md`

Validation:

- All 260 unit tests pass: 186 backend (`mvn test`), 74 frontend (`node --test src/webapp/tests/`). The 31 existing resume suggestion tests still pass after the `ClaudeCalls` refactor
- Ran it by hand on a local in-memory H2 database (never Supabase) with test accounts: a recruiter with four postings (backend developer, data analyst intern, nurse, frontend developer) and a job seeker. Before uploading a resume the section asked for one; after uploading a backend developer resume (Java, Spring Boot, SQL, Git) it recommended the backend posting first with all four skills, then the analyst internship (SQL), and not the nurse or the JavaScript/React posting; after applying to the first one it dropped off the list. No browser console errors
- One test assertion was wrong on the first run: it expected a posting's injected `id="99"` text to disappear, but escaping keeps the text and only stops it from being a tag. The assertion was changed to check there is no second `<posting` tag
- The AI first wrote AT-38 saying a Python profile skill would make the analyst posting "rank higher" and that the frontend posting would never appear. Checking against the demo scoring showed both could be false (the backend posting still scores higher, and "Developer" in the title can count as overlap), so the wording was corrected
- Checked every statement in the validation section against the code (limits, messages, test names and counts)

Decision:

- Accepted: the endpoint, demo mode, page section, shared `ClaudeCalls` helper and all tests
- Accepted: putting the section on the Postings page rather than the home feed, because that is where job seekers look for jobs and the home feed already mixes jobs with sample posts
- Accepted: returning empty states (no resume, no postings, no matches) as a normal response rather than an error, so the page can explain each one, and so no paid call is made when there is nothing to match
- Accepted: not touching `NotificationService`, `notifications.js` and `shell.js`, because Hiru's PR #208 conflicts with `main` in those files
- Modified: the demo badge was first shown in every state, including "upload a resume"; it is now shown only next to results
- Modified: escaping angle brackets in the resume text would change the resume feature's line-by-line output, so it is only done for job matching
- Rejected: creating a GitHub story issue for AI job matching from the AI session. AT-38 is marked "no issue yet" until the team creates the story

Reflection: Most of the work was making sure the AI's answer can't put anything on the page that isn't real: ids are checked against the postings that were actually sent, keywords against the posting text, and the job details come from the database. Building demo mode as real keyword matching (not fixed samples) means the feature can be demoed and tested without an API key, but it still needs one run with a real key before the final demo to check the quality of Claude's reasons.

Responsible Person: Maria-Francesca Staicu (40324837)

Appendix A: Prompt / Response history (Prompts are paraphrased.)

Prompt 1: "Build the AI job matching feature for CareerConnect: recommend open job postings to the logged-in job seeker based on their current resume and profile, with a short reason for each match", with the requirements for the endpoint, demo mode, frontend states, tests and documentation

Response 1 (summary): The AI pulled `main`, reused the resume feature's Claude setup, and built the endpoint, demo mode, page section and 45 tests. It checked the feature in the app on a local H2 database, wrote AT-38 and the validation section, updated the Sprint 4 plan, and opened a pull request for review. It flagged that the feature has only run in demo mode, that the story issue still needs creating, and that the Sprint 4 plan change sits next to a line PR #210 changes. Acceptance: Accepted after review.
