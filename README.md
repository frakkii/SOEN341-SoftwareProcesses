# CareerConnect

## Project Description
CareerConnect is a web-based platform that brings the entire job search into one place. Job seekers can build a profile, upload and manage multiple versions of their resume, search and apply for jobs, and track every application from submission to final decision. Recruiters can post openings, review applicants, and update candidates on their status, so both sides of the hiring process work from the same up-to-date information.

## Primary Users
Job seekers are students, recent graduates, and working professionals who apply to many positions at once and need a reliable way to stay organized. Recruiters are hiring managers and HR staff who need a simple way to publish listings, collect applications, and communicate progress to candidates.

## Problem
Today's job search is fragmented. Applications are scattered across company career pages, job boards, and email, and most job seekers fall back on spreadsheets or memory to keep track. As a result, they miss deadlines, forget to follow up after interviews, lose track of which resume version they sent to which employer, and often never hear back about where they stand. Recruiters face the mirror image of this problem: candidate information arrives through multiple channels, and keeping applicants informed is time-consuming, so many simply go silent.

## Solution
CareerConnect gives job seekers a single dashboard for their search. Users can search and filter job listings by title, location, job type, and keywords, then apply directly with a resume selected from their saved versions. Each application appears on a tracker with a clear status (Applied, Interview, Offered, or Rejected) that the user or the recruiter can update. The platform sends reminders for upcoming application deadlines, scheduled interviews, and follow-ups that are due, so nothing slips through the cracks. Users can also add personal notes to each application, such as interviewer names or questions to prepare.

On the recruiter side, CareerConnect lets employers create, edit, and close job postings, view the list of applicants for each position, access submitted resumes, and move candidates through the hiring stages. Status changes made by the recruiter are reflected immediately in the job seeker's tracker, which reduces uncertainty for candidates and cuts down on repetitive status-update emails for recruiters.

## Team Members
| Name | Student ID | GitHub Username |
|------|-----------|-----------------|
| Maria-Francesca Staicu | 40324837 | @frakkii |
| Audrey Prevost | 40027535 | @MothMother |
| Donald Champ | 40270957 | @dchamp214 |
| Shanza Riasat | 40337845 | @Shanza687 |
| Mario Habib | 40283335 | @MarioHabib33 |
|  Hirushi Rathnayaka | 40237379 | @hirurathnayaka77 | 
| Dani Tannir  |  40298707  |  @datannir-bit  |

