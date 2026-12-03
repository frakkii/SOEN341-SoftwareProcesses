# Sprint 4 Member Contributions

Started on 2026-11-26 and updated on 2026-12-03 from GitHub pull requests, branches and issues. Each member should check their own section, add anything missing (pull requests, reviews given, static analysis fixes, meetings), and fill in **Time spent**. **Planned** comes from the Sprint 4 planning meeting ([Meeting 5](../minutes/2026-11-26_meeting5_sprint4-planning.md)); the task split is in the [Sprint 4 plan](sprint_planning/Sprint4_Plan.md).

Repository: https://github.com/frakkii/SOEN341-SoftwareProcesses

For each member, list:
- Features and tasks delivered, with pull request links
- Code reviews given (pull request links): every Sprint 4 feature needs a reviewer other than its author
- Static analysis issues fixed (commit and report links)
- Tests written and acceptance tests run
- Documentation, minutes, project board work
- AI log: `AI_logs/<name>/Sprint4/`, including the Sprint 4 PDF report

## Maria-Francesca Staicu (40324837)
**Planned:** 4 hours

- Recruiter dashboard (Sprint 4 feature 4, story #191): `GET /api/recruiter/dashboard` with posting counts, applicant counts (total, new this week, awaiting review), applicants per stage, per-posting counts and recent activity, for the recruiter's own postings only and with no applicant contact details. Rebuilt Recruiter Home with six tiles, Active/Archived tabs, new and to-review badges, deadline notes, Applicants and Edit links, a pipeline card, an activity feed and empty states. Manage postings now opens a posting's edit dialog from `?edit=<id>`. Branch `feature/recruiter-dashboard`, PR [#209](https://github.com/frakkii/SOEN341-SoftwareProcesses/pull/209) (merged 2026-12-01). Closed stories #8, #9 and #191 with notes on where each part was done
- Tests: `RecruiterDashboardServiceTest` (6), 3 dashboard tests in `RecruiterControllerTests`, `recruiterDashboard.test.js` (10). All 214 unit tests pass (152 backend, 62 frontend)
- AT-34 rewritten for the dashboard and run by hand on 2026-11-26: passed ([RESULTS.md](acceptance_tests/RESULTS.md)). Merged AT-34 to AT-37 (written at the end of Sprint 3) into the acceptance test script
- AI job matching (Sprint 4 feature 6, the second AI feature, story [#215](https://github.com/frakkii/SOEN341-SoftwareProcesses/issues/215)): `GET /api/jobs/recommendations` recommends up to 5 open postings the job seeker hasn't applied to, from their current resume and profile, each with a reason and shared keywords. Claude's reply is checked before use (made-up posting ids and keywords not in the posting are dropped), the prompt treats resume and posting text as data, and results are reused for 15 minutes. A clearly labeled demo mode (keyword overlap) runs without an API key. "Recommended for you" section on the Postings page with loading, empty and error states. Moved the shared Claude call and error handling into `ClaudeCalls`, used by both AI features. PR [#211](https://github.com/frakkii/SOEN341-SoftwareProcesses/pull/211) (merged 2026-12-01)
- Tests for AI job matching: 33 backend (`JobRecommendationControllerTests`, `JobRecommendationServiceTest`, `DemoJobMatcherTest`, `ClaudeJobMatcherTest`, `AiConfigTest`) and 12 frontend (`jobRecommendations.test.js`)
- AT-38 (AI job matching) written, its issue [#216](https://github.com/frakkii/SOEN341-SoftwareProcesses/issues/216) created under story #215, and run by hand on 2026-12-03: passed in demo mode; step 7 (prompt injection) waits for a real API key ([RESULTS.md](acceptance_tests/RESULTS.md))
- Sprint 4 plan with feature status, gaps, quality work and risks: [Sprint4_Plan.md](sprint_planning/Sprint4_Plan.md). Brought up to date on 2026-12-03 in PR [#214](https://github.com/frakkii/SOEN341-SoftwareProcesses/pull/214)
- AI feature validation document (guidelines section 5.4), with both AI features documented: resume suggestions (section 1) and AI job matching (section 2): [AI_FEATURE_VALIDATION.md](ai_features/AI_FEATURE_VALIDATION.md)
- Project board: created story #215 and AT-38 issue #216 and added both to the board
- This contribution log
- Checked open PRs against each other on 2026-12-01: PR #208 and the dashboard branch merge cleanly and all tests pass together (156 backend, 65 frontend); PRs #205 and #208 conflict in 4 notification files. Recorded in the Sprint 4 plan
- Static analysis (Sprint 4 section 5.3): added PMD, SpotBugs with FindSecBugs and ESLint to a new CI job that fails on any finding. The first run found 69 issues in 17 groups (SA-01 to SA-17); fixed or resolved each one in its own commit that names the finding and links the saved report, including a possible null-pointer crash in resume upload, lost exception causes, and the CSRF finding (mitigated by the SameSite session cookie, now guarded by a test). 2 new tests. After merging `main` on 2026-12-03, fixed the build where the AI job matching refactor met the static analysis fixes, fixed SA-18 and mitigated SA-19 (both in the job matching code), and got back to 0 findings. PR [#212](https://github.com/frakkii/SOEN341-SoftwareProcesses/pull/212) (merged 2026-12-03), [documentation/static_analysis/](static_analysis/README.md)
- AI logs: `AI_logs/Francesca/Sprint4/` (task 1 recruiter dashboard and Sprint 4 docs, task 2 AI job matching, task 3 static analysis fix, plan update and AT-38)
- **Time spent:** 5 hours

## Audrey Prevost (40027535)
**Planned:** User story, database and frontend of the AI-enhanced features (feature 6) (Meeting 5, 2026-11-26)

- Tasks shifted ultimately with regard to the Ai feature. (Francesca took care of the AI feature.) I reviewed and merged several sprint 4 PR's and implemented the webpage/interface for job seeker users to view and managed their "favourited" job postings. Created the PR for it and then reviewed the issues flagged by Donald when presented in the CI tests.
- **Time spent:** approx 4 hours

## Donald Champ (40270957)
**Planned:** User story, backend of the AI-enhanced features (feature 6) (Meeting 5, 2026-11-26)

- AI resume improvement feature (story [#10](https://github.com/frakkii/SOEN341-SoftwareProcesses/issues/10)): assisted with the line-by-line AI resume suggestions, where the job seeker accepts or rejects each rewrite, fills in figures the AI can't know, downloads the improved resume and a report, or saves it as a new resume version. PR [#184](https://github.com/frakkii/SOEN341-SoftwareProcesses/pull/184) (merged 2026-11-19), building on Francesca's PR [#183](https://github.com/frakkii/SOEN341-SoftwareProcesses/pull/183)
- Code reviews: _[add pull request links]_
- Final demo video (Sprint 4 Part 1): scripted and recorded the demo video
- Checked the AI features before the final presentation (2026-12-03): updated to the latest `main`, installed the frontend tooling, confirmed the backend builds, all 193 backend and 74 frontend tests pass and lint is clean, and ran the app locally to confirm both AI features start (demo mode without an API key)
- Fixed `npm test` on Node 21+ (the script passed a folder, which newer Node treats as a file name) and replaced 3 duplicated HTML escape helpers with the shared `CC.esc` / `RC.esc`. PR [#222](https://github.com/frakkii/SOEN341-SoftwareProcesses/pull/222) (merged 2026-12-03)
- Home feed posts saved to the database (branch `feature/feed-posts`): migration `V16__create_feed_posts.sql` with a `feed_post` table, `GET/POST /api/posts` and `DELETE /api/posts/{id}` (only the author can delete), checks on post length and photos (only image data URLs, so a script or link can't be stored), and the feed now loads posts from the database between job cards, saves new posts from the composer and shows a Delete button on your own posts. Seeded 7 sample accounts (4 job seekers, 3 recruiters) that cannot log in, with 8 sample posts. 8 new backend tests (`FeedPostControllerTests`); 208 backend and 74 frontend tests pass, 0 static analysis findings. Tested by hand on local H2 and on Supabase. Likes and comments are still not saved
- AI log: `AI_logs/Donald/Sprint4/` (task 1 setup, AI check and presentation review; task 2 code fixes and feed posts)
- **Time spent:** 4 Hours

## Shanza Riasat (40337845)
**Planned:** User story, job application submission and tracking (feature 3), frontend and backend (Meeting 5, 2026-11-26)

- Real-time job seeker notifications (job seekers are notified when a new posting is added): PR [#205](https://github.com/frakkii/SOEN341-SoftwareProcesses/pull/205) (merged 2026-12-01)
- _[...]_
- **Time spent:** _[...]_

## Mario Habib (40283335)
**Planned:** User story, job search and listings (feature 2), frontend and backend (Meeting 5, 2026-11-26)

- _[...]_
- **Time spent:** _[...]_

## Hirushi Rathnayaka (40237379)
**Planned:** User story, notifications and analytics (feature 5), backend and frontend (Meeting 5, 2026-11-26)

- Wrote two team-proposed user stories with acceptance criteria and tasks: #206 (notification category preferences) and #207 (application stage durations)
- Notification category preferences (#206): per-user, per-role settings on the Notifications page, all categories on by default; turning one off stops future notifications of that type and keeps existing ones. `NotificationPreference` entity, migration `V12`, read and update endpoints
- Application stage durations (#207): each application's stage history is recorded when it is submitted and on every status change, and the dashboard shows time spent in each stage, with "History unavailable" for older applications. `ApplicationStatusHistory` entity, migration `V13`
- Tests: 4 backend and 3 frontend; full suites pass (205 backend, 77 frontend). See [CI run 47225716981](https://github.com/frakkii/SOEN341-SoftwareProcesses/actions/runs/47225716981)
- Both in PR [#208](https://github.com/frakkii/SOEN341-SoftwareProcesses/pull/208) (open draft, conflicts resolved; branch `sprint4-hiru-notifications-analytics`)
- Manually verified that Interview invitation stayed off after saving and refreshing the Notifications page.
- **Time spent:** 5 hours

## Dani Tannir (40298707)
**Planned:** User story, user authentication and profile management (feature 1), backend and maybe frontend (Meeting 5, 2026-11-26)

- Improved user authentication (feature 1) by adding password hashing for registration and login.
- Added recruiter profile editing, allowing recruiters to update and save their personal and company information.
- Improved resume management by allowing job seekers to view and restore previous resume versions.
- Added backend tests in `AuthControllerTests` and `ProfileControllerTests`.
- Tests: 190 backend and 74 frontend tests passed with no failures. Verified that the application starts successfully using a local H2 database.
- Branch `feature/profile-management`, PR [#213](https://github.com/frakkii/SOEN341-SoftwareProcesses/pull/213).
- AI log: `AI_logs/Dani/Sprint4/` (Sprint 4 PDF report covering implementation assistance, testing and troubleshooting).
- **Time spent:** 4 hours
