Task: Sprint 4 feature 4 (recruiter dashboard and job posting management): build the recruiter dashboard (story #191, frontend and backend) and start the Sprint 4 documentation (plan, AI feature validation, contribution log, acceptance test AT-34)

Date: 2026-11-26

AI Tool: Claude Code (desktop app), model Claude Opus 5.5

Purpose of AI Use: AI was used to compare the Sprint 4 guidelines with what is already on GitHub, build the part of feature 4 that was missing (the centralized recruiter dashboard from #191) with its tests, run its acceptance test in the app, and draft the Sprint 4 documents.

Chat Link or Prompt/Response: check Appendix A

AI-Suggested Content:

- A gap check of the six Sprint 4 features against `main`, open pull requests and branches. Feature 4 was mostly done in Sprint 3 (create, edit, close, archive, applicant filters, status updates), but story #191 was still open: the home page had four counters and a list of five jobs, counted archived jobs as closed, and had no pipeline or recent activity. The second required AI feature (AI job matching) and static analysis in CI were not started anywhere
- `GET /api/recruiter/dashboard` (`RecruiterDashboardService`, `RecruiterDashboardResponse`): open, closed and archived posting counts, open postings closing in 7 days, total applicants, new this week, awaiting review (still Applied), applicants per stage in stage order, per-posting counts, and the 8 latest applications or status changes. It only reads the logged-in recruiter's postings, and the activity feed has the applicant's name but no email or phone
- The counting rules are in a static `build(...)` method that takes the date and time as arguments, so they can be unit tested with fixed dates (for example "exactly 7 days ago still counts as new")
- Recruiter Home rebuilt on that endpoint: six tiles, Active/Archived tabs, new and to-review badges, deadline notes ("Closes in 3 days"), Applicants and Edit buttons, an applicant pipeline card, a recent activity feed and empty states. Display logic is in `js/recruiterDashboard.js` with no DOM code, so Node can test it
- Manage postings accepts `?edit=<id>` (opens that posting's edit dialog) and `?show=Archived`, so the dashboard's links land on the right posting
- Tests: `RecruiterDashboardServiceTest` (6), 3 endpoint tests (only own postings, empty recruiter, 401/403), `recruiterDashboard.test.js` (10)
- AT-34 rewritten for the new dashboard in the acceptance test script, `ACCEPTANCE_TESTS.md` regenerated from it
- Drafts: `Sprint4_Plan.md`, `ai_features/AI_FEATURE_VALIDATION.md`, `Sprint4_MemberContribution.md`, and a README section for the dashboard

Validation:

- All 214 unit tests pass: 152 backend, 62 frontend
- The first test run did not compile: the new test helper had the same name as one already in `RecruiterControllerTests`. The AI reused the existing helper instead
- Ran AT-34 by hand on a local in-memory H2 database with test accounts: a recruiter with 5 postings (open, closed, archived) and 6 applications in different stages, a second recruiter with a posting and an applicant, and a recruiter with nothing. Every tile matched the data; the second recruiter's posting and applicant did not appear; the API response had no applicant emails; the title and Edit links opened the right pages; the empty recruiter saw zeros and three empty messages. Also checked at phone width (375px) with no browser console errors
- Checked every statement in the AI validation document against the code (prompt, limits, error messages, test names and counts)

Decision:

- Accepted: the endpoint, the page, the `?edit=` link and all tests
- Accepted: a separate `RecruiterDashboardService` instead of adding more to `RecruiterService`, which already handles applicants and posting edits
- Accepted: not touching `JobPostingController` and `NotificationService`, because Shanza's open PR #205 changes them
- Modified: the AI's first description of Shanza's PR #205 in the contribution log was a guess from the files it changes; it was corrected from the PR's own description. Teammates' Sprint 4 responsibilities were left as "_to be agreed_" for the planning meeting instead of being guessed
- Rejected: writing Sprint 4 meeting minutes, since no Sprint 4 meeting has been recorded and minutes can't be made up

Reflection: Feature 4 looked finished, but story #191 asked for things the home page didn't do (recent activity, archived jobs separated from closed ones). Reading the story's acceptance criteria before coding showed what was missing. Keeping the counting rules in a method that takes the date as an argument made the 7-day boundary easy to test. The gap check also showed that the second AI feature and static analysis haven't been started, and those are worth far more Sprint 4 points than polishing finished features.

Responsible Person: Maria-Francesca Staicu (40324837)

Appendix A: Prompt / Response history (Prompts are paraphrased.)

Prompt 1: "git pull, then take care of the documentation side of this project and task 4 frontend and backend" (with the Sprint 4 guidelines PDF attached)

Response 1 (summary): The AI pulled `main`, read the guidelines, took "task 4" to mean feature 4 (recruiter dashboard and job posting management), and found that #191 was the missing part. It built the dashboard backend and frontend with 19 new tests, ran AT-34 in the app (passed), and wrote the Sprint 4 plan, AI feature validation document, contribution log and this AI log. It flagged three gaps for the team: AI job matching, static analysis in CI, and branch protection for code review. Acceptance: Accepted after review.
