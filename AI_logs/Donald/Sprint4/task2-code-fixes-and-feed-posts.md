Task: Look for obvious code and UI improvements, fix `npm test` and the duplicated HTML escape helpers, and save home feed posts to the database with sample posts from several accounts

Date: 2026-12-03

AI Tool: Claude Code (VS Code extension), model Claude Opus 5.5



Purpose of AI Use: I used Claude to scan the frontend and backend for obvious problems, make two small code-quality fixes, and implement a feature: home feed posts were only kept in the browser (two hard-coded sample posts, and new posts disappeared on refresh), so I had Claude save them in the database and seed sample posts from different job seeker and recruiter accounts.



Chat Link or Prompt/Response: see Appendix A

AI-Suggested Content:
- Review: no TODOs or debug logging; lint and static analysis clean; user data is escaped everywhere it is put into the page. Suggestions: the Favourites tile still said "Coming soon" (another member is building it), the feed's sample posts, an `alert()` on the recruiter postings page, the broken `npm test` script, the escape helper copied in 6 files, and the slow single request in the AI resume suggestions
- Fixes (PR #222):
  - `package.json`: `npm test` now runs `src/webapp/tests/*.test.js`, the same command as CI
  - The resume, recruiter applicants and recruiter postings pages use the shared `CC.esc` / `RC.esc`; `charts.js` keeps its own copy because it also runs in Node tests. `CC.esc` now shows nothing instead of "null" for an empty value
  - Claude caught that one file uses Windows line endings and that a `sed` edit had rewritten all of its lines, so it restored the file and redid the one-line change
- Feed posts:
  - Migration `V16__create_feed_posts.sql`: a `feed_post` table (author role and id, text, optional photo, job lead flag, optional event, date), 7 sample accounts and 8 sample posts dated a few hours to a few days back. Claude checked every branch first to make sure no one else had used version 16
  - Sample accounts use `example.com` addresses and a password value that no login can match, so nobody can sign in as them
  - `FeedPost`, `FeedPostRepository`, `FeedPostService` and `FeedPostController`: list the 30 newest posts with the author's name and headline (or "Recruiter at {company}"), create a post, delete your own post (403 for anyone else)
  - Checks: text required and at most 2000 characters; a photo must be a base64 PNG, JPEG, GIF or WebP data URL under about 1.5 MB, so a script, a link or broken HTML can't be stored as a photo
  - `feed.js`: loads posts and jobs together and alternates them, shows "3h ago" style times, saves posts from the composer, and adds a Delete button with a confirmation on your own posts. The photo address is now escaped too



Validation:
- Fixes: `npm test` 74/74 on Node 22, lint clean, and the inline scripts of the 3 edited pages passed `node --check`
- Feed posts: 8 new backend tests (signed-out access refused, sample posts listed, sample accounts can't log in, a post is saved and marked as mine only for its author, recruiters show their company, a photo is accepted, invalid text and photos refused, only the author can delete). The first run caught a mistake in my test (it expected 9 sample posts instead of 8). Final run: 208 backend tests and 74 frontend tests pass, lint is clean, PMD and SpotBugs report 0 findings
- Ran the app on a local H2 database file first, so the shared database wasn't changed before the code was checked: registered, logged in, saw the 8 sample posts, created and deleted a post through the API
- Then ran it on Supabase: migration 16 applied cleanly on PostgreSQL 17, and I tested posting, refreshing and deleting in the browser myself
- Not done: likes and comments are still not saved



Decision:
- Not touching the Favourites tile, since another member is building it: my decision
- Fixing `npm test` and the escape helpers, leaving the `alert()` and the AI request size for later: my choice
- Sample posts belong to sample accounts that can't log in, rather than to my teammates' real test accounts: Accepted
- Any signed-in job seeker or recruiter can read and post; only the author can delete: Accepted
- Testing on a local database before running the migration on the shared Supabase database: Accepted
- Keeping likes and comments unsaved for now: Accepted



Reflection: The most useful part was the checking around the feature, not the code itself: Claude confirmed version 16 was free on every branch, tested the migration on a local copy before it touched the shared database, and wrote tests that showed the sample accounts can't be logged into. The photo check matters because a post's photo is put straight into the page, so only accepting real image data closes off a way to inject a script. The first test run failing on my own wrong count was a reminder to read failures before assuming the code is wrong.

Responsible Person: Donald Champ (40270957)



Appendix A: Prompt / Response history
(Prompts are paraphrased.)

Prompt 1: "Is there any obvious code or UI improvements we could make?"

Response 1 (summary): Claude scanned the code and listed improvements in order of how visible they would be in the demo video.
Validation: Accepted as a list; I picked which ones to do.

Prompt 2: "1 is being worked on by another group member. Maybe fix 4 and 5."

Response 2 (summary): Claude fixed `npm test` and replaced the duplicated escape helpers on a new branch, then ran the tests, lint and a syntax check.
Validation: Accepted. Committed, pushed and merged as PR #222.

Prompt 3: "Could we set it up that posts are saved to the db? Create some more sample posts from various user accounts too."

Response 3 (summary): Claude added the migration, backend endpoints, frontend changes, sample accounts and posts, and 8 tests, and ran the app on a local database.
Validation: Accepted. 208 backend tests pass.

Prompt 4: "Can you run the app with Supabase for me to test?"

Response 4 (summary): Claude restarted the app on Supabase; migration 16 applied cleanly.
Validation: I tested posting, refreshing and deleting in the browser. It works.

Prompt 5: "Write to my contribution and AI log."

Response 5 (summary): Claude added the fixes and the feed posts feature to my Sprint 4 contributions and drafted this log from the session.
Validation: Draft written by Claude from the session. I review and edit it before submitting.
