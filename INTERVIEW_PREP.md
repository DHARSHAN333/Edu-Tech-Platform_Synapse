# Synapse — Interview Study Guide

A microservices-based **Learning Management System (LMS)** / university platform. Use this to explain the project end-to-end and answer follow-ups.

---

## 1. One-line pitch

> "Synapse is a role-based university platform built as **Spring Boot microservices** behind a **Spring Cloud Gateway**, with a **React** front end. It handles the full academic lifecycle — identity & access, courses, enrollments, assignments, exams & proctoring, scheduling, finance/billing, notifications, analytics, and audit — for six user roles."

**Roles:** Student, Instructor, Coordinator, Admin, Finance Officer, Exam Coordinator.

---

## 2. Tech stack (what's used, and why)

### Backend
| Tech | Version | Why |
|---|---|---|
| Java | 21 | Language |
| Spring Boot | 3.3.5 | Service framework |
| Spring Cloud | 2023.0.3 | Microservices infra |
| Spring Cloud Gateway | — | Single entry point, routing, JWT auth |
| Netflix Eureka | — | Service discovery / registry |
| Spring Cloud OpenFeign | — | Declarative inter-service HTTP calls |
| Spring Security + JJWT (0.12.x) | — | Authn/authz, JWT (HS256) |
| Spring Data JPA + Hibernate | — | Persistence |
| MySQL | — | One DB per service (`synapse_iam`, `synapse_course`, …) |
| Apache POI | 5.3.0 | Excel (.xlsx) generation/parsing (bulk import) |
| Lombok | — | Boilerplate reduction |
| springdoc-openapi | 2.6.0 | Swagger/OpenAPI docs |
| Maven (multi-module) | — | Build; parent POM `synapse-parent` |

### Frontend
| Tech | Version | Why |
|---|---|---|
| React | 18.3 | UI |
| Vite | 5.4 | Dev server / bundler |
| React Router | 6.26 | Routing, role-protected routes |
| TanStack Query (React Query) | 5.59 | Server state, caching, refetch |
| Axios | 1.7 | HTTP client (with auth interceptor) |
| Tailwind CSS | 3.4 | Styling (+ dark mode via CSS vars) |
| react-hook-form | 7.53 | Forms |
| recharts | 2.13 | Charts/dashboards |
| lucide-react | icons | |
| react-hot-toast | toasts | |
| SheetJS (`xlsx`) | 0.18 | Parse uploaded Excel client-side |
| date-fns | dates | |

---

## 3. Architecture (how it fits together)

```
                 React SPA (Vite, :3000)
                        │  Bearer JWT
                        ▼
        ┌──────────────────────────────┐
        │  API Gateway (:9091)          │  Spring Cloud Gateway
        │  - validates JWT (HS256)      │
        │  - injects X-User-Id/Role/Email│
        │  - routes by path             │
        └──────────────┬───────────────┘
                        │  lb://service-name (Eureka)
        ┌───────────────┼───────────────────────────────┐
        ▼               ▼                                ▼
   iam-service   course-service  enrollment / assignment / exam /
                                 finance / scheduling / notification /
                                 analytics / audit
        │                                   ▲
        └──── OpenFeign (X-Service-Key) ─────┘   service-to-service calls
                        ▲
                Eureka Server (:8761) — all services register here
```

**12 Spring Boot apps:**
1. **eureka-server** — service registry (`:8761`).
2. **api-gateway** — routing + JWT auth (`:9091`).
3. **iam-service** — users, auth (login/JWT/refresh), roles, departments, bulk onboarding, auto-generated role IDs.
4. **course-service** — courses, content (PDF/video/notes), syllabus, content completion/progress.
5. **enrollment-service** — enrollments, self-enroll, request/approve, status (ACTIVE/PENDING/COMPLETED/REJECTED/DROPPED).
6. **assignment-service** — assignments, submissions, auto-grading, attempt status.
7. **exam-proctoring-service** — exams, MCQ questions (manual + Excel import), windows, attempts, results, appeals, proctor sessions.
8. **finance-ledger-service** — invoices, payments, refunds, scholarships, student ledger/balance, bulk invoice import.
9. **scheduling-service** — academic terms, rooms, class schedules, room reservations, calendars.
10. **notification-service** — in-app + email notifications.
11. **analytics-service** — KPIs, dashboards, reports.
12. **audit-service** — audit logs / compliance / GDPR.

**Pattern:** *Database-per-service* (each owns its schema; no shared DB). Services talk via **Feign** (synchronous REST), discovered through Eureka.

