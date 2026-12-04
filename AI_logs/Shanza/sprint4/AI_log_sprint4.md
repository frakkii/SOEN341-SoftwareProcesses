**Task:** Adding a save feature and finish the cover letter feature

**Purpose of AI Use:** Using copilot in VS code to fix the deadline reminder by adding the save feature. I later used prompts to add more code for the cover letter feature

**Chat Link or Prompt/Response:** see below
**Prompt:** see below 
**Response:** see below

**AI-Suggested Content:** Generated code to implement the missing features and debug the deadline reminders. Keeping track of all changes to the code.

**Validation:** reviewed by passing different acceptance test to test the features and making test cases in the webapp

**Decision:** Accepted after multiple prompts

**Reflection:** Deeper understanding of the relation between the save features and the notification. Better understanding of the code needed to make a cover letter feature

**Responsible Person:** Shanza Riasat

## Conversation record

### 1. Initial investigation request

**Prompt**

> can you analyse the code in this folder. a problem we have is the deadline notification. there is no notification sent when the deadline is within a day. Please verify the save function as well. There are failures when exiting the webapp
>
> ```text
> [INFO] ------------------------------------------------------------------------
> [INFO] BUILD FAILURE
> [INFO] ------------------------------------------------------------------------
> [INFO] Total time:  31:10 min
> [INFO] Finished at: 2026-12-01T21:10:41-05:00
> [INFO] ------------------------------------------------------------------------
> [ERROR] Failed to execute goal org.springframework.boot:spring-boot-maven-plugin:4.1.1:run (default-cli) on project demo: Process terminated with exit code: 1 -> [Help 1]
> [ERROR]
> [ERROR] To see the full stack trace of the errors, re-run Maven with the -e switch.
> [ERROR] Re-run Maven using the -X switch to enable full debug logging.
> [ERROR]
> [ERROR] For more information about the errors and possible solutions, please read the following articles:
> [ERROR] [Help 1] http://cwiki.apache.org/confluence/display/MAVEN/MojoExecutionException
> Terminate batch job (Y/N)? y
> ```

**Response summary**

> **Cause found and fixed:** The Save button in [feed.js](../src/webapp/js/feed.js) only changed its appearance; it never saved anything to the database. The reminder scheduler reads saved jobs from the database, so jobs saved through the app weren’t eligible for reminders. Also, the scheduler ran only at 9 a.m., which could miss a job saved later that day.
>
> I added persistent save/unsave and saved-job lookup endpoints in [JobSearchController.java](../src/backend/src/main/java/com/example/demo/controller/JobSearchController.java) and [SavedPostingService.java](../src/backend/src/main/java/com/example/demo/service/SavedPostingService.java). The feed now restores saved state on load and reports save errors. Reminders are checked hourly; existing deduplication remains in place.
>
> **Verification:** All 8 `NotificationControllerTests` passed, including a new test that saves a job through the API and verifies it produces a reminder. `git diff --check` passed. I couldn’t run a JavaScript syntax check because Node.js isn’t installed; browser-level acceptance is still pending.
>
> The Maven `BUILD FAILURE` shown appears to be from stopping the app: `run.cmd` launches `spring-boot:run`, and `stop.cmd` forcibly terminates its process. The log shows process termination, not an application stack trace, so it doesn’t establish a separate runtime failure. If it happens before you stop the app, capture the preceding logs to diagnose further.

### 2. Report after testing

**Prompt**

> ok so i tested the app. it does send a notification for the new job posting but it does not send a notification for the deadline

**Response summary**

New-posting notifications were broadcast, while deadline reminders were generated only for saved jobs. The app’s Save control was not persisting a job, so the reminder check had no saved posting to process. This explains why a new-posting notification could work while a deadline reminder did not.

### 3. Clarification about saving

**Prompt**

> actually the user cannot save a job

**Response summary**

> You’re right—the app had no usable Save control on job search or job details, so users couldn’t save jobs there. I added persistent Save/Remove buttons to those pages and recommendations, and unified them with the feed controls in [savedJobs.js](../src/webapp/js/savedJobs.js).
>
> Saving a job due today or tomorrow now triggers its deadline reminder immediately; the hourly check remains as a backup, and deduplication prevents repeat reminders.
>
> **Verification:** All 8 notification integration tests passed, including a new test verifying that saving a job due today stores it and creates a reminder. `git diff --check` passed.

### 4. Branch and pull request request

**Prompt**

> can you help me make a branch and a pull request on github to update this change

**Response summary**

