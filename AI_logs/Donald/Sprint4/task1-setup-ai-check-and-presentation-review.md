Task: Get the latest version of the project, check that both AI features work, run the app, and review the GitHub repository against the Sprint 4 presentation guidelines (Part 2)

Date: 2026-12-03

AI Tool: Claude Code (VS Code extension), model Claude Opus 5.5



Purpose of AI Use: I used Claude to update my local copy, install what the merged code needed, verify that our two AI features are implemented and tested, start the app, and check whether the repository has the examples the Part 2 GitHub review asks for.



Chat Link or Prompt/Response: see Appendix A

AI-Suggested Content:
- Update: my branch `feature/ai-resume-optimizer` had already been merged and deleted on GitHub, so Claude switched to `main` and fast-forwarded 110 commits
- Setup: `npm install` for the new frontend tooling (ESLint) and the backend Maven dependencies. Claude found that `npm test` fails on Node 22 because the script passes a folder, while CI uses Node 20; the tests pass when the test files are given directly. Not changed, since `package.json` is shared
- AI feature check: both features are connected from the page to the backend to the Claude API (resume suggestions on the resume page, AI job matching under Recommended for you on Postings). The Claude calls use model `claude-opus-5-5`, structured output and the refusal fallback. Both fall back to a labeled demo mode without `ANTHROPIC_API_KEY`
- Running the app: started locally against Supabase. The database was already up to date, and both AI features started in demo mode because no API key was set
- Presentation review: compared the repository with the Part 2 checklist and listed what is ready and what is missing (see Validation)



Validation:
- Tests: 193 backend tests and 74 frontend tests pass; ESLint is clean; the backend compiles
- App: started successfully on port 8081; the startup log confirmed demo mode for both AI features
- GitHub review findings, checked through the GitHub API:
  - Ready: wiki (5 pages), sprint milestones, labels, user story #10 broken into sub-issues, CI with backend, frontend and static analysis jobs, a failed CI run fixed in #219, static analysis baseline and after-fix reports, unit and acceptance test examples (AT-38)
  - Gaps: no merged pull request has an approving or change-requesting review; several finished issues are still open (#215, #6, #155); all milestones are still open; pull requests have no labels; neither AI feature has been tested with a real API key (AT-31 and AT-38 passed in demo mode only)
- Not verified: the project board and the Contributors page (need a signed-in account), and a real Claude response (no API key in this session)



Decision:
- Switching to `main` instead of staying on my merged branch: Accepted
- Not changing the shared `npm test` script without asking the team: Accepted
- Using a real review on an open pull request (#220 or #208) as the code review example, instead of adding comments to old merged pull requests: Accepted
- Setting my own API key only in my own terminal, never in the chat or the repository: Accepted



Reflection: The AI was most useful as a checker: it ran the full test suite, confirmed the AI features fall back safely without a key, and compared our repository with the grading checklist. The biggest finding was that our pull requests were merged without reviews, which our own process says should not happen, so we need a real review example before the presentation.

Responsible Person: Donald Champ (40270957)



Appendix A: Prompt / Response history
(Prompts are paraphrased.)

Prompt 1: "Could you get the most recent version?"

Response 1 (summary): My branch was merged and deleted on GitHub; Claude switched to `main` and pulled 110 commits.
Validation: Accepted.

Prompt 2: "Install whatever is necessary."

Response 2 (summary): Ran `npm install` and downloaded the Maven dependencies; lint and the backend compile passed; found the Node 22 `npm test` issue.
Validation: Accepted.

Prompt 3: "Are all our features properly implemented, specifically our two AI features? How would I run the program with the AI features working?"

Response 3 (summary): Checked the AI code and its wiring, ran the backend tests (193 pass), and explained how to run with an API key.
Validation: Accepted.

Prompt 4: "Can you run it now?"

Response 4 (summary): Started the app in demo mode, since no API key was set, and explained how to set one safely.
Validation: Accepted.

Prompt 5: "Review our GitHub and make sure we have proper examples for the presentation."

Response 5 (summary): Checked the repository against the Part 2 guidelines and listed what is ready, what is missing and what to fix first.
Validation: Accepted.

Prompt 6: "Update my member contributions and Sprint 4 AI log."

Response 6 (summary): Claude updated my section of the Sprint 4 contributions and drafted this log from the session.
Validation: Draft written by Claude from the session. I review and edit it before submitting.
