# Smart Meeting Summary Generator

Prototype app that accepts meeting notes/transcripts and generates a structured summary:
- Agenda
- Key decisions
- Action items (with owners and due dates when available)

Tech stack:
- Frontend: React + Vite (HTML/CSS/JS)
- Backend: Java 17, Spring Boot (Web, Data JPA)
- Database: MySQL (use MySQL Workbench to manage)
- AI: Cursor API (OpenAI-compatible chat completions)

Key features:
- Input raw text or simulated transcripts
- AI identifies main topics, key decisions, and action items
- Optional RAG using recent meetings for continuity
- Hallucination management: strict prompting, JSON schema, and confidence handling
- User can regenerate just one section (agenda, decisions, or action items)
- User-editable summary with save

Project structure:
- summary genrator/
  - backend/ (Spring Boot project)
  - frontend/ (Vite React app)

Prerequisites:
- Java 17
- Maven 3.8+
- Node.js 18+
- MySQL 8.x (use MySQL Workbench to configure/inspect)

Environment variables (backend):
- CURSOR_API_BASE_URL (default: https://api.cursor.sh/v1)
- CURSOR_API_KEY (required)
- CURSOR_API_MODEL (default: gpt-4o-mini; set to your Cursor-supported model)
- SPRING_DATASOURCE_URL (optional override)
- SPRING_DATASOURCE_USERNAME
- SPRING_DATASOURCE_PASSWORD

Quick start:
1) Database:
- Create a database named summarygen in MySQL:
  CREATE DATABASE summarygen CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
- Ensure a user with appropriate privileges and note credentials.

2) Backend:
- cd "summary genrator/backend"
- Configure application.properties (or set env vars) with your DB credentials and Cursor API key.
- Run: mvn spring-boot:run
- Backend starts on http://localhost:8080

3) Frontend:
- cd "summary genrator/frontend"
- npm install
- npm run dev
- Frontend on http://localhost:5173

API overview:
- POST /api/meetings
  - body: { title, content, meetingDate?, usePast? }
  - creates a meeting and generates a summary (RAG if usePast=true)
- POST /api/meetings/{id}/summarize?section=agenda|keyDecisions|actionItems
  - regenerate only the specified section (if section missing, regenerates all)
- PUT /api/meetings/{id}/summary
  - user updates of sections partially or completely
- GET /api/meetings
  - list meetings with summaries (brief)
- GET /api/meetings/{id}
  - get a meeting with summary

Hallucination management:
- System prompt enforces extraction-only policy: never fabricate; if owner/due dates unavailable, mark as "Unknown".
- Requests force JSON response format when supported.
- Temperature set low (0.2).
- RAG: pass only concise snippets from recent meetings to reduce spurious context.

Modularity for audio transcription:
- SummarizationService designed to accept raw text input.
- Add an AudioTranscriptionService in the future to convert audio to text, then feed into the same summarization pipeline.

RAG (bonus):
- When usePast=true, the service fetches up to the last 5 meetings and injects a brief context into the prompt.
- Can be extended to semantic search or vector DB later.

AI tool choice:
- Cursor API (OpenAI-compatible). Selected to satisfy requirement and enable flexible model selection.
- Compatibility with chat/completions simplifies migration across providers.

Security/Notes:
- Do not commit your CURSOR_API_KEY. Use environment variables.
- For production, add rate limiting, retries/backoff, request timeouts, and better schema validation.

Presentation readiness:
- Be prepared to walk through controller, service, and AI client layers.
- Discuss trade-offs: JSON-in-DB vs. normalized schema for summaries, prompt engineering choices, and RAG approach.

License:
- MIT (adjust as needed)
