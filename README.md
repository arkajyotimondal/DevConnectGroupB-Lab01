# DevConnect API — Lab 01 (Group B)

Complete Spring Boot REST API for **DevConnect** built from the Group B starter (`github.com/ayushsharmasst/DevConnectGroupB`). Both **Developer** and **Project** modules (plus a supporting **Skill** catalog module) are implemented end-to-end with DTO contracts at controller boundaries, JPA/Hibernate persistence on PostgreSQL, and custom JPQL queries.

---

## Group & Architecture

- **Group:** Group B
- **Root Package:** `com.devconnect.DevConnect`
- **Layers Retained:**
  - `controller/` — HTTP request/response handling and delegation (`DeveloperController`, `ProjectController`, `SkillController`, `HealthController`)
  - `dto/` — Request/response DTO contracts (`dto/developer`, `dto/project`, `dto/skill`, and `ErrorResponseDTO`)
  - `exception/` — `GlobalExceptionHandler`, `ResourceNotFoundException`, and `DuplicateResourceException`
  - `service/` & `service/Impl/` — Business rules, entity/DTO mapping, duplicate/relationship validation
  - `repository/` — Spring Data JPA repositories with derived queries and custom JPQL (`DeveloperRepository`, `ProjectRepository`, `SkillRepository`)
  - `model/` — JPA entities (`Developer`, `Project`, `ProjectMember`, `Skill`, `MemberRole`, `ProjectStatus`)
  - `config/` — `SkillDataInitializer` (idempotently seeds 10 starter skills on startup)

---

## Setup & Database Instructions

### Prerequisites
- Java 17+ (verified on OpenJDK 21)
- PostgreSQL running locally on port `5432`
- Maven Wrapper (`./mvnw`)

### 1. Create the local PostgreSQL database
```sql
CREATE DATABASE devconnect_b;
```

### 2. Configure database credentials (without committing secrets)
`src/main/resources/application.properties` reads connection settings from environment variables or an untracked `.env` file:
- `DB_URL` (default: `jdbc:postgresql://localhost:5432/devconnect_b`)
- `DB_USERNAME` (default: `${USER:postgres}`)
- `DB_PASSWORD` (default: empty)
- `SERVER_PORT` (default: `8080`)

Copy `.env.example` to `.env` (gitignored) and set your PostgreSQL username/password if required:
```bash
cp .env.example .env
```

### 3. Run the application
```bash
./mvnw spring-boot:run
```
Hibernate (`ddl-auto=update`) creates/updates `developers`, `skills`, `developer_skills`, `projects`, and `project_members`, and `SkillDataInitializer` seeds starter skills (`Java`, `Spring Boot`, `PostgreSQL`, `Python`, `JavaScript`, `TypeScript`, `React`, `Docker`, `Kubernetes`, `SQL`) if absent.

Verify startup:
```bash
curl http://localhost:8080/health
```

---

## Endpoint List

### Health
| Method | Path | Description | Status Codes |
|---|---|---|---|
| `GET` | `/health` | Service health check | `200 OK` |
| `GET` | `/api/v1/status` | Service status metadata | `200 OK` |

### Developer Module (`/api/v1/developers`)
| Method | Path | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/developers` | Create developer profile | `201 Created`, `400 Bad Request`, `404 Not Found` (unknown `skillIds`), `409 Conflict` (duplicate email/phone/GitHub/LinkedIn) |
| `GET` | `/api/v1/developers` | List all developers | `200 OK`, `204 No Content` |
| `GET` | `/api/v1/developers/{id}` | Get developer by ID | `200 OK`, `404 Not Found` |
| `PUT` | `/api/v1/developers/{id}` | Full replacement of developer profile | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `PATCH` | `/api/v1/developers/{id}` | Partial update of developer profile | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `GET` | `/api/v1/developers/search?skill={skill}` | Case-insensitive skill search | `200 OK`, `204 No Content`, `400 Bad Request` |
| `GET` | `/api/v1/developers/{id}/projects` | List projects owned by or including developer | `200 OK`, `204 No Content`, `404 Not Found` |

### Project Module (`/api/v1/projects`)
| Method | Path | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/projects` | Create project with owner and optional members | `201 Created`, `400 Bad Request`, `404 Not Found` (unknown owner/member), `409 Conflict` (duplicate title for owner or duplicate member ID) |
| `GET` | `/api/v1/projects` | List all projects | `200 OK`, `204 No Content` |
| `GET` | `/api/v1/projects/{id}` | Get project by ID | `200 OK`, `404 Not Found` |
| `PUT` | `/api/v1/projects/{id}` | Full replacement of project and member list | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `PATCH` | `/api/v1/projects/{id}` | Partial update of project fields/members | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `GET` | `/api/v1/projects/search?skill={skill}` | Search projects by owner or member skill | `200 OK`, `204 No Content`, `400 Bad Request` |
| `GET` | `/api/v1/projects/developer/{developerId}` | List projects by developer ID (owner or member) | `200 OK`, `204 No Content`, `404 Not Found` |

### Skill Catalog (`/api/v1/skills`)
| Method | Path | Description | Status Codes |
|---|---|---|---|
| `GET` | `/api/v1/skills` | List available skills ordered by name | `200 OK`, `204 No Content` |
| `GET` | `/api/v1/skills/{id}` | Get skill by ID | `200 OK`, `404 Not Found` |
| `POST` | `/api/v1/skills` | Add a new skill | `201 Created`, `400 Bad Request`, `409 Conflict` |

