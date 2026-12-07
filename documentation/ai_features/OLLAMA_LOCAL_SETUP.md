# Use Qwen 3.5 locally with Ollama

CareerConnect's resume suggestions and tailored job recommendations can use a local Ollama server instead of sending resume/profile data to Anthropic. The Spring Boot backend calls Ollama; the browser does not call port 11434 directly.

## 1. Start Ollama and fetch the model

Install Ollama for your operating system, then run:

```sh
ollama pull qwen3.5:9b
ollama run qwen3.5:9b
```

The `run` command verifies the model is available. You can exit its chat after it responds; keep the Ollama service running. By default, Ollama serves its API at `http://localhost:11434`.

## 2. Configure and start CareerConnect

Set the model/provider in the same terminal used to start the Spring Boot application. Ollama is already the default, but these settings make it explicit:

macOS/Linux/Git Bash:

```sh
export CAREERCONNECT_AI_PROVIDER=ollama
export CAREERCONNECT_AI_MODEL=qwen3.5:9b
export OLLAMA_BASE_URL=http://localhost:11434
export SUPABASE_DB_PASSWORD='your-database-password'
./run.sh
```

Windows PowerShell:

```powershell
$env:CAREERCONNECT_AI_PROVIDER='ollama'
$env:CAREERCONNECT_AI_MODEL='qwen3.5:9b'
$env:OLLAMA_BASE_URL='http://localhost:11434'
$env:SUPABASE_DB_PASSWORD='your-database-password'
.\run
```

Open `http://localhost:8081`, sign in as a job seeker, and try **Suggest improvements** on a current resume or **Recommended for you** on Postings. The existing demo flag is false for Ollama results. The resume review and job matcher keep the app's current JSON DTOs, so the existing acceptance/save and recommendation validation flows remain in place.

If the backend is in a container, `localhost` refers to that container, not the host running Ollama. Set `OLLAMA_BASE_URL` to a host address reachable from the backend container. Do not expose Ollama's unauthenticated API to an untrusted network; keep it bound to localhost or protect it behind a trusted network boundary.

## Behavior and limitations

- Resume files are handled by the backend and sent to the configured Ollama endpoint. DOCX resumes use the existing text extractor; PDF resumes are extracted locally with PDFBox and sent as text. Scanned/image-only PDFs need OCR or a text-based resume.
- Ollama must be running and `qwen3.5:9b` must be pulled. An unavailable server or malformed model response produces an error instead of silently labeling sample output as real AI.
- Resume suggestions and recommendations are AI-generated and can be wrong. Users should verify all suggested edits, job fit, and any placeholder numbers before using them.
- The service uses Ollama's `/api/chat` endpoint with JSON mode and then deserializes into the application's `ResumeOptimization` and `JobMatches` records. The recommendation service still filters out unknown posting IDs and skills.
- To use sample outputs without Ollama, set `CAREERCONNECT_AI_PROVIDER=demo`. To explicitly use Claude, set `CAREERCONNECT_AI_PROVIDER=anthropic`, `ANTHROPIC_API_KEY`, and optionally `CAREERCONNECT_AI_MODEL`.

Run backend tests from `src/backend` with `./mvnw test` (or `mvnw.cmd test` on Windows).
