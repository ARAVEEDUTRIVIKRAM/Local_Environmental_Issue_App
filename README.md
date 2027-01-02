# Local Environmental Issue Reporting System

A Java full-stack civic issue tracker that lets citizens report environmental problems, officials update the resolution workflow, and administrators monitor activity. Optional local generative AI assists with issue categorization and text-based similarity search.

## Features

- **Citizen:** register, sign in, report an issue with category, severity, optional image and map coordinates; browse and filter reports; receive status notifications.
- **Official:** view reports and move issues from OPEN to IN_PROGRESS to RESOLVED.
- **Admin:** review the worklist, map reports, update status, view database-backed status and monthly analytics.
- **Backend:** validated DTOs, server-side pagination and filtering, centralized error handling, JWT authentication, BCrypt passwords, role-based authorization, transactional status history and notifications, optimistic locking, and Flyway-managed PostgreSQL schema.
- **AI (opt-in, local):** Spring AI with Ollama suggests category, severity and action with human confirmation; Nomic embeddings and Java cosine similarity rank possible related reports. Normal reporting works without AI.
- **Engineering:** Java 17 Docker builds, PostgreSQL integration tests, mocked AI and HTTP contract tests, GitHub Actions backend verification and React builds.

## Architecture

```mermaid
flowchart LR
    U[Citizen / Official / Admin] --> UI[React 18 UI]
    UI -->|HTTPS / JSON / JWT| API[Spring Boot 3 REST API]
    API --> SEC[Spring Security / RBAC]
    SEC --> SVC[Services and validation]
    SVC --> JPA[Spring Data JPA]
    JPA --> DB[(PostgreSQL)]
    SVC --> FILE[Image storage]
    SVC -. Optional .-> AI[Spring AI]
    AI --> O[Local Ollama]
    O --> Q[Qwen2.5 1.5B]
    O --> N[Nomic Embed Text v1.5]
```

| Layer | Technology |
|---|---|
| Backend | Java 17, Spring Boot 3.5.15, Spring Web, Spring Security, Spring Data JPA, Hibernate, Bean Validation |
| Database | PostgreSQL 15 in local/CI, Flyway |
| Frontend | React 18, React Router, Axios, Bootstrap, Leaflet, Recharts |
| AI | Spring AI 1.1.8, Ollama, Qwen2.5:1.5b, nomic-embed-text:v1.5 |
| Build and testing | Maven Wrapper, JUnit 5, Mockito, MockMvc, GitHub Actions, Docker Compose |
| API documentation | OpenAPI / Swagger UI, Spring Boot Actuator health endpoint |

## Run locally (Windows Command Prompt)

Prerequisites: Git, running Docker Desktop with Compose, Node.js (use Node 22 to match CI) and npm. Docker builds the Java 17 backend, so a host JDK is not required for this setup.

```cmd
git clone https://github.com/ARAVEEDUTRIVIKRAM/Local_Environmental_Issue_Reporting_System.git
cd Local_Environmental_Issue_Reporting_System
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\start-local.ps1
curl.exe http://localhost:18080/actuator/health
```

For a branch under review, switch to that branch before starting the script.

The script creates a private `.env.local` on first run and provisions a separate Docker PostgreSQL database and upload volume. The local demo accounts are `citizen`, `official`, `admin` and `user`; use the privately generated `LOCAL_DEMO_PASSWORD` from your own file, or register a new citizen. Demo seeding does not reset an existing user's password. Do not publish credentials.

In a second Command Prompt, from the repository root:

```cmd
cd frontend
npm ci
set "REACT_APP_API_URL=http://localhost:18080"
set "HOST=localhost"
set "PORT=3000"
npm start
```

Open http://localhost:3000. API documentation: http://localhost:18080/swagger-ui/index.html. API health: http://localhost:18080/actuator/health.

### Optional local AI

From the repository root, with the basic stack working:

```cmd
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\start-ai.ps1
```

