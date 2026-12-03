# Static Analysis

The Sprint 4 guidelines (section 5.3) ask for a static analysis tool in the CI pipeline, with the bugs, vulnerabilities, code smells and maintainability issues it finds documented and fixed, and with commits linked to the analysis reports. This folder holds those reports and the list of findings.

## Tools

| Part | Tool | Finds | Rules |
|---|---|---|---|
| Backend (Java) | [PMD](https://pmd.github.io/) 7 through `maven-pmd-plugin` | Code smells, error-prone code, unused code, best practices | PMD's `quickstart` set, [src/backend/config/pmd-ruleset.xml](../../src/backend/config/pmd-ruleset.xml) |
| Backend (Java) | [SpotBugs](https://spotbugs.github.io/) with [FindSecBugs](https://find-sec-bugs.github.io/) | Bugs (null dereferences, redundant checks...) and security vulnerabilities (CSRF, injection, weak crypto...) | Effort max, medium threshold, [src/backend/config/spotbugs-exclude.xml](../../src/backend/config/spotbugs-exclude.xml) |
| Frontend (JavaScript) | [ESLint](https://eslint.org/) 9 | Undefined and unused variables, `==` instead of `===`, `var`, and ESLint's recommended rules | [eslint.config.js](../../eslint.config.js) |

Rules that don't fit the project are turned off in those files with the reason written next to them. Code is never silenced with inline comments.

## In CI

The **Static analysis** job in [.github/workflows/ci.yml](../../.github/workflows/ci.yml) runs on every push and pull request. It:
- puts a table of findings per tool on the run's **Summary** page
- uploads the full reports as the **static-analysis-reports** artifact
- **fails if any finding is left**, so new code has to be clean before it merges

## Running it locally

```powershell
cd src/backend
mvn compile pmd:pmd spotbugs:spotbugs     # reports: target/pmd.xml, target/spotbugsXml.xml
mvn compile pmd:check spotbugs:check      # same, but fails and prints each finding
```

```powershell
npm ci          # once, from the repository root
npm run lint
```

## Reports

| Run | Commit | PMD | SpotBugs | ESLint | Total |
|---|---|---:|---:|---:|---:|
| [2026-12-01 baseline](reports/2026-12-01-baseline/) | `main` at `74e4a1c`, before any fixes | 33 | 34 | 2 | **69** |
| [2026-12-01 after fixes](reports/2026-12-01-after-fixes/) | branch `quality/static-analysis` at `b07686c`, after SA-01 to SA-17 | 0 | 0 | 0 | **0** |
| [2026-12-03 after merging main](reports/2026-12-03-after-main-merge/) | branch at `daa2ab9`, after `main` brought in AI job matching (#211) | 1 | 1 | 0 | **2** |
| [2026-12-03 after fixes](reports/2026-12-03-after-fixes/) | branch at `693e7ae`, after SA-18 and SA-19 | 0 | 0 | 0 | **0** |

From the next run on, CI keeps the count at zero: the **Static analysis** job fails on any new finding, and its reports are in each run's artifact.

## Findings (2026-12-01 baseline)

Each finding has an ID. The commit that resolves it names the ID and links the baseline report; the Resolution column links back to that commit.

**Summary:** 69 findings in 17 groups. 11 groups fixed in the code (SA-02, SA-03, SA-06, SA-08 to SA-10, SA-12, SA-13, SA-15 to SA-17); 2 fixed with the rule adjusted for the rest (SA-11, SA-14); 1 security finding mitigated and guarded by a test (SA-01); 3 rules judged not to apply here and turned off with a written reason (SA-04, SA-05, SA-07).

| ID | Tool, rule | Where | Count | Type | What it means | Resolution |
|---|---|---|---:|---|---|---|
| SA-01 | SpotBugs `SPRING_CSRF_PROTECTION_DISABLED` (CWE-352) | `SecurityConfig` | 1 | Vulnerability | CSRF protection is off, and login uses a session cookie, so another site could make a signed-in user's browser send requests | **Mitigated** ([2ecaeb7](https://github.com/frakkii/SOEN341-SoftwareProcesses/commit/2ecaeb7)): the session cookie is already `SameSite=Lax` and `HttpOnly` and every GET endpoint is read-only, so browsers don't send the cookie with requests other sites start. `SessionCookieConfigTest` fails if either setting is removed. Rule excluded for `SecurityConfig` with this reason. See *Remaining risk* below |
| SA-02 | SpotBugs `NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE` (CWE-476) | `ResumeController.uploadResume` | 1 | Bug | `getOriginalFilename()` is called twice; the second call can return null and crash | **Fixed** ([2dc10f8](https://github.com/frakkii/SOEN341-SoftwareProcesses/commit/2dc10f8)): the name is read once; new test `uploadRejectsAFileWithNoName` |
| SA-03 | SpotBugs `RCN_REDUNDANT_NULLCHECK_OF_NONNULL_VALUE` | `RecruiterDashboardService.statusOf` | 1 | Code smell | `JobPosting.getStatus()` already turns a missing status into Open, so the null check is dead code | **Fixed** ([59a8c51](https://github.com/frakkii/SOEN341-SoftwareProcesses/commit/59a8c51)): `getStatus()` used directly |
| SA-04 | SpotBugs `VA_FORMAT_STRING_USES_NEWLINE` | `DocxWriter` | 1 | Bad practice | A text block passed to `formatted()` contains line breaks (`\n`); SpotBugs suggests `%n`, the platform's line separator | **Not applicable** ([18b7bae](https://github.com/frakkii/SOEN341-SoftwareProcesses/commit/18b7bae)): the newlines are in .docx XML and must be `\n` on every system; `%n` would make Windows and Linux write different files. Excluded for `DocxWriter` |
| SA-05 | SpotBugs `EI_EXPOSE_REP`, `EI_EXPOSE_REP2` (CWE-374) | Controllers, services, DTO records, `Resume` | 30 | Maintainability | Objects keep or return a mutable list, map, array or injected bean instead of a copy | **Not applicable** ([18b7bae](https://github.com/frakkii/SOEN341-SoftwareProcesses/commit/18b7bae)): injected Spring beans (shared singletons by design), request and response records, and resume bytes, where copying would double memory per upload. Excluded with that reason |
| SA-06 | PMD `ReturnEmptyCollectionRatherThanNull` (priority 1) | `DocxText`:118 | 1 | Error-prone | `documentXml()` returns `null` when the file has no `word/document.xml`, so every caller must remember to check | **Fixed** ([49068d7](https://github.com/frakkii/SOEN341-SoftwareProcesses/commit/49068d7)): returns `Optional<byte[]>` |
| SA-07 | PMD `GuardLogStatement` | `ClaudeResumeAdvisor`:119 | 1 | Performance | A log call's arguments are built even when that log level is off | **Rule turned off** ([d821e83](https://github.com/frakkii/SOEN341-SoftwareProcesses/commit/d821e83)): only warn and error logs on rare failures, with SLF4J placeholders |
| SA-08 | PMD `PreserveStackTrace` | `ClaudeResumeAdvisor`, `ApplicationService`, `ResumeContentReader` | 8 | Maintainability | A caught exception is replaced by another without keeping it as the cause, which loses the stack trace | **Fixed** ([a5e5195](https://github.com/frakkii/SOEN341-SoftwareProcesses/commit/a5e5195)): new `ApplicationException(status, message, cause)`, used in all 8 places; `ApplicationServiceTest` checks the cause is kept. Users see the same messages |
| SA-09 | PMD `LiteralsFirstInComparisons` | `AuthController`, `ResumeContentReader` | 5 | Error-prone | `value.equals("x")` throws if `value` is null; `"x".equals(value)` doesn't | **Fixed** ([7761245](https://github.com/frakkii/SOEN341-SoftwareProcesses/commit/7761245)): `RECRUITER.equals(role)`, `"%PDF-".equals(...)` |
| SA-10 | PMD `UseLocaleWithCaseConversions` | `AuthController` | 2 | Error-prone | `toLowerCase()` without a locale changes letters differently on some systems (e.g. Turkish `I`) | **Fixed** ([7761245](https://github.com/frakkii/SOEN341-SoftwareProcesses/commit/7761245)): `toLowerCase(Locale.ROOT)` for emails |
| SA-11 | PMD `AssignmentInOperand` | `DocxText`, `DocxWriter`, `ResumeController` | 4 | Code smell | `while ((n = in.read(buf)) != -1)` style loops | **Fixed and rule adjusted** ([d821e83](https://github.com/frakkii/SOEN341-SoftwareProcesses/commit/d821e83)): two rewritten (`ResumeController`, `DocxWriter`); the rule now allows the standard stream-reading loop (`DocxText`) |
| SA-12 | PMD `LambdaCanBeMethodReference` | `ClaudeResumeAdvisor`, `SecurityConfig` | 2 | Code smell | A lambda that only calls one method | **Fixed** ([b9ec456](https://github.com/frakkii/SOEN341-SoftwareProcesses/commit/b9ec456)) |
| SA-13 | PMD `UncommentedEmptyConstructor`, `UncommentedEmptyMethodBody` | 6 JPA entities, `DocxText` | 7 | Maintainability | Empty constructors and methods with no comment saying why | **Fixed** ([b9ec456](https://github.com/frakkii/SOEN341-SoftwareProcesses/commit/b9ec456)): each says why it is empty (JPA, ignored XML warnings) |
| SA-14 | PMD `UseUtilityClass` | `DemoApplication` | 1 | Code smell | A class with only static methods | **Rule adjusted** ([b07686c](https://github.com/frakkii/SOEN341-SoftwareProcesses/commit/b07686c)): Spring creates the `@SpringBootApplication` class, so it can't have a private constructor; the rule skips that annotation only |
| SA-15 | PMD `UnnecessaryImport` | `JobPostingController` | 2 | Code smell | Unused imports | **Fixed** ([b9ec456](https://github.com/frakkii/SOEN341-SoftwareProcesses/commit/b9ec456)) |
| SA-16 | ESLint `no-unused-vars` | `src/webapp/js/feed.js`:6 | 1 | Code smell | `store` is unpacked from `CC` but never used | **Fixed** ([b9ec456](https://github.com/frakkii/SOEN341-SoftwareProcesses/commit/b9ec456)) |
| SA-17 | ESLint `no-undef` | `src/webapp/js/notifications.js`:16 | 1 | Configuration | `CCNotifications` comes from `notificationLogic.js`, which ESLint doesn't know about | **Fixed** ([d40a379](https://github.com/frakkii/SOEN341-SoftwareProcesses/commit/d40a379)): `CCNotifications` declared as a shared global in `eslint.config.js` |

## Findings after merging main (2026-12-03)

Merging `main` brought in AI job matching (PR #211), which moved the Claude call from `ClaudeResumeAdvisor` into a shared `ClaudeCalls` class. The merge left this branch's SA-08 helper behind in `ClaudeResumeAdvisor` without its imports, so the backend didn't compile. [daa2ab9](https://github.com/frakkii/SOEN341-SoftwareProcesses/commit/daa2ab9) moves the SA-08 (exception kept as the cause) and SA-12 (method reference) fixes into `ClaudeCalls`. The analysis then found 2 new findings in the job matching code:

| ID | Tool, rule | Where | Count | Type | What it means | Resolution |
|---|---|---|---:|---|---|---|
| SA-18 | PMD `SimplifyBooleanReturns` | `JobKeywords.contains` | 1 | Code smell | An `if` that returns `false` followed by `return condition` can be one expression | **Fixed** ([a6d09a1](https://github.com/frakkii/SOEN341-SoftwareProcesses/commit/a6d09a1)): `return !k.isEmpty() && ...`; `DemoJobMatcherTest` still passes |
| SA-19 | SpotBugs (FindSecBugs) `POTENTIAL_XML_INJECTION` (CWE-91) | `ClaudeJobMatcher.postingsText` | 1 | Vulnerability | Posting text from recruiters is added inside `<posting>` tags without XML escaping | **Mitigated** ([693e7ae](https://github.com/frakkii/SOEN341-SoftwareProcesses/commit/693e7ae)): no XML parser reads this text, it is a prompt for Claude. `ClaudeCalls.dataText` already swaps `<` and `>` for look-alike characters, so a posting can't close its tag or pose as another posting or an instruction; `ClaudeJobMatcherTest.postingsCantCloseTheirTagsEarly` fails if that is removed. Excluded for that one method with this reason |

## Remaining risk (SA-01, CSRF)

`SameSite=Lax` is a strong defense in current browsers but not a complete one: very old browsers ignore it, and a page on the same site (for example another app on the same domain) is not blocked. Full CSRF protection would mean turning Spring Security's CSRF tokens back on and sending the token with every `fetch()` that changes data, on every page. That is a larger change than Sprint 4 needs for a locally run class project. If the app is deployed publicly, it should be done then.

## Limitations

- Inline `<script>` blocks inside the `.html` pages are not checked by ESLint. Logic worth checking goes in `src/webapp/js/`
- Tests are not analyzed by PMD or SpotBugs (only production code), but ESLint checks the frontend tests