## Technologies Used
- Frontend: HTML/CSS/JavaScript (served by Spring Boot)
- Backend: Spring Boot (Java 17)
- Database: PostgreSQL hosted on Supabase (schema managed with Flyway)
- AI Integration: AI line-by-line resume suggestions with the Claude API (Anthropic Java SDK, model `claude-opus-5-5`); runs in demo mode without an API key (see [AI resume suggestions](#ai-resume-suggestions)); AI job recommendations from the resume and profile (see [AI job matching](#ai-job-matching))
- Testing tools: JUnit (Spring Boot Test) for the backend, Node's built-in test runner for frontend logic; both run in GitHub Actions CI
- Hosting/Deployment: Currently run locally; deployment platform to be confirmed.

## Running the Web App

### What you need
- **Java 17 or newer.** Check with `java -version`. You don't need to install Maven; the project includes its own copy (`mvnw`).
- **Git**, to clone the repository.

### 1. Get the code
```bash
git clone git@github.com:frakkii/SOEN341-SoftwareProcesses.git
cd SOEN341-SoftwareProcesses
```

### 2. Set the database password
The app stores everything in the team's Supabase database. The password is `soen341proj`. Set it in the same terminal you'll start the app from:

| Terminal | Command |
|---|---|
| macOS / Linux / Git Bash | `export SUPABASE_DB_PASSWORD='soen341proj'` |
| Windows PowerShell | `$env:SUPABASE_DB_PASSWORD='soen341proj'` |
| Windows Command Prompt | `set SUPABASE_DB_PASSWORD=soen341proj` |

This only lasts until you close the terminal, so set it again each time you open a new one.

### 3. Start the app
Run this from the repository root:

| Terminal | Command |
|---|---|
| macOS / Linux / Git Bash | `./run.sh` |
| Windows PowerShell | `.\run` |
| Windows Command Prompt | `run` |

The first start takes a minute or two while dependencies download. The app is ready when the output shows `Started DemoApplication`.

### 4. Open it
Go to **http://localhost:8081**. You can register a job seeker or recruiter account there and sign in. Job seekers can upload their resume under **My Tools → My CVs & Cover Letters**.

Stop the app with **Ctrl+C** in its terminal. If it's running somewhere you can't reach (another terminal, your IDE, or a copy left behind), run this from the repository root to stop whatever is using port 8081:

| Terminal | Command |
|---|---|
| macOS / Linux / Git Bash | `./stop.sh` |
| Windows PowerShell | `.\stop` |
| Windows Command Prompt | `stop` |

Add a port number to stop a copy on another port, e.g. `.\stop 8082`.

### If the app won't start
Maven ends every failed start with the same message, `Process terminated with exit code: 1`. The real reason is printed **above** it, so scroll up. The run scripts check the first two causes for you before starting:

| You see (above the Maven error) | Fix |
|---|---|
| `SUPABASE_DB_PASSWORD is not set`, or `password authentication failed` / `no password was supplied` | Set the password in this terminal (step 2), then run again |
| `Port 8081 is already in use` / `Web server failed to start. Port 8081 was already in use.` | Another copy is running. Run `.\stop` (or `./stop.sh`), then run again |
| `max clients reached` / `MaxClientsInSessionMode` | Too many copies of the app are connected to Supabase at once. Stop copies you aren't using (yours or ones left running in an IDE) and try again |
| `UnknownHostException` or `Connection refused` | No internet connection, or a network that blocks port 5432 (some campus/public Wi-Fi). Try another network |
| Anything else | Copy the lines starting at the first `ERROR` or `Caused by` and share them with the team |

### AI resume suggestions
Job seekers can click **Suggest improvements** under **My Tools → My CVs & Cover Letters**. The AI goes through their current resume (PDF or DOCX) line by line and suggests rewrites. They accept or reject each one, and where a suggestion needs a figure the AI doesn't know (shown as a box, like `[X%]`), they type in their real number. They can then download the improved resume and a report of every suggestion (both .docx), or save the improved resume as their new resume version. It uses the Claude API, which needs an Anthropic API key:

| Terminal | Command |
|---|---|
| macOS / Linux / Git Bash | `export ANTHROPIC_API_KEY='your-key'` |
| Windows PowerShell | `$env:ANTHROPIC_API_KEY='your-key'` |
| Windows Command Prompt | `set ANTHROPIC_API_KEY=your-key` |

Without a key the app runs the feature in **demo mode**: it returns sample suggestions clearly labeled as not a real AI review, so the feature can be shown and tested without a key or any cost. The tests and CI always use demo mode. Never commit a key to the repository. Each click on **Suggest improvements** is a paid API call, so share a key only with teammates who need it. To use a different model, set `CAREERCONNECT_AI_MODEL`.

### AI job matching
Job seekers see **Recommended for you** at the top of **Postings** (`jobs.html`): up to 5 open postings that fit their current resume and profile skills, each with a short reason and the keywords it shares with their resume, from `GET /api/jobs/recommendations`. Only open postings they haven't applied to are considered. It uses the same `ANTHROPIC_API_KEY` as the resume suggestions; without a key it runs in **demo mode**, which ranks postings by keyword overlap and labels every result as a demo. A result is reused for 15 minutes while the resume, profile and postings stay the same, so reopening the page doesn't make another paid call. Validation, limitations and privacy notes are in [AI_FEATURE_VALIDATION.md](documentation/ai_features/AI_FEATURE_VALIDATION.md#2-ai-job-matching).

### Recruiter dashboard
Recruiters land on **Home** (`recruiterhome.html`), which summarizes their hiring from `GET /api/recruiter/dashboard`: open, closed and closing-soon jobs, total applicants, applicants new this week and those still awaiting review, an applicant pipeline by stage, and a feed of the latest applications and status changes. **Your jobs** has Active and Archived tabs, and each job links to its applicants and to its edit dialog on **Jobs** (Manage postings). Only the recruiter's own postings are counted.

### Making changes
- **Frontend** files (HTML/CSS/JS) are in `src/webapp/`. **Backend** code (Spring Boot) is in `src/backend/`. The one app serves both the pages and the API (`/api/...`).
- Restart the app after any change, including frontend edits, since the pages are copied into the app when it starts.
- Run the tests with `./mvnw test` from `src/backend` (`.\mvnw test` on Windows). They use a temporary in-memory database, so they don't need the password and never touch Supabase.
- Run the frontend unit tests from the repository root with `node --test src/webapp/tests/` (needs Node 20+). Page logic that is worth testing goes in its own file in `src/webapp/js/` with no DOM code, like `recruiterDashboard.js`.
- Static analysis runs in CI and fails on any finding. Check before pushing: `mvn compile pmd:check spotbugs:check` from `src/backend`, and `npm ci` (once) then `npm run lint` from the root. Rules, reports and why some rules are off: [documentation/static_analysis/](documentation/static_analysis/README.md).

### Repository layout
| Folder | Contents |
|---|---|
| `src/backend/` | Spring Boot app: `controller/`, `service/`, `repository/`, `model/`, `dto/`, `config/`, `exception/` under `src/main/java`; Flyway migrations in `src/main/resources/db/migration`; JUnit tests in `src/test` |
| `src/webapp/` | Pages (`*.html`), styles (`css/`), browser scripts (`js/`) and their Node unit tests (`tests/`) |
| `.github/workflows/` | CI: backend build and tests, frontend unit tests |
| `documentation/` | Sprint plans (`sprint_planning/`), acceptance tests and results (`acceptance_tests/`), AI feature validation (`ai_features/`), team process, contribution logs |
| `minutes/` | Meeting minutes and the template |
| `AI_logs/<name>/SprintN/` | Each member's AI usage logs and sprint PDF reports |
| `submissions/` | Sprint summary reports |
| root scripts | `run` and `stop` (`.sh` and `.cmd`) to start and stop the app |

### Troubleshooting
| Problem | Fix |
|---|---|
| `Port 8081 was already in use` | Another copy of the app is still running, probably in another terminal or IDE. Stop it with `.\stop` (`./stop.sh` in Git Bash), or start this one on another port: `./run.sh -Dspring-boot.run.arguments=--server.port=8082` |
| `password authentication failed` or a missing-password error | The password isn't set in this terminal. Repeat step 2. |
| `max clients reached` | Supabase allows about 15 connections and each running app holds up to 10. Close any copies of the app you're not using. |
| `Migration checksum mismatch` or `Detected applied migration not resolved locally` | Your code's database migrations don't match what's in Supabase. Pull the latest `main`; if it still happens, see the Database section below. |
| `java: command not found` or `release version 17 not supported` | Install Java 17+ and make sure `java -version` shows it. |

### Database
- **Connection settings:** these are in `src/backend/src/main/resources/application.properties`. To use a different database, set `SUPABASE_DB_URL` (a JDBC URL such as `jdbc:postgresql://<host>:5432/postgres?sslmode=require`) and `SUPABASE_DB_USER` along with the password.
- **Tables:** job seekers are in `person_user`, recruiters in `employer_user`, and each job seeker's resume in `resume`.
- **Migrations:** the schema is managed by Flyway files in `src/backend/src/main/resources/db/migration`, which run automatically when the app starts. `common/` works on every database; `postgresql/` and `h2/` hold the few statements that differ between Supabase and the test database.
- **Changing the schema:** add a new `V<next number>__description.sql` file (in `common/` unless it needs database-specific SQL). Don't edit a migration that has already run, and don't change tables in the Supabase dashboard. Merge new migrations to `main` promptly: once one runs against Supabase, everyone else's app needs the same file to start.

## Proposed Features
The following proposed features define the overall scope of CareerConnect.

Features Based on AI-Generated User Stories
- Account registration: Allow job seekers to create an account to access platform features.
- Resume upload and updates: Allow job seekers to upload and update their resume so recruiters can review their qualifications.
- Job search and filtering: Search and filter job postings by location, industry, and job type.
- Application submission: Apply for jobs directly through the platform.
- Application status tracking: Track applications through the Applied, Interview, Offered, and Rejected stages.
- Deadline notifications: Notify job seekers about upcoming application deadlines.
- Saved jobs and favourites: Save interesting job postings to revisit later.
- Job posting management: Allow recruiters to create and manage job postings.
- Applicant review: Allow recruiters to view the applicants for each posting.
- AI-generated resume feedback: Use Generative AI to provide feedback that helps job seekers improve their resume before applying.

Team-Generated User Stories and Features

- The following features originated from the team and are identified by the human-generated labels in the project backlog.
- Application withdrawal: Allow job seekers to withdraw applications for positions they are no longer interested in.
- Application summary dashboard: Display applications summarize applications by status so job seekers can see their progress at a glance.
- Multiple resume versions: Allow job seekers to store different versions of their resume and select the most suitable version for each application.
- Password recovery: Allow users to reset a forgotten password through email.
- Messaging: Allow job seekers to communicate with recruiters and other users about job opportunities.

## Repository Link
https://github.com/frakkii/SOEN341-SoftwareProcesses.git