The first run downloads the Ollama image and two models; allow several GB of storage and sufficient RAM. The existing database and uploads are retained. Open the citizen report form and try both AI buttons. Results may be inaccurate; suggestions must be reviewed. See [AI assistance design, setup and limits](docs/AI_ASSISTANCE.md).

AI is disabled by default on hosted deployments. No cloud AI subscription or API key is needed for local inference.

### Stop local services without deleting data

```cmd
docker compose --env-file .env.local -p env-issue-upgrade -f compose.local.yml -f compose.ai.yml stop
```

Do not use `down -v` unless deliberately removing local data.

## Selected API routes

All routes below require a bearer JWT unless marked public. Authorization is enforced on the server.

| Method | Path | Purpose |
|---|---|---|
| POST | /api/auth/register | Public citizen registration |
| POST | /api/auth/login | Public login, returns JWT |
| POST | /api/files/upload | Upload validated JPEG/PNG |
| POST | /api/issues | Create report |
| GET | /api/issues/page | Paginated list with search, status, category, severity |
| GET | /api/issues/{id} | Issue details |
| GET | /api/issues/{id}/history | Status audit trail |
| PUT | /api/official/issues/{id}/status?status=IN_PROGRESS | Official status change |
| PUT | /api/admin/issues/{id}/status?status=RESOLVED | Admin status change |
| GET | /api/notifications | Current user's notifications |
| PUT | /api/notifications/{id}/read | Mark own notification read |
| GET | /api/admin/stats | Admin analytics |
| GET | /api/issues/ai/availability | AI feature flag |
| POST | /api/issues/ai/suggest | Optional structured AI suggestion |
| POST | /api/issues/ai/similar | Optional text-based similarity search |
| GET | /actuator/health | Public health status |

Example issue payload:

```json
{
  "title": "Overflowing garbage bins",
  "description": "Waste has accumulated near the public park for several days.",
  "category": "SANITATION",
  "severity": "HIGH",
  "location": "Public park",
  "suggestedAction": "Arrange waste collection."
}
```

Image URLs are publicly readable by design. Avoid sensitive content in demo reports, images or coordinates.

## Verification

- [AI integration CI run](https://github.com/ARAVEEDUTRIVIKRAM/Local_Environmental_Issue_Reporting_System/actions/runs/53271617979): commit `783391c`, 40 backend tests passed, zero failures/errors/skips; React build passed.
- CI runs against isolated PostgreSQL with Java 17 and Node 22. AI tests use mocks and a simulated Ollama HTTP server rather than downloading models.
- Manual local smoke test: citizen report with image and location; official status changes; database audit history and citizen notifications; admin charts; Qwen suggestions and ranked Nomic similarity matches.

Use [GitHub Actions](https://github.com/ARAVEEDUTRIVIKRAM/Local_Environmental_Issue_Reporting_System/actions) to confirm the latest revision.

## Deployment

The project can be deployed with a Docker-based backend, PostgreSQL and a separate static React frontend. See [release and deployment guide](docs/DEPLOYMENT.md) for security settings, database migration precautions, Vercel configuration and hosted verification. The newest revision must be deployed and verified before a public URL is treated as its working demo.

## Known limitations and future work

- The AI searches the 12 most recent reports, returns up to three matches above a heuristic threshold, and does not prove duplicates or compare geographic proximity. It is not RAG or a vector database.
- CPU-only inference can be slow, especially when a model is cold. Failure leaves manual reporting available.
- Local files require persistent storage for hosted image durability. Free hosting may sleep or expire. This is a portfolio application, not an audited production service.
- Public deployment needs stronger abuse controls, monitoring, privacy review, secret rotation and upload storage. Larger deployments could evaluate persistent embeddings, location-aware matching and object storage.

[AI implementation notes](docs/AI_ASSISTANCE.md) · [Deployment guide](docs/DEPLOYMENT.md) · [Interview guide](docs/INTERVIEW_GUIDE.md)
