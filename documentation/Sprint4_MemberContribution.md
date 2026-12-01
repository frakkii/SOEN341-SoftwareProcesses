# Sprint 4 Member Contributions

Started on 2026-11-26 and updated on 2026-12-01 from GitHub pull requests, branches and issues. Each member should check their own section, add anything missing (pull requests, reviews given, static analysis fixes, meetings), and fill in **Time spent**. **Planned** comes from the Sprint 4 planning meeting; the task split is in the [Sprint 4 plan](sprint_planning/Sprint4_Plan.md).

Repository: https://github.com/frakkii/SOEN341-SoftwareProcesses

For each member, list:
- Features and tasks delivered, with pull request links
- Code reviews given (pull request links): every Sprint 4 feature needs a reviewer other than its author
- Static analysis issues fixed (commit and report links)
- Tests written and acceptance tests run
- Documentation, minutes, project board work
- AI log: `AI_logs/<name>/Sprint4/`, including the Sprint 4 PDF report

## Maria-Francesca Staicu (40324837)
**Planned:** _from the Sprint 4 planning meeting_

- Recruiter dashboard (Sprint 4 feature 4, story #191): `GET /api/recruiter/dashboard` with posting counts, applicant counts (total, new this week, awaiting review), applicants per stage, per-posting counts and recent activity, for the recruiter's own postings only and with no applicant contact details. Rebuilt Recruiter Home with six tiles, Active/Archived tabs, new and to-review badges, deadline notes, Applicants and Edit links, a pipeline card, an activity feed and empty states. Manage postings now opens a posting's edit dialog from `?edit=<id>`. Branch `feature/recruiter-dashboard`, PR [#209](https://github.com/frakkii/SOEN341-SoftwareProcesses/pull/209) (merged 2026-12-01). Closed stories #8, #9 and #191 with notes on where each part was done
- Tests: `RecruiterDashboardServiceTest` (6), 3 dashboard tests in `RecruiterControllerTests`, `recruiterDashboard.test.js` (10). All 214 unit tests pass (152 backend, 62 frontend)
- AT-34 rewritten for the dashboard and run by hand on 2026-11-26: passed ([RESULTS.md](acceptance_tests/RESULTS.md)). Merged AT-34 to AT-37 (written at the end of Sprint 3) into the acceptance test script
- Sprint 4 plan with feature status, gaps, quality work and risks: [Sprint4_Plan.md](sprint_planning/Sprint4_Plan.md)
- AI feature validation document (guidelines section 5.4), with the resume suggestions feature fully documented and a template for job matching: [AI_FEATURE_VALIDATION.md](ai_features/AI_FEATURE_VALIDATION.md)
- This contribution log
- Checked open PRs against each other on 2026-12-01: PR #208 and the dashboard branch merge cleanly and all tests pass together (156 backend, 65 frontend); PRs #205 and #208 conflict in 4 notification files. Recorded in the Sprint 4 plan
- Static analysis (Sprint 4 section 5.3): added PMD, SpotBugs with FindSecBugs and ESLint to a new CI job that fails on any finding. The first run found 69 issues in 17 groups (SA-01 to SA-17); fixed or resolved each one in its own commit that names the finding and links the saved report, including a possible null-pointer crash in resume upload, lost exception causes, and the CSRF finding (mitigated by the SameSite session cookie, now guarded by a test). 2 new tests. Branch `quality/static-analysis`, [documentation/static_analysis/](static_analysis/README.md)
- AI log: `AI_logs/Francesca/Sprint4/`
- **Time spent:** _[...]_

## Audrey Prevost (40027535)
**Planned:** _[...]_

- _[...]_
- **Time spent:** _[...]_

## Donald Champ (40270957)
**Planned:** _[...]_

- _[...]_
- **Time spent:** _[...]_

## Shanza Riasat (40337845)
**Planned:** _[...]_

- Real-time job seeker notifications (job seekers are notified when a new posting is added): PR [#205](https://github.com/frakkii/SOEN341-SoftwareProcesses/pull/205) (merged 2026-12-01)
- _[...]_
- **Time spent:** _[...]_

## Mario Habib (40283335)
**Planned:** _[...]_

- _[...]_
- **Time spent:** _[...]_

## Hirushi Rathnayaka (40237379)
**Planned:** _[...]_

- Wrote two team-proposed user stories with acceptance criteria and tasks: #206 (notification category preferences) and #207 (application stage durations)
- Notification category preferences (#206): per-user, per-role settings on the Notifications page, all categories on by default; turning one off stops future notifications of that type and keeps existing ones. `NotificationPreference` entity, migration `V12`, read and update endpoints
- Application stage durations (#207): each application's stage history is recorded when it is submitted and on every status change, and the dashboard shows time spent in each stage, with "History unavailable" for older applications. `ApplicationStatusHistory` entity, migration `V13`
- Tests: 4 backend and 3 frontend; CI passes (147 backend, 55 frontend)
- Both in PR [#208](https://github.com/frakkii/SOEN341-SoftwareProcesses/pull/208) (open, branch `sprint4-hiru-notifications-analytics`)
- _[...]_
- **Time spent:** _[...]_

## Dani Tannir (40298707)
**Planned:** _[...]_

- _[...]_
- **Time spent:** _[...]_
