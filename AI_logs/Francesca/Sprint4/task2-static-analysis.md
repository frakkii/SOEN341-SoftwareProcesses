Task: Static analysis for Sprint 4 (guidelines section 5.3): add tools to the CI pipeline, document what they find, and fix it with commits linked to the reports

Date: 2026-12-01

AI Tool: Claude Code (desktop app), model Claude Opus 5.5

Purpose of AI Use: AI was used to pick and configure the static analysis tools, add them to CI, read and sort the 69 findings, fix the real problems, and write down the reason for every rule that doesn't apply.

Chat Link or Prompt/Response: check Appendix A

AI-Suggested Content:

- Tools: PMD (code smells, error-prone and unused code) and SpotBugs with FindSecBugs (bugs and security vulnerabilities) for the Java backend, ESLint for `src/webapp/js`. These need no account or token. The AI suggested them over SonarCloud for that reason
- A "Static analysis" CI job that puts a findings table on the run's Summary page, uploads the reports, and fails while any finding is left. The Maven plugins are not bound to the build, so `mvn test` is unchanged for the team
- The baseline run (69 findings) saved in `documentation/static_analysis/reports/2026-12-01-baseline/`, with each group of findings given an ID (SA-01 to SA-17) in `documentation/static_analysis/README.md`
- One commit per finding group, each naming its ID and the report:
  - Real fixes: a possible null-pointer crash when a resume is uploaded without a name (SA-02), exceptions that lost their cause (SA-08), `equals()` calls that could crash on null (SA-09), email lowercasing that depended on the server's language (SA-10), a method returning null instead of an Optional (SA-06), a redundant null check in my own dashboard code (SA-03), and small cleanups
  - SA-01, CSRF protection turned off: the AI checked that the session cookie is already `SameSite=Lax` and `HttpOnly` and that every GET endpoint is read-only, then added a test so those settings can't be removed without failing the build, and documented the remaining risk
  - Rules turned off or adjusted, each with its reason in the config: 30 "may expose internal representation" warnings on Spring beans, records and resume bytes (SA-05), newlines in .docx XML (SA-04), log guards (SA-07), the standard stream-reading loop (SA-11), and the Spring Boot main class (SA-14)
- 2 new tests: `SessionCookieConfigTest` and `ResumeControllerTests.uploadRejectsAFileWithNoName`; extra cause checks in `ApplicationServiceTest`

Validation:

- After the fixes all three tools report 0 findings; that run is saved in `documentation/static_analysis/reports/2026-12-01-after-fixes/`
- All 217 unit tests pass (155 backend, 62 frontend) after the fixes
- Checked each finding in the code before deciding to fix or exclude it. Two of the four "assignment in condition" findings turned out not to be read loops, so they were rewritten instead of excluded
- Removed local file paths (with my user name) from the saved reports before committing them

Decision:

- Accepted: the three tools, the CI job failing on any finding, and all fixes
- Accepted: mitigating CSRF with the existing SameSite cookie and a test, instead of turning CSRF tokens on, which would mean changing every page's requests. Recorded as a remaining risk to fix before any public deployment
- Modified: the AI first planned to make `DemoApplication` a utility class with a private constructor, as PMD asked. That would stop Spring from creating it, so the rule was adjusted for that one annotation instead
- Modified: removed a sentence from the SpotBugs exclusion that claimed no class changes a list it was handed, because it hadn't been checked for every class

Reflection: Most findings were small, but SA-02 was a real crash path and SA-08 meant errors from the Claude API were logged without their original cause. Turning a rule off is only acceptable with a written reason, so every exclusion explains itself in the config. Making CI fail on any new finding means the count stays at zero instead of growing back before the demo.

Responsible Person: Maria-Francesca Staicu (40324837)

Appendix A: Prompt / Response history (Prompts are paraphrased.)

Prompt 1: "Set up static analysis in CI"

Response 1 (summary): The AI added PMD, SpotBugs with FindSecBugs and ESLint to a new CI job, saved the 69 baseline findings as SA-01 to SA-17, resolved each in its own linked commit (fixes, a tested CSRF mitigation, and documented exclusions), saved the 0-finding report, and updated the Sprint 4 plan, README and contribution log. Acceptance: Accepted after review.
