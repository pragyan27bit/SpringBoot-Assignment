# DevConnect API — Lab 01

**Group:** Group A (`DevConnect-2` starter)

Complete Spring Boot REST API for the **Developer** and **Project** modules using request/response DTO boundaries, service-layer entity mapping, Spring Data JPA derived & custom JPQL queries, and PostgreSQL persistence.

---

## 1. Setup & Database Instructions

### Prerequisites
- Java 17+ (tested on Java 21)
- Maven Wrapper (`./mvnw`, included)
- PostgreSQL 15+

### Local PostgreSQL Setup
1. Create the local database and user:
   ```sql
   CREATE USER devconnect_a WITH PASSWORD 'your_local_password';
   CREATE DATABASE devconnecta OWNER devconnect_a;
   ```
2. Configure database credentials **without committing secrets**:
   `src/main/resources/application.properties` reads `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` from environment variables (with defaults for `DB_URL` and `DB_USERNAME`, and an empty default for `DB_PASSWORD`).

   Export your local environment variables before running:
   ```bash
   export DB_URL=jdbc:postgresql://localhost:5432/devconnecta
   export DB_USERNAME=devconnect_a
   export DB_PASSWORD=your_local_password
   ./mvnw spring-boot:run
   ```
   Alternatively, create an untracked `src/main/resources/application-local.properties` (already in `.gitignore`) and run with `--spring.profiles.active=local`.

### Run Automated Tests
Automated integration tests run against an isolated in-memory H2 database configured in PostgreSQL compatibility mode (`src/test/resources/application.properties`):
```bash
./mvnw test
```

---

## 2. Endpoint List

### Health
| Method | Path | Description |
| :--- | :--- | :--- |
| `GET` | `/health` | Basic application health check |
| `GET` | `/api/v1/status` | Application status metadata |

### Developer Module (`/api/v1/developers`)
| Method | Path | Description | Status Codes |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/developers` | Create a new developer | `201 Created`, `400 Bad Request`, `409 Conflict` |
| `GET` | `/api/v1/developers` | List all developers | `200 OK` |
| `GET` | `/api/v1/developers/{id}` | Retrieve developer by ID | `200 OK`, `404 Not Found` |
| `GET` | `/api/v1/developers/search?skill=...&name=...&count=10` | Search developers by skill (case-insensitive) with optional `name` filter and `count` limit | `200 OK`, `400 Bad Request` |
| `PUT` | `/api/v1/developers/{id}` | Full replacement of developer profile | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `PATCH` | `/api/v1/developers/{id}` | Partial update of developer profile | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |

### Project Module (`/api/v1/projects`)
| Method | Path | Description | Status Codes |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/projects` | Create a new project | `201 Created`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `GET` | `/api/v1/projects` | List all projects | `200 OK` |
| `GET` | `/api/v1/projects/{id}` | Retrieve project by ID | `200 OK`, `404 Not Found` |
| `GET` | `/api/v1/projects/search?skill=...` | Search projects by tech stack skill (case-insensitive) | `200 OK`, `400 Bad Request` |
| `GET` | `/api/v1/projects/developers/{id}` | List distinct projects owned by or enrolled in by developer ID | `200 OK`, `404 Not Found` |
| `PUT` | `/api/v1/projects/{id}` | Full replacement of a project | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `PATCH` | `/api/v1/projects/{id}` | Partial update of a project | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |

---

## 3. Request & Response DTO Contracts

### Developer DTOs

#### `CreateDeveloperRequestDTO` (`POST`) & `ReplaceDeveloperRequestDTO` (`PUT`)
| Field | Type | Required | Description |
| :--- | :--- | :--- | :--- |
| `name` | `String` | Yes | Developer full name (2–100 chars) |
| `email` | `String` | Yes | Unique valid email address |
| `phoneNumber` | `String` | Yes | Unique phone number in E.164 format (e.g., `+919876543210`) |
| `bio` | `String` | Yes | Short developer bio (max 2000 chars) |
| `githubUrl` | `String` | No | Valid URL; cleared on `PUT` if omitted or `null` |
| `linkedInUrl` | `String` | No | Valid URL; cleared on `PUT` if omitted or `null` |
| `yearsOfExperience` | `Double` | Yes | Years of experience (`0`–`60`) |
| `skills` | `List<String>` | No | Skill names (resolved/created case-insensitively in `skills` table); cleared on `PUT` if omitted or `[]` |

