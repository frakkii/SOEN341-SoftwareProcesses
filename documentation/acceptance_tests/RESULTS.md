# Acceptance Test Results

Results of running the acceptance tests in [ACCEPTANCE_TESTS.md](ACCEPTANCE_TESTS.md) by hand. Each result is also posted on its GitHub issue with the steps taken and what happened; passed tests are closed.

**Summary:** 34 of 38 tests run, all 34 passed (AT-34 and AT-38 added in Sprint 4). AT-38 (AI job matching) passed in demo mode on 2026-12-03; its prompt injection step needs a real API key and is not run yet. AT-09 and AT-10 failed on the first run and passed after fixes (#181). AT-31 passed in demo mode (no API key), rerun on 2026-11-19 with steps rewritten for the line-by-line suggestions (#184). Job saving and deadline reminder creation now have backend integration coverage; AT-26's browser-level acceptance steps remain pending, including the expired-job and empty-upcoming-deadlines UI states. AT-37 is now implemented with passing backend tests; its browser acceptance steps remain pending.

## Sprints 1 and 2 (run on 2026-11-16)

Build: `main` at `cba0205`, run locally on an in-memory H2 database with test accounts. Tester: Maria-Francesca Staicu.

| Test | Story | Result | Issue | Notes |
|---|---|---|---|---|
| AT-01: New job seeker registers and logs in | #1 | Pass | #113 | No separate success message: registering signs the user in directly, which is the confirmation. |
| AT-02: Registering with an email that is already used is rejected | #1 | Pass | #114 |  |
| AT-03: Invalid registration fields and wrong passwords show errors | #1 | Pass | #115 |  |
| AT-04: Job seeker uploads a PDF resume | #2 | Pass | #116 |  |
| AT-05: Unsupported or empty resume files are rejected | #2 | Pass | #117 |  |
| AT-06: Uploading a new resume keeps the previous version | #32 | Pass | #118 | The resume page only shows the current file; the earlier version was checked through GET /api/resume/versions. |
| AT-07: Job seekers can only see their own resumes | #32 | Pass | #119 |  |
| AT-08: Job seeker edits their profile and it is saved | #69 | Pass | #120 |  |
| AT-09: Invalid profile input is rejected and the profile needs a job seeker | #69 | Pass (rerun) | #121 | Failed first: recruiters could open profile.html and saw an empty, editable profile (only a short pop-up said it was for job seekers). Fixed: the page now shows "Profiles are for job seeker accounts" with a link to recruiter home |
| AT-10: Keyword search and filters return matching open jobs | #3 | Pass (rerun) | #122 | Failed first: the jobs page had no job type filter. Fixed: added a Job type dropdown (kept in the URL like the other filters) |
| AT-11: No matches shows a message; a job opens its details page | #3 | Pass | #134 |  |
| AT-12: Job seeker applies to an open job | #4 | Pass | #123 | No separate confirmation step: one click submits the application. |
| AT-13: Invalid applications are blocked with a message | #4 | Pass | #124 | The duplicate and closed cases were sent as direct requests because the page already prevents them. |
| AT-14: Job seeker sees only their own applications | #5 | Pass | #125 |  |
| AT-15: Status changes made by the recruiter show on the tracker | #5 | Pass | #126 |  |
| AT-16: A new job seeker sees an empty-state message | #5 | Pass | #127 |  |
| AT-17: Recruiter creates a job posting | #8 | Pass | #128 |  |
| AT-18: Posting with a past deadline is rejected | #8 | Pass | #129 | The error is the browser's own popup on the date field, not the page's red message box. |
| AT-19: Recruiter closes and reopens their own posting only | #8 | Pass | #130 |  |
| AT-20: Recruiter reviews applicants and their resumes | #9 | Pass | #131 |  |
| AT-21: Recruiter moves an applicant forward through the stages | #9 | Pass | #132 |  |
| AT-22: Recruiters cannot see another recruiter's applicants | #9 | Pass | #133 |  |
| AT-23: Job seeker logs out and the session ends | #139 | Pass | #142 |  |
| AT-24: Recruiter logs out from any recruiter page | #139 | Pass | #143 | Since #166 the recruiter logout is "Sign out" in the account menu (the test says "Logout"). |

## Sprint 3

| Test | Story | Result | Issue | Notes |
|---|---|---|---|---|
| AT-25: Job seeker sees status updates and distinct interview notifications | #6 | Pass | #154 | Run 2026-11-19 on #186. Status update and interview invitation shown as separate unread cards; the other job seeker's list was checked through `GET /api/notifications` |
| AT-26: Job seeker sees deadline reminders without duplicates | #6 | Not run (browser validation pending) | #155 | Saved jobs now persist through the app and reminders are checked hourly. Backend integration tests cover saving, reminder creation, deduplication, and expired postings; browser validation remains pending, including the expired-job marker and empty upcoming-deadlines message. |
| AT-27: Recruiter sees new-application notifications for owned postings | #6 | Pass | #156 | Run 2026-11-19 on #186. Mark as read clears the badge. Recruiters see the job seeker style top bar on this page |
| AT-28: Notifications show empty and API-error states | #6 | Pass | #157 | Run 2026-11-19 on #186. The API error was simulated in the browser (HTTP 500) |
| AT-29: Job seeker views accurate application analytics by status | #33 | Pass | #158 | Run 2026-11-16 on PR #162 |
| AT-30: Recruiter edits and archives their own job posting | #8 | Pass | #159 | Run 2026-11-16 on PR #169. Another recruiter's posting returns 404, by design |
| AT-31: Job seeker improves their resume with AI suggestions | #10 | Pass (demo mode) | #160 | Run 2026-11-19 on `main` at `5b0821a` without an API key, with the steps rewritten for #184: loading message, 3 suggestions with reasons and the AI notice, an empty figure blocks download and save, the improved resume has only the accepted rewrites, the report lists every suggestion, saving keeps the earlier version, .doc and a blank .docx show clear errors. Uploads were done through the API because the test browser can't pick files. A real Claude review is not yet tested |
| AT-32: Job seeker searches, filters and sorts their application history | #33 | Pass | #164 | Run 2026-11-16 on PR #162 |
| AT-33: Job seeker sees applications submitted over time | #33 | Pass | #165 | Run 2026-11-16 on PR #162. Earlier-month data covered by unit tests |

## Sprint 4

| Test | Story | Result | Issue | Notes |
|---|---|---|---|---|
| AT-34: Recruiter sees a dashboard of their postings, applicants and recent activity | #191 | Pass | _no issue yet_ | Run 2026-11-26 on branch `feature/recruiter-dashboard`, local H2, tester Maria-Francesca Staicu. Recruiter with 5 postings (3 open, 1 closed, 1 archived) and 6 applications (1 Under Review, 1 Interview, 1 Rejected): tiles showed 3 open, 6 applicants, 6 new this week, 3 awaiting review, 2 closing in 7 days, 1 closed. Active tab listed open then closed postings, Archived only the archived one. A second recruiter's posting and its applicant appeared nowhere, and the dashboard response held no applicant emails. Title opened that posting's applicants; Edit opened its edit dialog. A recruiter with no postings saw zeros and the three empty messages. Checked at 375px width |
| AT-35 to AT-36 | #193, #190 | Not run | _no issue yet_ | AT-35 can be run now (the monthly chart is from #162); AT-36 (sort postings) is not built yet |
| AT-37: Job seeker attaches a cover letter to an application | #189 | Backend tests pass; browser acceptance pending | _no issue yet_ | PDF/DOC/DOCX upload, per-application storage, job-seeker and recruiter downloads, validation, and applying without a letter are covered on `feature/cover-letter` |
| AT-38: Job seeker gets AI job recommendations with a reason for each | #215 | Pass (demo mode) | #216 | Run 2026-12-03 on `main` at `dd53625` (AI job matching as merged in #211), local file-based H2, no `ANTHROPIC_API_KEY`, tester Maria-Francesca Staicu. Postings as in the Given; the expired one had its deadline set 3 days back in the database, since the app won't create one. Steps 1 to 6 passed: "Finding postings that match your resume…" while loading (the request was delayed in the browser to see it); Junior Backend Developer first (Java, Spring Boot, SQL, Git), then Data Analyst Intern (SQL); nurse, frontend, closed and expired postings never listed; demo label, "Demo match (keyword overlap, not AI)" reasons and the AI notice shown; after applying, the backend posting dropped off; after adding Python to the profile skills, the analyst reason and keywords named Python and SQL; the job seeker with no resume got the upload message and link; a .doc resume got the PDF and DOCX message (415) with links to upload and try again, and the search below still worked; a recruiter got 403 and a logged-out call 401. The .doc was set in the file input by script because the test browser can't pick files. **Step 7 (prompt injection) not run: needs a real API key** |
