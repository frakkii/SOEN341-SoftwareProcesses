**Task ID/Title:** Job search, keyword, location, and category filtering, and job posting details view (Sprint 4)

**Purpose of AI Use:** Code generation and debugging to implement multi-criteria job search and filtering (by keyword, location, and job type/category) across the frontend and backend, as well as the interactive job posting details view.

**Chat Link or Prompt/Response:** https://claude.ai/share/b4dcafff-0e8f-4749-b310-78aff6a28190. Key prompts included: asking to wire up search and filter inputs on `jobs.html` to `/api/jobs` query parameters, implementing case-insensitive keyword and location matching in the backend, and displaying full job posting details without breaking the existing purple/pink theme.

**AI-Suggested Content:** Updated `JobPostingController.java`, `JobPostingService.java`, and `JobPostingRepository.java` to accept optional query parameters (`keyword`, `location`, `jobType`) and return matching open postings. On the frontend, updated `jobs.html` and `jobs.js` to send filter parameters dynamically, render the filtered job cards, and display the complete job description, deadline, and apply button in the details view.

**Validation:** Restarted the Spring Boot server locally (`http://localhost:8081`), logged in as a job seeker, and tested searching by partial job titles, filtering by city/location and job type, clearing active filters, and opening multiple job posting details views to verify that all returned listings matched the records in Supabase.

**Decision:** Used after manual testing and minor adjustments. Simplified the repository query logic so blank or unset filter fields cleanly fall back to returning all active postings, and ensured the frontend layout matched the rest of the CareerConnect styling.

**Reflection:** Claude significantly accelerated writing the backend filter query methods and wiring up the DOM rendering in `jobs.js`. Since Claude could not run the application directly, I tested all filter combinations locally against Supabase and verified edge cases such as empty search results and case-insensitive matching.

**Person:** Mario Habib

