# Synapse — Edu-Tech & University LMS Platform

**Synapse** is a full-stack, role-based **Learning Management System (LMS)** and university operations platform built with a **Spring Boot microservices** backend behind a **Spring Cloud API Gateway** and a **React + Vite** frontend. It supports the complete academic lifecycle—identity & access management, course delivery, enrollments, assignments, exams & proctoring, scheduling, finance/billing, notifications, analytics, and compliance auditing—across six user roles.

---

## Key Features

- **Role-Based Access Control (6 Roles):** Student, Instructor, Coordinator, Admin, Finance Officer, and Exam Coordinator.
- **Stateless JWT Authentication:** Centralized JWT (HS256) verification at the API Gateway with downstream `X-User-Id`, `X-User-Role`, and `X-User-Email` header propagation, plus `X-Service-Key` authentication for internal OpenFeign calls.
- **Course & Enrollment Management:** Course catalog, syllabus & content uploads (PDF/video/notes), progress tracking, self-enrollment, and approval workflows.
- **Assignments & Auto-Graded Exams:** Assignment submissions, MCQ exam authoring (manual & Excel `.xlsx` bulk import via Apache POI), timed exam windows, proctoring sessions, and result appeals.
- **Finance & Internal Ledger:** Student invoices, payments, refunds, scholarships, and bulk invoice generation resolved across services.
- **Academic Scheduling:** Academic terms, room management, class schedules, and room reservations.
- **Notifications, Analytics & Audit:** In-app & email notifications, role-specific KPI dashboards, and audit/GDPR compliance logging.

---

## Architecture

```text
                 React SPA (Vite, :3000)
                        │  Bearer JWT
                        ▼
        ┌──────────────────────────────┐
        │  API Gateway (:9091)         │  Spring Cloud Gateway
        │  - Validates JWT (HS256)     │
        │  - Injects X-User-* headers  │
        │  - Routes by path            │
        └──────────────┬───────────────┘
                       │  lb://service-name (Eureka)
        ┌──────────────┼───────────────────────────────┐
        ▼              ▼                               ▼
   iam-service   course-service  enrollment / assignment / exam /
                                 finance / scheduling / notification /
                                 analytics / audit
        │                                   ▲
        └──── OpenFeign (X-Service-Key) ────┘
                       ▲
               Eureka Server (:8761)
```

---

## Tech Stack

### Backend (`synapse_backend`)
- **Java 21**, **Spring Boot 3.3.5**, **Spring Cloud 2023.0.3**
- **Netflix Eureka** (Service Discovery) & **Spring Cloud Gateway** (API Gateway)
- **Spring Cloud OpenFeign** (Inter-service communication)
- **Spring Security** + **JJWT 0.12.5** (JWT authentication)
- **Spring Data JPA / Hibernate** + **MySQL 8** (Database-per-service pattern)
- **Apache POI 5.3.0** (Excel import/export) & **springdoc-openapi 2.6.0** (Swagger UI)

### Frontend (`synapse_frontend`)
- **React 18.3**, **Vite 5.4**, **React Router 6.26**
- **TanStack Query 5**, **Axios**, **React Hook Form**
- **Tailwind CSS 3.4**, **Recharts**, **Lucide React**, **React Hot Toast**, **SheetJS (`xlsx`)**

---

## Microservices & Ports

| Service | Port | Database Schema | Description |
|---|---:|---|---|
| `eureka-server` | `8761` | — | Service registry & discovery |
| `api-gateway` | `9091` | — | Single entry point, routing & JWT filter |
| `iam-service` | `8081` | `synapse_iam` | Auth, JWT/refresh tokens, users, roles |
| `course-service` | `8082` | `synapse_course` | Courses, syllabus, content & progress |
| `enrollment-service` | `8083` | `synapse_enrollment` | Course enrollments & approvals |
| `assignment-service` | `8084` | `synapse_assignment` | Assignments, submissions & grading |
| `audit-service` | `8086` | `synapse_audit` | Audit logs, compliance & GDPR |
| `notification-service` | `8087` | `synapse_notification` | In-app & email notifications |
| `analytics-service` | `8088` | `synapse_analytics` | KPIs, dashboards & reports |
| `exam-proctoring-service` | `8089` | `synapse_exam` | Exams, MCQ bank, attempts & proctoring |
| `finance-ledger-service` | `8090` | `synapse_finance` | Invoices, payments, refunds & scholarships |
| `scheduling-service` | `8091` | `synapse_scheduling` | Terms, rooms, schedules & reservations |
| `synapse_frontend` | `3000` | — | React SPA (proxies `/api` to `:9091`) |

---

## Prerequisites

- **JDK 21**
- **Apache Maven 3.9+**
- **Node.js 18+** & **npm**
- **MySQL 8** running on `localhost:3306` with `root` / `root` (schemas are auto-created via `createDatabaseIfNotExist=true`)

---

## Getting Started

### 1. Build & Run the Backend
```bash
cd synapse_backend
mvn clean package -DskipTests
```

Start `eureka-server` first, then `api-gateway` and the remaining microservices:
```bash
java -jar eureka-server/target/eureka-server-1.0.0.jar
java -jar api-gateway/target/api-gateway-1.0.0.jar
java -jar iam-service/target/iam-service-1.0.0.jar
java -jar course-service/target/course-service-1.0.0.jar
java -jar enrollment-service/target/enrollment-service-1.0.0.jar
java -jar assignment-service/target/assignment-service-1.0.0.jar
java -jar audit-service/target/audit-service-1.0.0.jar
java -jar notification-service/target/notification-service-0.0.1-SNAPSHOT.jar
java -jar analytics-service/target/analytics-service-1.0.0.jar
java -jar exam-proctoring-service/target/exam-proctoring-service-1.0.0.jar
java -jar finance-ledger-service/target/finance-ledger-service-1.0.0.jar
java -jar scheduling-service/target/scheduling-service-1.0.0.jar
```

### 2. Run the Frontend
```bash
cd synapse_frontend
npm install
npm run dev
```

Open **http://localhost:3000** in your browser.