---

## 4. Security & auth flow (very common interview topic)

1. **Login** (`/api/v1/auth/login`, public) → iam-service verifies credentials, issues a **JWT (HS256)** containing `sub` (userId), `role`, `email`, plus a refresh token.
2. Frontend stores the token and sends `Authorization: Bearer <jwt>` on every request (Axios interceptor).
3. **Gateway** (`JwtAuthFilter`, a `GlobalFilter`):
   - lets public paths through (login, forgot/reset password, refresh, swagger, actuator),
   - otherwise validates the JWT signature, and **injects identity headers** `X-User-Id`, `X-User-Role`, `X-User-Email` into the downstream request. The raw token is not forwarded.
4. **Each service** trusts those gateway headers (`GatewayHeaderAuthFilter`) and builds a Spring Security `Authentication` with `ROLE_<role>`. **Method-level `@PreAuthorize("hasAnyRole(...)")`** enforces authorization per endpoint.
5. **Service-to-service** calls (Feign) carry a shared secret header **`X-Service-Key`**; the receiver's `ServiceAuthFilter` maps it to `ROLE_SERVICE`. This is how, e.g., finance-service reads courses/terms/enrollments.
6. **Stateless** everywhere (`SessionCreationPolicy.STATELESS`).

> Talking point: "Authentication happens once at the gateway; downstream services do authorization based on trusted headers — they don't re-validate the JWT, which keeps them simple and fast."

---

## 5. Key features & flows you built (great to demo)

### Exam workflow (RBAC across 3 roles)
- **Exam Coordinator** creates an exam + time window and **assigns an instructor** (`instructorId` on the Exam).
- **Instructor** (only their assigned exam — ownership check `assertCanAuthor`) authors **MCQ-only** questions, manually or via **Excel/CSV import (Apache POI)**, and publishes results.
- **Students** enrolled in the exam's course can take it **only within the open window**; submission is **auto-graded** (correct option → marks).
- Grades surface on **both student and instructor dashboards**.
- Security detail: question fetch **strips the `correct` flag for students** so the answer key never leaks.

### Finance: bulk invoice import (server-side resolution)
- Finance Officer downloads a **data sheet** (Course, Term, Amount) generated by the backend from live courses + the **active term's fee**.
- On import, the **finance service** resolves everything from the source-of-truth services via **Feign**: course → courseId, term → due date, course → **enrolled students** (excluding instructors), then creates one invoice per student.
- Guards: **only one active term at a time**; **no duplicate invoices** for the same student+course+term (and intra-batch dedupe); amounts in **INR**.

### Scheduling & terms
- Terms have name, start/end dates, **status (PLANNED→ACTIVE→COMPLETED→ARCHIVED)** and a **fee amount**; admin can create/activate/delete; only one ACTIVE term.
- Rooms, class schedules (with conflict detection), room reservations.

### Cross-cutting UX
- Reusable **search / filter / sort** across list pages; **end-after-start** date/time validation everywhere; **role IDs auto-generated** per role (`ST01`, `I01`, `C01`, `F01`, `E01`).

---

## 6. Frontend architecture

- **SPA** with React Router; `ProtectedRoute` gates by role, `RoleRedirect` sends each role to its home dashboard.
- **AuthContext** holds the logged-in user + token; an **Axios instance** attaches the bearer token and centralizes error handling (toasts, `silentError` option).
- **TanStack Query** for all server state — caching by query keys, `invalidateQueries` after mutations to refetch.
- **Service layer** (`src/services/*.js`) — one module per backend service (e.g., `examService`, `financeService`), mapping to gateway paths.
- **Tailwind** with CSS variables for theming + dark mode; shared components (`Modal`, `Badge`, `SearchBar`, `StatCard`).

---

## 7. Data model highlights

- **users** (iam, `synapse_iam`) — single table for all roles; `role` enum distinguishes them; `student_or_employee_id` is the human-readable role ID. Other services store only the user **UUID** and resolve names from IAM when needed.
- **Database-per-service**, IDs (UUID for users/courses, Long for exams/invoices) cross service boundaries as references — *no foreign keys across services*.
- **BaseEntity** in each service: auditing (`createdAt/By`, `updatedAt/By`) + soft delete (`is_deleted`).

---

## 8. Design decisions / talking points

