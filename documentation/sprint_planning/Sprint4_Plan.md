# Sprint 4 Plan

**Team:** DASM (CareerConnect)   
We plan Sprint 4 the same way as Sprint 3 (as the Sprint 4 guidelines ask): each feature maps to user stories, each story is split into frontend, backend, database and testing tasks as GitHub issues, and each story has at least one acceptance test in [ACCEPTANCE_TESTS.md](../acceptance_tests/ACCEPTANCE_TESTS.md). Sprint 4 adds a quality focus: static analysis in CI, code review on every pull request, a cleaner repository, and documented validation of the AI features.

## Sprint objectives

1. **Finish, connect and test all six features** from the Sprint 4 guidelines (status below) for the final demo
2. **Two AI features, finished and validated.** AI resume suggestions are done (Sprint 3). AI job matching is done (PR #211, merged 2026-12-01); both still need one run with a real API key
3. **Quality and maintenance:** unit tests for all code running in CI, a static analysis tool in CI with its findings fixed and linked to commits, a reviewer other than the author on every Sprint 4 pull request, and a reorganized repository
4. **Records:** meeting minutes, a contribution log per member, a Sprint 4 AI log and PDF report per member, and the Sprint 4 summary report

## Team

Responsibilities were agreed at the Sprint 4 planning meeting, Meeting 5 on 2026-11-26 ([minutes](../../minutes/2026-11-26_meeting5_sprint4-planning.md)). "On GitHub" is what is merged or open as of 2026-12-03.

| Name | GitHub | Assigned at Meeting 5 | On GitHub |
|---|---|---|---|
| Maria-Francesca Staicu | frakkii | User story, recruiter dashboard and job posting management (feature 4), frontend and backend | Recruiter dashboard (story #191, PR #209); also AI job matching (feature 6, story #215, PR #211), static analysis in CI (PR #212), Sprint 4 plan, AI feature validation document, contribution log |
| Audrey Prevost | MothMother | User story, database and frontend of the AI-enhanced features (feature 6) | Nothing yet |
| Donald Champ | dchamp214 | User story, backend of the AI-enhanced features (feature 6) | Nothing yet |
| Shanza Riasat | Shanza687 | User story, job application submission and tracking (feature 3), frontend and backend; cover letter story #189 | Real-time job seeker notifications: PR #205 (merged 2026-12-01) |
| Mario Habib | MarioHabib33 | User story, job search and listings (feature 2), frontend and backend; sort postings story #190 | Nothing yet |
| Hirushi Rathnayaka | hirurathnayaka77 | User story, notifications and analytics (feature 5), backend and frontend; activity metrics story #193 | Notification category preferences (#206) and application stage durations (#207): PR #208 (open) |
| Dani Tannir | datannir-bit | User story, user authentication and profile management (feature 1), backend and maybe frontend | Authentication, profile and resume improvements: PR #213 (merged 2026-12-03) |

## Features

Status as of 2026-12-03, from the code on `main`, open pull requests and branches.

| # | Feature (Sprint 4 guidelines) | Status | What is left |
|---|---|---|---|
| 1 | User authentication and profile management | **Done.** Register, log in and out, profile editing, resume upload, replace and versions (Sprints 1 and 2). **Sprint 4 (PR #213, merged 2026-12-03):** salted password hashing (older plain-text passwords are upgraded at the next login), recruiter profile editing, and viewing and restoring older resume versions, with tests | #213 was merged without a review: get one after the fact. Check in the browser that an account created before #213 can still log in. PR #151 (choose the account type when registering) was closed on 2026-12-01 |
| 2 | Job search and listings | Done (Sprint 2): search and filter by keyword, location, industry and job type; job details page | Sort by newest or deadline (#190, AT-36) not built |
| 3 | Job application submission and tracking | Done (Sprints 2 and 3): apply with confirmation, full status lifecycle, history with search, filter and sort | Withdraw an application (#34, tasks #52 to #55) is not built. Cover letter (#189, AT-37) is implemented with backend tests on `feature/cover-letter`; browser acceptance is pending |
| 4 | Recruiter dashboard and job posting management | **Done (2026-12-01).** Create, edit, close, archive and restore postings; applicants per posting with status, date and search filters; status updates (Sprint 3). **Recruiter dashboard (#191) added in Sprint 4**, see below | Nothing. Dashboard merged in PR #209 (2026-12-01); stories #8, #9 and #191 closed. #209 was merged without a review: ask a teammate to review it after the fact |
| 5 | Notifications and analytics | Done (Sprint 3): notifications page, unread badge, status, interview and new-applicant notifications, deadline reminder job; job seeker analytics dashboard | Real-time new-posting notifications merged (PR #205, 2026-12-01). Under review: notification category preferences plus application stage durations (PR #208, stories #206 and #207, see below). Saved-job persistence and immediate/hourly deadline checks now have backend integration coverage; AT-26 browser validation is still pending. |
| 6 | AI-enhanced features (at least two) | **Done (2026-12-01), two of two.** AI resume suggestions (Sprint 3, #10) and **AI job matching (Sprint 4, story #215, PR #211)**, see below. Both validated in demo mode in [AI_FEATURE_VALIDATION.md](../ai_features/AI_FEATURE_VALIDATION.md) | AT-38 passed in demo mode (2026-12-03). Run both features once with a real API key, including AT-38 step 7. #211 was merged without a review: ask a teammate to review it after the fact |

### 4. Recruiter dashboard (story #191)

**#191** As a recruiter, I want to view a centralized dashboard summarizing my job postings, applicant counts, and recent hiring activity so that I can quickly manage open roles and review candidates.

| Task | Assignee | Issue | Status |
|---|---|---|---|
| Backend: `GET /api/recruiter/dashboard`, giving posting counts (open, closed, archived, closing in 7 days), applicant counts (total, new this week, awaiting review), applicants per stage, per-posting counts and the 8 latest applications and status changes. Only the recruiter's own postings; only applicant names, no contact details | frakkii | _new_ | Done: PR #209 (merged 2026-12-01) |
| Frontend: Recruiter Home with six tiles, Active/Archived tabs, new and to-review badges, deadline notes, Applicants and Edit links, pipeline card, recent activity feed, empty states, phone layout. Manage postings now accepts `?edit=<id>` and `?show=Archived` | frakkii | _new_ | Done: PR #209 (merged 2026-12-01) |
| Tests: `RecruiterDashboardServiceTest` (6), 3 endpoint tests in `RecruiterControllerTests`, `recruiterDashboard.test.js` (10) | frakkii | _new_ | Done, all passing |
| Acceptance test AT-34, rewritten for the dashboard | frakkii | _new_ | Passed 2026-11-26 ([RESULTS.md](../acceptance_tests/RESULTS.md)) |

### 5. Notification preferences and stage durations (stories #206, #207)

Two team-proposed stories (labeled `human-generated`), both delivered in PR #208. Under the Sprint 4 guidelines, new team-proposed features need the TA's approval; record it in the minutes or on the issues.

**#206** As a signed-in user, I want to turn notification categories on or off so I receive the alerts that matter to me.
**#207** As a job seeker, I want to see how long each application spends at each hiring stage so I can tell which applications may need a follow-up.

| Task | Assignee | Issue | Status |
|---|---|---|---|
| Backend: per-user, per-role category preferences (`NotificationPreference`, migration `V12`), read and update endpoints, all categories on by default, disabled categories stop future notifications but keep old ones | hirurathnayaka77 | #206 | In review: PR #208 |
| Frontend: category settings on the Notifications page, for the user's role only, with loading, saved and error states | hirurathnayaka77 | #206 | In review: PR #208 |
| Backend: stage history (`ApplicationStatusHistory`, migration `V13`) recorded when an application is submitted and on each status change; durations returned only with the job seeker's own applications | hirurathnayaka77 | #207 | In review: PR #208 |
| Frontend: stage durations on the application dashboard (completed stages and time in the current stage), with "History unavailable" for older applications | hirurathnayaka77 | #207 | In review: PR #208 |
| Tests: 4 backend, 3 frontend (PR #208: 147 backend and 55 frontend, all passing in CI) | hirurathnayaka77 | #206, #207 | In review: PR #208 |
| Acceptance tests AT-39 (#206) and AT-40 (#207) | _to be agreed_ | _new_ | Not written; both issues already list acceptance criteria to base them on |

PR #208 merged cleanly with the dashboard work and passed all tests with it (checked 2026-12-01). **Since PR #205 merged, #208 conflicts with `main`** in `NotificationService.java`, `NotificationControllerTests.java`, `notifications.js` and `shell.js` (still the case on 2026-12-03); Hiru resolves these on the PR branch and reruns the tests.

### 6. AI job matching (second AI feature)

The Sprint 4 guidelines name it: *recommend relevant jobs based on user profiles and resumes*. Built as named in the guidelines, so no TA approval for a changed feature is needed. Story: #215 (created 2026-12-03, with AT-38 as its acceptance test).

| Task | Assignee | Issue | Status |
|---|---|---|---|
| User story and acceptance test (AT-38) | frakkii | #215 | Story #215 and AT-38 issue #216 created 2026-12-03; AT-38 written in [ACCEPTANCE_TESTS.md](../acceptance_tests/ACCEPTANCE_TESTS.md); passed in demo mode 2026-12-03 (step 7 needs a real API key) |
| Backend: `GET /api/jobs/recommendations` (job seekers only). Candidates are open postings with a deadline today or later that the seeker hasn't applied to, at most 25 sent to Claude (keyword pre-selection when there are more). Reuses `AiConfig`, `ResumeContentReader` and the Claude call and error handling now shared in `ClaudeCalls`; structured output (`JobMatches`) with a reason and shared keywords per match; made-up ids and keywords not in the posting are dropped; result reused for 15 minutes while nothing changes. Demo mode without an API key ranks by keyword overlap and labels every reason as a demo | frakkii | #215 | Done: PR #211 (merged 2026-12-01) |
| Frontend: "Recommended for you" on the Postings page (`jobs.html`), with each job's reason, shared keywords, the AI notice and a demo label; loading, no resume, no postings, no matches and error states with retry. Display logic in `js/jobRecommendations.js` | frakkii | #215 | Done: PR #211 (merged 2026-12-01) |
| Tests: 33 backend (`JobRecommendationControllerTests`, `JobRecommendationServiceTest`, `DemoJobMatcherTest`, `ClaudeJobMatcherTest`, `AiConfigTest`), 12 frontend (`jobRecommendations.test.js`): open, not applied, no resume, no postings, made-up ids, demo mode, 401 and 403. All 186 backend and 74 frontend tests pass | frakkii | #215 | Done: PR #211 (merged 2026-12-01) |
| Validation section in [AI_FEATURE_VALIDATION.md](../ai_features/AI_FEATURE_VALIDATION.md) | frakkii | #215 | Done in demo mode; a run with a real API key is still to do |

## Quality and maintenance

| Requirement (guidelines section) | Status | Plan |
|---|---|---|
| Unit tests for all code, run automatically in CI (4) | Done and ongoing. `main` on 2026-12-03, after #211, #212 and #213: **266 unit tests, all passing: 192 backend (JUnit), 74 frontend (Node)**. CI runs both on every push and pull request | Every Sprint 4 pull request adds tests for its code |
| Static analysis in the CI pipeline, findings fixed with commits linked to the reports (5.3) | **Done** (PR #212, merged 2026-12-03). PMD and SpotBugs with FindSecBugs on the backend, ESLint on the frontend, in a CI job that fails on any finding. The first run found 69 issues (SA-01 to SA-17); merging `main` on 2026-12-03 found 2 more in the AI job matching code (SA-18, SA-19). All are resolved, each in a commit that names its ID and links the report | Details, reports and the commit for each finding: [documentation/static_analysis/](../static_analysis/README.md). Keep the count at zero: fix new findings in the same PR, or turn a rule off in the config with a reason |
| Code review on all Sprint 4 features, by someone other than the author (5.2) | Partly. Pull requests are used, but several Sprint 3 ones and the Sprint 4 PRs #205, #209, #210 and #211 were merged without a review, and `main` is still unprotected (2026-12-03) | Turn on branch protection for `main` (1 approving review, CI must pass). Reviews cover correctness, maintainability, security, performance, tests and docs |
| Repository organization (5.1) | Mostly done: `src/backend`, `src/webapp`, tests next to each, `documentation/`, `minutes/`, `AI_logs/`, `.github/workflows/`, `submissions/` | Remaining: move the `AI_logs/Audrey` files into `SprintN/` folders like everyone else (Shanza's were moved on 2026-12-01); move `src/backend/demo-data/*.sql` to a `scripts/` folder; remove the empty `backup_UserStories/`. A repository map is now in the README (Repository layout) |
| AI feature validation (5.4) | Both features documented in [AI_FEATURE_VALIDATION.md](../ai_features/AI_FEATURE_VALIDATION.md), validated in demo mode | Run both features with a real API key once and record the results there |
| Meeting minutes | Sprint 4 planning recorded: [Meeting 5, 2026-11-26](../../minutes/2026-11-26_meeting5_sprint4-planning.md) | Record any further Sprint 4 meeting with [TEMPLATE.md](../../minutes/TEMPLATE.md) |
| Contribution and AI logs | Started: [Sprint4_MemberContribution.md](../Sprint4_MemberContribution.md) | Each member fills in their section and adds `AI_logs/<name>/Sprint4/` with a Sprint 4 PDF report |

## Acceptance tests

| Test | Story | Result | Issue |
|---|---|---|---|
| AT-34: Recruiter sees a dashboard of their postings, applicants and recent activity | #191 | Pass, 2026-11-26 | _create_ |
| AT-35: Job seeker sees their activity over time update after applying | #193 | Not run (the chart exists, from #162) | _create_ |
| AT-36: Job seeker sorts postings by newest or by deadline | #190 | Not built | _create_ |
| AT-37: Job seeker attaches a cover letter to an application | #189 | File upload/download implemented; backend tests pass, browser acceptance pending | _create_ |
| AT-38: Job seeker gets AI job recommendations with a reason for each | #215 | Pass (demo mode), 2026-12-03 ([RESULTS.md](../acceptance_tests/RESULTS.md)); step 7 needs a real API key | #216 |
| AT-39: Notification category preferences | #206 | Not written (PR #208 in review) | _create_ |
| AT-40: Application stage durations | #207 | Not written (PR #208 in review) | _create_ |
| AT-26: Deadline reminders (from Sprint 3) | #6 | Backend coverage added; browser validation pending | #155 |

AT-01 to AT-33 passed in Sprints 1 to 3 (AT-31 in demo mode only). Rerun all of them on the final build before the demo.

## Risks

- **Second AI feature only tested in demo mode.** AI job matching is merged (PR #211), but like resume suggestions it has never run against the real Claude API
- **Keeping static analysis at zero.** It's worth 10 of the 100 Sprint 4 points. Since #212 merged on 2026-12-03, the CI job fails on any new finding, so each pull request has to fix its findings or turn a rule off with a written reason (see [documentation/static_analysis/](../static_analysis/README.md))
- **No Anthropic API key.** Both AI features only run in demo mode until the team has a key. Decide who holds it, and test each feature once with a real key before the demo
- **Code review.** Pull requests merged without a second reviewer lose code review points. Branch protection prevents this. PRs #205, #209, #210 and #211 (2026-12-01) and #212, #213 and #214 (2026-12-03) were merged without reviews, and the open #208 has none yet. `main` is still unprotected (checked 2026-12-03)
- **PR #208 conflicts with `main`.** Since #205 merged, #208 conflicts in `NotificationService.java`, `NotificationControllerTests.java`, `notifications.js` and `shell.js`; Hiru is resolving them on the PR branch
- **TA approval for #206 and #207.** Both are new team-proposed features; get approval recorded before they merge
- **Deadline reminder browser acceptance remains unverified.** Saved jobs now persist and reminder creation is covered by backend integration tests, but the expired-job and empty-upcoming-deadlines UI states still need verification.

## Before the sprint ends

- [x] Sprint 4 planning meeting (Meeting 5, 2026-11-26): work assigned, minutes in `minutes/2026-11-26_meeting5_sprint4-planning.md`
- [ ] Get TA approval for any new or changed team-proposed feature
- [ ] Create issues for the _new_ tasks and AT-34 to AT-37, link them to their stories, and add them to the board (AT-38 done: #216 under story #215)
- [x] Merge the recruiter dashboard (PR #209) and real-time notifications (PR #205), 2026-12-01, both without reviews
- [ ] Review and merge PR #208 after Hiru resolves its conflicts with `main`
- [ ] Record TA approval for the team-proposed stories #206 and #207, and write AT-39 and AT-40
- [x] Build AI job matching with tests, acceptance test and validation section, and merge it (PR #211, 2026-12-01, without a review)
- [x] Run AT-38 by hand: passed in demo mode 2026-12-03 (story #215, issue #216); step 7 waits for a real API key
- [ ] Get #211 (AI job matching) reviewed after the fact
- [x] Merge static analysis (PR #212, 2026-12-03, without a review: PMD, SpotBugs and ESLint in CI, all findings resolved, reports in `documentation/static_analysis/`)
- [x] Merge PR #213 (authentication, profile and resume improvements), 2026-12-03, without a review
- [ ] Review #213 after the fact, and check in the browser that an account created before #213 can still log in
- [ ] Turn on branch protection for `main` (1 review, CI must pass)
- [ ] Finish the repository cleanup listed above
- [ ] Rerun all acceptance tests on the final build and record them in [RESULTS.md](../acceptance_tests/RESULTS.md)
- [ ] Each member fills in [Sprint4_MemberContribution.md](../Sprint4_MemberContribution.md) and adds `AI_logs/<name>/Sprint4/` with their Sprint 4 PDF report
- [ ] Submit the Sprint 4 summary report (objectives, features, quality work, AI and original features, challenges, contributions, repository link)