---

## Request / Response DTO Contracts & Update Semantics

### Developer DTOs
- **`CreateDeveloperRequestDTO` (`POST`) & `UpdateDeveloperRequestDTO` (`PUT`)**:
  - `name` (`String`, required, 2–100 chars)
  - `email` (`String`, required, valid email, unique)
  - `phoneNumber` (`String`, required, 7–20 phone chars, unique)
  - `bio` (`String`, required, max 2000 chars)
  - `city` (`String`, optional, max 100 chars)
  - `yearsOfExperience` (`Double`, required, 0–60)
  - `gitHubUrl` (`String`, optional, GitHub username or `https://github.com/<username>`, unique when non-null)
  - `linkedInUrl` (`String`, optional, max 255 chars, unique when non-null)
  - `skillIds` (`List<Long>`, optional; resolves `Skill` records by ID)
- **`PatchDeveloperRequestDTO` (`PATCH`)**:
  - **Omitted fields** remain unchanged.
  - **Explicit `null` values:**
    - Nullable optional fields (`city`, `gitHubUrl`, `linkedInUrl`) are cleared (`null`).
    - Non-nullable required fields (`name`, `email`, `phoneNumber`, `bio`, `yearsOfExperience`) reject explicit `null` (or blank strings) with `400 Bad Request`.
    - `skillIds` rejects explicit `null` with `400 Bad Request`; pass `[]` to clear all skills.
- **`DeveloperResponseDTO`**:
  - `id`, `name`, `email`, `phoneNumber`, `bio`, `city`, `yearsOfExperience`, `githubUrl`, `linkedinUrl`, `skills` (sorted `List<String>` of skill names), `createdAt`, `updatedAt`.
- **`DeveloperSummaryDTO`**:
  - Bounded summary (`id`, `name`, `email`) embedded as `owner` in project responses.

### Project DTOs
- **`CreateProjectRequestDTO` (`POST`) & `UpdateProjectRequestDTO` (`PUT`)**:
  - `title` (`String`, required, 2–150 chars)
  - `description` (`String`, required, max 2000 chars)
  - `status` (`ProjectStatus`: `OPEN`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`; defaults to `OPEN` on `POST` if omitted, required on `PUT`)
  - `ownerId` (`Long`, required; resolves `Developer`)
  - `members` (`List<ProjectMemberRequestDTO>`, optional list of `{ developerId, memberRole }`; `memberRole` defaults to `CONTRIBUTOR` from `{ OWNER, ADMIN, MENTOR, CONTRIBUTOR }`).
- **`PatchProjectRequestDTO` (`PATCH`)**:
  - **Omitted fields** remain unchanged.
  - **Explicit `null` values:** `title`, `description`, `status`, `ownerId`, and `members` reject explicit `null` with `400 Bad Request` (pass `"members": []` to clear members).
- **`ProjectResponseDTO`**:
  - `id`, `title`, `description`, `status`, `owner` (`DeveloperSummaryDTO`), `members` (`List<ProjectMemberResponseDTO>` with `developerId`, `developerName`, `developerEmail`, `memberRole`, `joinedAt`), `createdAt`, `updatedAt`.

### PUT vs PATCH Behavior
- **`PUT`** performs full replacement of all mutable resource fields (omitted optional fields like `city`, `gitHubUrl`, `linkedInUrl`, `skillIds`, or `members` are cleared/reset), while preserving server-controlled `id` and `createdAt` and refreshing `updatedAt`.
- **`PATCH`** tracks field presence via setter flags (`has*`), leaving omitted fields untouched while enforcing the explicit-`null` rules above and preserving `id`, `createdAt`, and `joinedAt` for retained project members.

---

## Verification & Checks Performed

1. **Automated Integration Test Suite (`./mvnw test`):**
   - `DevConnectApplicationTests` — Spring context & PostgreSQL JPA schema validation.
   - `DevConnectApiIntegrationTests` — End-to-end `MockMvc` tests covering Developer CRUD, PUT, PATCH (omitted vs explicit `null` vs invalid `null`), skill search (case-insensitive & nonmatching `204`), Project CRUD, PUT, PATCH, project skill search across owner & member skills without duplicates, projects-by-developer lookup, Skill endpoints, `404` unknown IDs, and `409` duplicate conflicts.
2. **Live HTTP & Restart Persistence Verification:**
   - Packaged and launched the Spring Boot JAR against local PostgreSQL `devconnect_b`.
   - Executed live `curl` calls across all Developer, Project, and Skill endpoints including conflict (`409`), unknown ID (`404`), nonmatching skill (`204`), `PUT`, and `PATCH`.
   - Stopped and restarted the application server, then retrieved the previously created/updated Developer and Project records via `GET` to confirm PostgreSQL persistence across restarts and clean JSON DTO serialization with zero recursive entity loops.
3. **Postman Collection:**
   - Included at [`postman/DevConnect_GroupB.postman_collection.json`](postman/DevConnect_GroupB.postman_collection.json) with requests and status assertions for all endpoints and edge cases.

### Incomplete Work
- None for Lab 01 requirements; all required Developer and Project endpoints, DTOs, services, and repository queries are complete and verified.