- **Why microservices?** Independent scaling/deploy, clear ownership boundaries, fault isolation, per-domain DBs.
- **Why a gateway?** Single entry point, one place for CORS + JWT validation, hides internal topology, header injection.
- **Why database-per-service?** Loose coupling; each service evolves its schema independently. Trade-off: no cross-service joins → resolve via Feign or store denormalized references.
- **DTOs over entities at the API boundary** — avoided a real bug: returning JPA entities with **lazy associations** caused Jackson `500`s; switching results to DTOs (`ResultResponse`) fixed it and prevents answer-key/data leakage.
- **Auth once at the edge, authorize per service** — simpler downstream services.
- **Idempotency/dedup** — bulk invoice import skips already-invoiced students; enrollment blocks duplicates and re-enrolling completed courses.

---

## 9. Real bugs you fixed (excellent "tell me about a challenge" stories)

1. **Completed students locked out of content** — `isEnrolled` only counted `ACTIVE`; once a course hit 100% the enrollment became `COMPLETED` and content 403'd. Fix: treat `ACTIVE` **and** `COMPLETED` as enrolled.
2. **403 on invoice import** — finance officer couldn't read course enrollments; the endpoint lacked the role. Fix: allow `FINANCE_OFFICER`/`SERVICE`.
3. **Lazy-load serialization 500** — `/results/mine` serialized a Hibernate lazy proxy. Fix: return a flat DTO + `@Transactional(readOnly=true)`.
4. **`quantity` NOT NULL** — removing the field left a non-null column with no default, breaking inserts under `ddl-auto: update`. Fix: keep the column populated (1) while hiding it from the model.
5. **Invoices to instructors / duplicates** — filtered out instructors and added student+course+term dedupe.

---

## 10. Likely interview Q&A

**Q: Monolith vs microservices — why this?**
A: Domains (finance, exams, courses) have different scaling and change rates; independent deploy and DB-per-service reduce blast radius. Trade-off is operational complexity (discovery, gateway, inter-service calls) — handled with Eureka + Gateway + Feign.

**Q: How do services find each other?**
A: Eureka registry; gateway and Feign use `lb://service-name` (client-side load balancing).

**Q: How is a request authenticated and authorized?**
A: Gateway validates JWT and injects `X-User-Id/Role/Email`; each service trusts those headers and enforces `@PreAuthorize`. Service-to-service uses `X-Service-Key` → `ROLE_SERVICE`.

**Q: What if a downstream service is down during a Feign call?**
A: Currently fail-fast with a clear error (e.g., import reports the row). *Improvement:* add Resilience4j circuit breakers/retries/timeouts and fallbacks.

**Q: How is data consistency handled without distributed transactions?**
A: Each service is transactional locally; cross-service effects are best-effort (e.g., notifications never fail the invoice). *Improvement:* outbox pattern / events (Kafka) for eventual consistency.

**Q: How do you prevent duplicate invoices?**
A: Before creating, check for a non-void invoice for the same student+course+term (line-item description), plus an in-batch seen-set.

**Q: How does the Excel import work end-to-end?**
A: Backend builds the template (POI) from live courses + active term; finance service parses rows, resolves course/term/enrollments via Feign, and creates per-student invoices with per-row error reporting.

**Q: Where are passwords/users stored?**
A: `synapse_iam.users`; passwords are BCrypt-hashed (`password_hash`). Students are just `users` with `role='STUDENT'`.


---

## 11. Things to mention as "what I'd improve"
- Resilience4j (circuit breaker, retry, timeout) on Feign calls.
- Centralized config (Spring Cloud Config) and secrets management (currently shared secrets in YAML).
- Event-driven integration (Kafka/RabbitMQ) + outbox for consistency.
- Distributed tracing/observability (Micrometer + Zipkin/Grafana).
- Containerization (Docker Compose / Kubernetes) and CI/CD.
- Automated tests (unit + integration with Testcontainers).

---

## 12. 60-second verbal summary (memorize this)

> "Synapse is a university LMS built with **Spring Boot microservices** and a **React** front end. A **Spring Cloud Gateway** is the single entry point — it validates the **JWT** and forwards the user's identity to the services, which register in **Eureka** and call each other with **OpenFeign**. There are twelve services covering identity, courses, enrollment, assignments, exams, finance, scheduling, notifications, analytics, and audit, each with its **own MySQL database**. Access is **role-based** for six roles, enforced with Spring Security `@PreAuthorize`. I built features like the **exam workflow** (coordinator assigns an instructor who authors MCQ questions, students attempt within a time window, auto-graded), and **bulk invoice generation** where the finance service resolves courses, terms, and enrolled students from other services via Feign and generates per-student invoices in INR — with safeguards against duplicates and only one active term at a time."
