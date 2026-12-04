**Task ID/Title:** Job listings backend integration, posting visibility rules, and test/CI verification (Sprint 4)

**Purpose of AI Use:** Debugging and test generation to ensure job listings sync accurately with PostgreSQL/Supabase, enforce visibility rules for closed or past-deadline postings, and satisfy all backend/frontend unit tests and static analysis checks in CI.

**Chat Link or Prompt/Response:** https://claude.ai/share/b4dcafff-0e8f-4749-b310-78aff6a28190. Key prompts included: ensuring archived or expired job postings do not appear in active job seeker listings, resolving static analysis warnings (PMD, SpotBugs, and ESLint), and writing unit tests for job listing retrieval and filtering.

**AI-Suggested Content:** Updated `JobPostingService.java` and `jobs.js` so only open postings with valid deadlines appear in the job seeker feed while keeping closed postings accessible in application history. Added unit tests in `src/backend/src/test/` and `src/webapp/tests/` covering filter logic and empty/expired listing edge cases, and cleaned up unused variables and null-check patterns flagged by PMD and ESLint.

**Validation:** Ran `./mvnw test` and `mvn compile pmd:check spotbugs:check` inside `src/backend/`, ran `node --test src/webapp/tests/` and `npm run lint` from the repository root, and verified that all three GitHub Actions CI jobs (`Backend build and tests`, `Frontend unit tests`, and `Static analysis`) passed with zero findings on the Pull Request.

**Decision:** Used after verifying both locally and in GitHub Actions CI. Confirmed that recruiter changes to a job posting's status immediately reflect on the job seeker listings page without requiring a server restart.

**Reflection:** Using AI helped catch subtle edge cases around deadline comparisons and static analysis compliance before opening the pull request. Manual end-to-end verification across both recruiter and job seeker accounts was essential to confirm real-time database consistency.

**Person:** Mario Habib

