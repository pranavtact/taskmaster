# Taskmaster

Taskmaster is a Spring Boot backend for collaborative task tracking and project management. The repository currently implements phases 0 through 5 from `docs/implementation-plan.md`: project setup, persistence, authentication, project membership, task lifecycle, and task collaboration.

## Implemented So Far

- Phase 0: project scaffold, Flyway migrations, environment profiles, and build setup
- Phase 1: core entities, repositories, and relational schema
- Phase 2: JWT authentication, logout revocation, profile endpoints, and global error handling
- Phase 3: project creation, membership management, and project-scoped access control
- Phase 4: task CRUD, assignment, filtering, search, sorting, and pagination
- Phase 5: task comments and attachment metadata, plus task detail responses that include collaboration data

## Tech Stack

- Java 17
- Spring Boot 3.3.2
- Maven
- Spring Web, Spring Security, Spring Data JPA, Validation, Actuator
- Flyway for database migrations
- MySQL 8 for runtime persistence
- H2 for tests

## Prerequisites

- JDK 17 or newer
- Maven 3.9+ if you are not using a wrapper
- MySQL 8.x for local runtime execution

## Local Database Setup

Create the database before running the app against MySQL:

```sql
CREATE DATABASE taskmaster CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
```

## Configuration

The application expects these environment variables when running with MySQL:

- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
- `JWT_SECRET`
- `JWT_EXPIRATION`

The `test` profile uses H2 and does not require MySQL. The application can therefore run its test suite without a live database server.

## Run the Application

```bash
mvn spring-boot:run
```

## Run Tests

```bash
mvn test
```

## API Overview

### Authentication

- `POST /api/auth/register`
- `POST /api/auth/login`
- `POST /api/auth/logout`

### Profile

- `GET /api/users/me`
- `PUT /api/users/me`

### Projects

- `POST /api/projects`
- `GET /api/projects`
- `GET /api/projects/{projectId}`
- `POST /api/projects/{projectId}/members`

### Tasks

- `POST /api/projects/{projectId}/tasks`
- `GET /api/projects/{projectId}/tasks`
- `GET /api/tasks/{taskId}`
- `PUT /api/tasks/{taskId}`
- `PATCH /api/tasks/{taskId}/assign`
- `DELETE /api/tasks/{taskId}`

### Collaboration

- `POST /api/tasks/{taskId}/comments`
- `POST /api/tasks/{taskId}/attachments`

## Database Migrations

Flyway migrations live under `src/main/resources/db/migration`. The schema is versioned so later phases can add new tables and constraints without manual database edits.

## Validation

The repository includes integration coverage for:

- repository/domain relationships
- authentication and profile flows
- project and membership access control
- task CRUD, search, filtering, assignment, and deletion
- task comments and attachment metadata

## Planned Next Phases

The remaining roadmap covers:

- Gemini-based task suggestion support
- a basic UI
- real-time WebSocket notifications
- hardening, observability, and production readiness