> Created and pushed branch **`fix/saved-job-deadline-alerts`** with commit `8d9e0e9`. The clean targeted build passed: **8 notification integration tests, 0 failures**, and backend PMD/SpotBugs completed successfully.
>
> GitHub was signed out in the browser, so I couldn’t submit the PR. I provided the compare link, and the PR was subsequently opened as [#219](https://github.com/frakkii/SOEN341-SoftwareProcesses/pull/219).

### 5. CI failure report

**Prompt**

> i tried to make a pull request but the following tests failed
>
> ![CI / Static analysis (pull_request)](https://avatars.githubusercontent.com/in/15368?s=40&v=4)
>
> #### [CI / Static analysis (pull_request)](https://github.com/frakkii/SOEN341-SoftwareProcesses/actions/runs/47199329922/job/144586240092?pr=219)
> Failing after 43s
>
> - ![CI / Static analysis (push)](https://avatars.githubusercontent.com/in/15368?s=40&v=4)
>
> #### [CI / Static analysis (push)](https://github.com/frakkii/SOEN341-SoftwareProcesses/actions/runs/47198966545/job/144584925363?pr=219)
> Failing after 34s

**Response summary**

> Fixed the CI failure on [PR #219](https://github.com/frakkii/SOEN341-SoftwareProcesses/pull/219). ESLint flagged four bare `CCSavedJobs` references as undefined; I changed them to `window.CCSavedJobs` and pushed commit `c9b3571`.
>
> The latest PR run passed **Static analysis, Frontend unit tests, and Backend build and tests**.

### 6. Work-log request

**Prompt**

> could you make an md file with every prompt i sent followed by your responce and code you changed

**Response summary**

Created this Markdown work log with the conversation record, implementation summary, code excerpts, changed-file list, and validation results.

### 7. Follow-up CI failure

**Prompt**

> wait there's still a failing check. please help me fix it
>
> ![CI / Backend build and tests (push)](https://avatars.githubusercontent.com/in/15368?s=40&v=4)
>
> #### [CI / Backend build and tests (push)](https://github.com/frakkii/SOEN341-SoftwareProcesses/actions/runs/47199821315/job/144588029730?pr=219)
> Failing after 15m

**Response summary**

The job failed before Maven started compiling or running tests: `wget` timed out while downloading Maven 3.9.16 from Maven Central. The distribution URL responds successfully now, and local `mvnw.cmd -B verify` passed all 193 backend tests. This points to a transient download/network failure, not a source or test failure. No code change is indicated; rerun the failed job in GitHub Actions. I could not trigger the rerun because the browser session is signed out.

## Code changes

### Backend: persist saved postings

Added authenticated endpoints to `GET /api/jobs/saved`, `PUT /api/jobs/{id}/saved`, and `DELETE /api/jobs/{id}/saved`. Access is restricted to logged-in job seekers.

The new [SavedPostingService.java](../src/backend/src/main/java/com/example/demo/service/SavedPostingService.java) stores saved postings in `fav_postings`, avoids duplicate active saves, validates that the posting is still open, and checks for an imminent deadline immediately after saving:

```java
@Transactional
public void save(Integer personId, Integer postId) {
    JobPosting posting = postings.findById(postId)
            .filter(job -> job.isAcceptingApplications(LocalDate.now()))
            .orElseThrow(() -> new ApplicationException(HttpStatus.NOT_FOUND, "Job posting not found."));
    jdbc.update("""
            INSERT INTO fav_postings (person_id, post_id, status)
            SELECT ?, ?, TRUE
            WHERE NOT EXISTS (
                SELECT 1 FROM fav_postings
                WHERE person_id = ? AND post_id = ? AND status = TRUE
            )
            """, personId, posting.getId(), personId, posting.getId());
    deadlineReminders.createUpcomingDeadlineReminders();
}
```

The endpoint and role checks are in [JobSearchController.java](../src/backend/src/main/java/com/example/demo/controller/JobSearchController.java).

### Backend: deadline window and scheduling

[JobPostingRepository.java](../src/backend/src/main/java/com/example/demo/repository/JobPostingRepository.java) now selects saved, open postings whose deadline is today or tomorrow:

```sql
AND j.application_deadline BETWEEN :today AND :deadlineThrough
```

[DeadlineReminderService.java](../src/backend/src/main/java/com/example/demo/service/DeadlineReminderService.java) checks hourly and uses the existing deduplication key so the immediate save check and scheduled checks cannot create duplicate reminders:

```java
@Scheduled(cron = "0 0 * * * *")
public void createUpcomingDeadlineReminders() {
    LocalDate today = LocalDate.now();
    LocalDate deadlineThrough = today.plusDays(REMINDER_DAYS_BEFORE_DEADLINE);
    postings.findSavedPostingsWithDeadline(today, deadlineThrough)
            .forEach(candidate -> notifications.create(
                    JOB_SEEKER,
                    candidate.getPersonId(),
                    "Saved job deadline approaching",
                    candidate.getTitle() + " closes on " + candidate.getApplicationDeadline() + ".",
                    NotificationService.DEADLINE_REMINDER,
                    "/job.html?id=" + candidate.getPostId(),
                    "JOB_DEADLINE:1D:" + candidate.getPersonId() + ":" + candidate.getPostId()
                            + ":" + candidate.getApplicationDeadline()));
}
```

### Frontend: Save controls and state

Added shared frontend logic in [savedJobs.js](../src/webapp/js/savedJobs.js). It loads each seeker's saved IDs, renders the correct Save/Saved state, sends PUT/DELETE requests, updates other controls for the same posting, and shows errors instead of silently changing the UI.

The shared helper is loaded by [home.html](../src/webapp/home.html), [jobs.html](../src/webapp/jobs.html), and [job.html](../src/webapp/job.html). Controls appear in the home feed ([feed.js](../src/webapp/js/feed.js)), search/recommendation cards ([jobs.js](../src/webapp/js/jobs.js)), and the job detail page ([job.js](../src/webapp/js/job.js), [job.html](../src/webapp/job.html)). Recruiters do not see these controls.

### ESLint correction

The initial CI run found four `no-undef` errors. The affected UI references now use the explicitly defined browser global:

```javascript
window.CCSavedJobs.button(postingId)
```

This change is in `feed.js`, `job.js`, and twice in `jobs.js`.

### Tests and documentation

Added `savingPostingPersistsItAndMakesItEligibleForDeadlineReminder` to [NotificationControllerTests.java](../src/backend/src/test/java/com/example/demo/controller/NotificationControllerTests.java). It verifies save/list/remove behavior, idempotent saving, and immediate reminder creation for a posting due today. Existing tests continue to cover deduplication, ownership, and expired postings.

Updated [ACCEPTANCE_TESTS.md](acceptance_tests/ACCEPTANCE_TESTS.md), [RESULTS.md](acceptance_tests/RESULTS.md), and [Sprint4_Plan.md](sprint_planning/Sprint4_Plan.md) to record backend coverage and the remaining browser-level acceptance validation.

### Complete changed-file list

The full patch is available in [PR #219's Files changed view](https://github.com/frakkii/SOEN341-SoftwareProcesses/pull/219/files).

- [ACCEPTANCE_TESTS.md](acceptance_tests/ACCEPTANCE_TESTS.md) — record backend and pending browser coverage for AT-26.
- [RESULTS.md](acceptance_tests/RESULTS.md) — refresh reminder validation status.
- [Sprint4_Plan.md](sprint_planning/Sprint4_Plan.md) — refresh notification feature status.
- [JobSearchController.java](../src/backend/src/main/java/com/example/demo/controller/JobSearchController.java) — saved-job list/save/remove endpoints and job-seeker access checks.
- [JobPostingRepository.java](../src/backend/src/main/java/com/example/demo/repository/JobPostingRepository.java) — query saved postings with deadlines today or tomorrow.
- [DeadlineReminderService.java](../src/backend/src/main/java/com/example/demo/service/DeadlineReminderService.java) — hourly reminder checks and deduplicated notification creation.
- [SavedPostingService.java](../src/backend/src/main/java/com/example/demo/service/SavedPostingService.java) — persist saved postings and trigger an immediate deadline check.
- [NotificationControllerTests.java](../src/backend/src/test/java/com/example/demo/controller/NotificationControllerTests.java) — integration coverage for save, remove, persistence, and reminder creation.
- [home.html](../src/webapp/home.html), [jobs.html](../src/webapp/jobs.html), and [job.html](../src/webapp/job.html) — load shared controls; job detail includes a Save control.
- [savedJobs.js](../src/webapp/js/savedJobs.js) — shared saved-job UI, state loading, API calls, and error messages.
- [feed.js](../src/webapp/js/feed.js), [jobs.js](../src/webapp/js/jobs.js), and [job.js](../src/webapp/js/job.js) — render controls in feed, search/recommendations, and job details; reference the helper through `window` for ESLint.

## Validation record

- `mvnw clean -Dtest=NotificationControllerTests test`: **8 tests passed**.
- Backend PMD and SpotBugs: **passed**.
- Initial GitHub static analysis: failed on four ESLint undefined-global errors.
- After commit `c9b3571`, the PR workflow passed **Static analysis**, **Frontend unit tests**, and **Backend build and tests**.

## Follow-up conversation: Cover-letter feature

The following prompts and response summaries extend the earlier saved-job conversation above. Response entries are summaries, not verbatim assistant transcripts.

### 8. Cover-letter feature request

**Prompt**

> Can you help me implment the cover letter feature "**Acceptance Criteria:**
>
> - A job seeker can write a cover letter when applying to a job
> - The cover letter is saved with that application
> - The recruiter can read the cover letter when viewing the applicant
> - Applying still works without a cover letter"

**Response summary**

Initially added an optional text area to the job-detail page, passed its text to `POST /api/applications`, persisted it in `application.cover_letter`, and exposed it to recruiters in the applicant view. Restored Flyway V12 and V13 scripts to match the shared database history and used V14 for the cover-letter column. Backend tests passed, including optional application submission and recruiter visibility. Frontend lint was unavailable because Node.js was not installed.

### 9. Startup failure report

**Prompt**

```text
[INFO] ------------------------------------------------------------------------
[INFO] BUILD FAILURE
[INFO] ------------------------------------------------------------------------
[INFO] Total time: 4.971 s
[INFO] Finished at: 2026-12-03T16:42:01-05:00
[INFO] ------------------------------------------------------------------------
[ERROR] Failed to execute goal org.springframework.boot:spring-boot-maven-plugin:4.1.1:run (default-cli) on project demo: Process terminated with exit code: 1 -> [Help 1]
[ERROR]
[ERROR] To see the full stack trace of the errors, re-run Maven with the -e switch.
[ERROR] Re-run Maven using the -X switch to enable full debug logging.
[ERROR]
[ERROR] For more information about the errors and possible solutions, please read the following articles:
[ERROR] [Help 1] http://cwiki.apache.org/confluence/display/MAVEN/MojoExecutionException
PS C:\Users\riasa\SOEN341-SoftwareProcesses>
```

**Response summary**

The detailed output showed one earlier run had started and was stopped with Ctrl+C; a later startup failed because Flyway found a checksum mismatch for migration 12. The local cover-letter migration had reused V12, while the shared database already had V12 and V13 from PR #208. Restored the shared V12/V13 scripts, moved the cover-letter migration to V14, and did not run `flyway repair`. Backend verification passed with migrations applied through V14.

### 10. Report that the cover letter was not functional

**Prompt**

> ok but the cover letter is not functional

**Response summary**

The live app was serving the updated job page and JavaScript, but the authenticated application-to-recruiter flow had not been reproduced. I asked which part was failing.

**Clarification response**

> failure point: “it shows that there should be cover letter coming soon instead of it being implemented”
>
> application context: “there is no way to upload the cover letter. it should allow the user to create on with a resume and then submit it to a posting of their liking”
>
> visible behavior: “it doesn't even allow me to do anything related to cover letters”

### 11. Clarification of the requested workflow

**Prompt / clarification response**

> “the user has acces to a page "My CVs & Cover Letters" where they can upload a resume and the resume works but there is nothing the user can do for the cover letter "Cover letters Write one letter per role and attach it to an application. This is coming soon."”
>
> storage: `per_application`
>
> additional needs: “the same documents resume can take like pdf or docx”

**Response summary**

Replaced the text-only workflow with an optional PDF, DOC or DOCX upload at application time, limited to 5 MB and stored on the individual application. “My CVs & Cover Letters” now lists attached letters and offers downloads. Recruiters can download the letter from their applicant view; access checks ensure only the applicant or the owner of the related posting can retrieve it. Existing applications without a letter and the JSON submission route remain supported.

### 12. Request for a branch

**Prompt**

> can you help me make a branch to then make pull request for the new changes you added

**Response summary**

Created local branch `feature/cover-letter-file-upload`, based on `origin/main` at `9c1c3bd`. The cover-letter changes were still uncommitted at that point. The unrelated saved-jobs work log was kept out of the feature changes.

### 13. Request to commit and push

**Prompt**

> can you commit the branch to github

**Response summary**

Committed and pushed the feature branch as `cc90a2a8f7068335c24f9cfd2d6c60b96f87d2d7` (`Add cover letter document uploads`). The branch tracks `origin/feature/cover-letter-file-upload`. The saved-jobs work log was not included. The pull request was not opened; GitHub’s [new pull request page](https://github.com/frakkii/SOEN341-SoftwareProcesses/pull/new/feature/cover-letter-file-upload) is available.

### 14. Request to update this work log

**Prompt**

> can you update the md file i asked to make

**Response summary**

Updated this log with the cover-letter prompts, clarification, response summaries, implementation details, branch/commit information, and validation results. This documentation update is local and is not included in commit `cc90a2a`.

## Cover-letter code changes

### Upload and application storage

The job-detail form now accepts an optional PDF, DOC or DOCX file. It submits a multipart request so the file is attached to the selected posting’s application:

```javascript
const body = new FormData();
body.append('postId', String(Number(id)));
if (file) body.append('coverLetter', file);
const data = await api('/api/applications', { method: 'POST', body });
```

The shared `CC.api()` helper leaves `FormData` intact so the browser can set the multipart boundary. The backend reuses the resume upload validation rules for file extensions, signatures, filenames and size. The application stores the cover-letter filename, content type and bytes; V15 adds those columns while V14's existing text column remains for compatibility.

### Job-seeker and recruiter downloads

- [ApplicationController.java](../src/backend/src/main/java/com/example/demo/controller/ApplicationController.java) accepts multipart applications and serves a cover-letter download to the owning job seeker.
- [RecruiterController.java](../src/backend/src/main/java/com/example/demo/controller/RecruiterController.java) and [RecruiterService.java](../src/backend/src/main/java/com/example/demo/service/RecruiterService.java) serve the file only to the recruiter who owns the posting.
- [resume.html](../src/webapp/resume.html) lists letters attached to the job seeker's applications and links to download them.
- [recruiterapplicants.html](../src/webapp/recruiterapplicants.html) shows a download link for an uploaded letter and continues to display legacy text letters.
- [V15__add_application_cover_letter_file.sql](../src/backend/src/main/resources/db/migration/common/V15__add_application_cover_letter_file.sql) adds per-application file metadata and binary storage.

### Tests, docs and full changed-file set

Added integration coverage for PDF upload/storage/download, DOCX upload, optional submission without a file, unsupported or mismatched content, the 5 MB limit, and recruiter ownership checks. Updated the cover-letter acceptance test and sprint/results documentation.

Commit `cc90a2a` contains 26 files:

- [ACCEPTANCE_TESTS.md](acceptance_tests/ACCEPTANCE_TESTS.md), [RESULTS.md](acceptance_tests/RESULTS.md), and [Sprint4_Plan.md](sprint_planning/Sprint4_Plan.md).
- Backend controllers: [ApplicationController.java](../src/backend/src/main/java/com/example/demo/controller/ApplicationController.java), [RecruiterController.java](../src/backend/src/main/java/com/example/demo/controller/RecruiterController.java), [ResumeController.java](../src/backend/src/main/java/com/example/demo/controller/ResumeController.java), and [UploadedDocumentValidator.java](../src/backend/src/main/java/com/example/demo/controller/UploadedDocumentValidator.java).
- DTOs: [ApplicantResponse.java](../src/backend/src/main/java/com/example/demo/dto/ApplicantResponse.java), [ApplicationRequest.java](../src/backend/src/main/java/com/example/demo/dto/ApplicationRequest.java), [ApplicationResponse.java](../src/backend/src/main/java/com/example/demo/dto/ApplicationResponse.java), and [UploadedDocument.java](../src/backend/src/main/java/com/example/demo/dto/UploadedDocument.java).
- [Application.java](../src/backend/src/main/java/com/example/demo/model/Application.java), [ApplicationService.java](../src/backend/src/main/java/com/example/demo/service/ApplicationService.java), and [RecruiterService.java](../src/backend/src/main/java/com/example/demo/service/RecruiterService.java).
- Flyway migrations V12–V15 under [common migrations](../src/backend/src/main/resources/db/migration/common/).
- Tests: [ApplicationControllerTests.java](../src/backend/src/test/java/com/example/demo/controller/ApplicationControllerTests.java), [RecruiterControllerTests.java](../src/backend/src/test/java/com/example/demo/controller/RecruiterControllerTests.java), and [ApplicationServiceTest.java](../src/backend/src/test/java/com/example/demo/service/ApplicationServiceTest.java).
- Frontend: [job.html](../src/webapp/job.html), [job.js](../src/webapp/js/job.js), [shell.js](../src/webapp/js/shell.js), [recruiterapplicants.html](../src/webapp/recruiterapplicants.html), and [resume.html](../src/webapp/resume.html).

## Cover-letter validation record

- `mvnw -B verify`: **200 tests passed, 0 failures**.
- `mvnw compile pmd:check spotbugs:check`: **passed; PMD and SpotBugs reported zero findings**.
- `git diff --check`: **passed**.
- Frontend lint/browser acceptance: **not run**; Node.js is unavailable, and a signed-in browser flow was not verified.
- The feature commit is pushed, but the pull request has not been opened.