#### `PatchDeveloperRequestDTO` (`PATCH`)
All fields above are optional.
- **Omitted fields:** Leave existing persisted values unchanged.
- **Explicit `null` on optional fields (`githubUrl`, `linkedInUrl`, `skills`):** Clears the field (`null` for URLs, empty list `[]` for `skills`).
- **Explicit `null` (or blank string) on required non-nullable fields (`name`, `email`, `phoneNumber`, `bio`, `yearsOfExperience`):** Rejected with `400 Bad Request`.

#### `DeveloperResponseDTO`
| Field | Type | Description |
| :--- | :--- | :--- |
| `id` | `Long` | Server-generated developer ID |
| `name` | `String` | Developer name |
| `email` | `String` | Developer email (`phoneNumber` is omitted at the API boundary) |
| `bio` | `String` | Developer bio |
| `yearsOfExperience` | `Double` | Years of experience |
| `githubUrl` | `String` | GitHub profile URL |
| `linkedinUrl` | `String` | LinkedIn profile URL |
| `skills` | `List<String>` | Sorted skill names |
| `activeProjectCount` | `int` | Count of owned projects |
| `createdAt` | `LocalDateTime` | Server-controlled creation timestamp |
| `updatedAt` | `LocalDateTime` | Server-controlled last update timestamp |

### Project DTOs

#### `CreateProjectRequestDTO` (`POST`) & `ReplaceProjectRequestDTO` (`PUT`)
| Field | Type | Required | Description |
| :--- | :--- | :--- | :--- |
| `projectTitle` | `String` | Yes | Project title (2–150 chars, unique per owner) |
| `description` | `String` | Yes | Project description (max 3000 chars) |
| `ownerId` | `Long` | Yes | Existing `Developer` ID resolved via `DeveloperRepository` |
| `githubUrl` | `String` | No | Valid URL; cleared on `PUT` if omitted or `null` |
| `techStack` | `List<String>` | No | Skill names; cleared on `PUT` if omitted or `[]` |
| `members` | `List<ProjectMemberRequestDTO>` | No | List of `{ "developerId": Long, "role": "OWNER\|ADMIN\|MENTOR\|CONTRIBUTOR" }` (defaults role to `CONTRIBUTOR` if omitted; duplicate `developerId` rejected with `409 Conflict`) |

#### `PatchProjectRequestDTO` (`PATCH`)
All fields above are optional.
- **Omitted fields:** Leave existing persisted values unchanged.
- **Explicit `null` on optional fields (`githubUrl`, `techStack`, `members`):** Clears the field (`null` for `githubUrl`, empty list `[]` for `techStack` and `members`).
- **Explicit `null` (or blank string) on required non-nullable fields (`projectTitle`, `description`, `ownerId`):** Rejected with `400 Bad Request`.

#### `ProjectResponseDTO`
| Field | Type | Description |
| :--- | :--- | :--- |
| `id` | `Long` | Server-generated project ID |
| `projectTitle` | `String` | Project title |
| `description` | `String` | Project description |
| `githubUrl` | `String` | Repository URL |
| `techStack` | `List<String>` | Sorted skill names |
| `owner` | `DeveloperSummaryDTO` | Bounded summary (`id`, `name`, `email`) |
| `members` | `List<ProjectMemberSummaryDTO>` | Bounded member summaries (`developerId`, `developerName`, `role`, `joinedAt`) |
| `createdAt` | `LocalDateTime` | Server-controlled creation timestamp |

---

## 4. Checks Performed & Status

- **Automated Integration Test Suite (`./mvnw test`):** Verified all 3 test classes/methods (`DevConnectApplicationTests` and `DevConnectApiIntegrationTests`) pass against H2 in PostgreSQL compatibility mode, covering:
  - Developer & Project `POST`, `GET` all, `GET` by ID, `PUT`, `PATCH` (untouched fields preserved, explicit `null` handling), and skill-based search (matching & nonmatching skills).
  - `GET /api/v1/projects/developers/{id}` across both `owner` and `ProjectMember` relationships without duplicates.
  - Error & conflict cases: `404 Not Found` on unknown IDs and missing `ownerId`, `409 Conflict` on duplicate email/phone, duplicate project title per owner, and duplicate member `developerId`, plus `400 Bad Request` on invalid fields / explicit `null` for required PATCH fields.
  - Verified JSON payloads strictly follow DTO contracts with no recursive entity graphs or unintended fields.
- **Postman Collection:** Included in [DevConnect_Postman_Collection.json](./DevConnect_Postman_Collection.json).
- **Pending local environment steps (not yet executed in this workspace):**
  - Local PostgreSQL server installation/database creation (`devconnecta`) and manual Postman run + restart persistence check against live PostgreSQL.
  - Pushing to your own GitHub repository and submitting the repository link.
