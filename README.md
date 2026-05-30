# Learning Platform

## Project Overview

Learning Platform is a Spring Boot REST API that connects parents with teachers offering online courses. Teachers can create course offerings and schedule sessions. Parents can browse available offerings, book sessions, and manage their bookings.

The platform handles real-world concerns like timezone-aware session display, duplicate booking prevention, and concurrent booking conflict detection.

---

## Tech Stack

| Layer | Technology |
|-------|-----------|
| Language | Java 21 (Amazon Corretto) |
| Framework | Spring Boot 4.0.6 |
| Persistence | Spring Data JPA + Hibernate 7 |
| Database | MySQL 8 |
| Validation | Jakarta Bean Validation |
| Build Tool | Maven 3.9 (via wrapper) |
| Testing | JUnit 5, Mockito 5, H2 (in-memory) |
| Containerization | Docker (amazoncorretto:21-alpine) |

---

## Setup Instructions

### Prerequisites

- Java 21+
- Maven 3.9+ (or use the included `./mvnw` wrapper)
- MySQL 8
- Docker (optional)

### 1. Clone the Repository

```bash
git clone <repository-url>
cd LearningPlatform
```

### 2. Create the Database

```sql
CREATE DATABASE learning_platform;
```

### 3. Configure Environment Variables

Set the following environment variables or edit `src/main/resources/application.properties` directly:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/learning_platform
spring.datasource.username=<your_username>
spring.datasource.password=<your_password>
```

### 4. Load Sample Data (Optional)

```bash
mysql -u <your_username> -p learning_platform < src/main/resources/sample-data.sql
```

---

## Environment Variables

These can be passed as environment variables at runtime (especially useful with Docker):

| Variable | Description | Example |
|----------|-------------|---------|
| `SPRING_DATASOURCE_URL` | JDBC connection URL | `jdbc:mysql://localhost:3306/learning_platform` |
| `SPRING_DATASOURCE_USERNAME` | Database username | `root` |
| `SPRING_DATASOURCE_PASSWORD` | Database password | `yourpassword` |

When running locally, these can also be set in `src/main/resources/application.properties`.

---

## API Documentation

### Teacher APIs

#### Create Offering
```
POST /api/teacher/offerings
```
Request body:
```json
{
  "courseId": 1,
  "teacherId": 1,
  "name": "Morning Batch"
}
```
Response:
```json
{
  "id": 6,
  "name": "Morning Batch",
  "courseName": "Python Coding",
  "teacherName": "Alice Johnson",
  "sessions": []
}
```

---

#### Add Sessions to Offering
```
POST /api/teacher/offerings/{offeringId}/sessions
```
Request body:
```json
{
  "teacherId": 1,
  "sessions": [
    { "startTime": "2025-09-06T10:00:00Z", "endTime": "2025-09-06T11:00:00Z" },
    { "startTime": "2025-09-13T10:00:00Z", "endTime": "2025-09-13T11:00:00Z" }
  ]
}
```
> All times must be in UTC ISO-8601 format. `startTime` must be before `endTime`.

---

#### Get Teacher's Offerings
```
GET /api/teacher/{teacherId}/offerings
```
Response:
```json
[
  {
    "id": 1,
    "name": "Saturday Batch",
    "courseName": "Python Coding",
    "teacherName": "Alice Johnson",
    "sessions": [
      { "id": 1, "startTime": "2025-07-05 18:00 EDT", "endTime": "2025-07-05 19:00 EDT" }
    ]
  }
]
```

---

### Parent APIs

#### Browse All Offerings
```
GET /api/parent/offerings?timezone=Asia/Kolkata
```
> `timezone` is optional. Defaults to UTC. Session times are returned formatted in the requested timezone. Use IANA timezone IDs (e.g. `Asia/Kolkata`, `America/New_York`, `Europe/London`).

---

#### Book an Offering
```
POST /api/parent/bookings
```
Request body:
```json
{
  "parentId": 3,
  "offeringId": 5
}
```
Response `201 Created`:
```json
{
  "bookingId": 10,
  "offering": {
    "id": 5,
    "name": "Weekend Warriors",
    "courseName": "Roblox Game Design",
    "teacherName": "Alice Johnson",
    "sessions": [...]
  }
}
```

---

#### Get Parent's Bookings
```
GET /api/parent/{parentId}/bookings
```

---

### Error Responses

All errors return a JSON body with an `error` field:

```json
{ "error": "Booking conflict: a session overlaps with an already booked offering" }
```

| HTTP Status | Scenario |
|-------------|----------|
| `400 Bad Request` | Invalid input, missing required fields, entity not found, invalid time range |
| `409 Conflict` | Duplicate booking or session time overlap with an existing booking |

---

## Database Schema Overview

```
users
├── id           BIGINT PK
├── name         VARCHAR NOT NULL
├── email        VARCHAR NOT NULL UNIQUE
├── role         ENUM('TEACHER', 'PARENT') NOT NULL
└── timezone     VARCHAR NOT NULL  ← IANA timezone ID

courses
├── id           BIGINT PK
├── title        VARCHAR NOT NULL
└── description  VARCHAR

offerings
├── id           BIGINT PK
├── name         VARCHAR NOT NULL
├── course_id    BIGINT FK → courses.id
└── teacher_id   BIGINT FK → users.id

sessions
├── id           BIGINT PK
├── offering_id  BIGINT FK → offerings.id
├── start_time   DATETIME NOT NULL  ← stored in UTC
└── end_time     DATETIME NOT NULL  ← stored in UTC

bookings
├── id           BIGINT PK
├── parent_id    BIGINT FK → users.id
├── offering_id  BIGINT FK → offerings.id
└── UNIQUE(parent_id, offering_id)
```

> Courses are pre-seeded via `sample-data.sql`. There is no API to create courses — this is an admin-level concern.

---

## Assumptions Made

- **Users are pre-seeded** — there is no registration or authentication API. Users (teachers and parents) are loaded via `sample-data.sql`.
- **Courses are pre-seeded** — courses are fixed and managed at the database level, not via API.
- **No authentication** — the API trusts the `teacherId` and `parentId` passed in request bodies. Role validation is done by looking up the user's role in the database.
- **A teacher can only add sessions to their own offering** — the `teacherId` in the add-sessions request must match the offering's owner.
- **An offering with no sessions cannot be booked** — at least one session must exist before a parent can book.
- **Session overlap is checked across all booked offerings** — not just within the same course.
- **All times from callers are expected in UTC ISO-8601** (e.g. `2025-09-06T10:00:00Z`).

---

## Concurrency Handling Approach

When two parents attempt to book the same offering simultaneously, or when the same parent submits concurrent booking requests, a race condition could cause both to pass the overlap check and result in a double booking.

This is handled using **pessimistic locking** at the database level:

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT b FROM Booking b JOIN b.offering o JOIN o.sessions s WHERE b.parent.id = :parentId")
List<Booking> findByParentIdWithLock(Long parentId);
```

Before performing any overlap or duplicate check, the service acquires a `PESSIMISTIC_WRITE` lock on all existing bookings for that parent. This serializes concurrent booking attempts for the same parent — the second request will block until the first transaction commits, ensuring the overlap check always sees the latest committed state.

The full booking flow within `@Transactional`:
1. Acquire pessimistic write lock on parent's existing bookings
2. Check for duplicate booking
3. Check for session time overlaps
4. Save the new booking

---

## Timezone Handling Approach

All session times are **stored in UTC** in the database using Java's `Instant` type, which is timezone-agnostic.

When returning session data to the client, times are **converted to the requested timezone** on the fly:

```
GET /api/parent/offerings?timezone=Asia/Kolkata
```

- If no timezone is provided, it defaults to `UTC`
- The timezone must be a valid IANA timezone ID (e.g. `Asia/Kolkata`, `America/New_York`, `Europe/London`, `Asia/Tokyo`)
- Session times in responses are formatted as `yyyy-MM-dd HH:mm z` (e.g. `2025-07-05 15:30 IST`)
- For teacher APIs, session times are displayed in the teacher's own timezone (stored on the user record)
- For parent booking responses, session times are displayed in the parent's own timezone

Common IANA timezone IDs:

| Timezone | IANA ID |
|----------|---------|
| India Standard Time | `Asia/Kolkata` |
| US Eastern | `America/New_York` |
| US Pacific | `America/Los_Angeles` |
| UK | `Europe/London` |
| Japan | `Asia/Tokyo` |

---

## Steps to Run the Application Locally

### Option 1 — Run with Maven

```bash
# 1. Create the database
mysql -u root -p -e "CREATE DATABASE learning_platform;"

# 2. Load sample data (optional)
mysql -u root -p learning_platform < src/main/resources/sample-data.sql

# 3. Run the application
./mvnw spring-boot:run
```

The API will be available at `http://localhost:8080`.

---

### Option 2 — Run with Docker

```bash
# 1. Build the Docker image
docker build -t learning-platform .

# 2. Run the container (MySQL must be running on host)
docker run -p 8080:8080 \
  -e SPRING_DATASOURCE_URL=jdbc:mysql://host.docker.internal:3306/learning_platform \
  -e SPRING_DATASOURCE_USERNAME=<your_username> \
  -e SPRING_DATASOURCE_PASSWORD=<your_password> \
  learning-platform
```

---

### Option 3 — Run with Docker Compose (App + MySQL together)

Create a `docker-compose.yml`:

```yaml
services:
  mysql:
    image: mysql:8
    environment:
      MYSQL_DATABASE: learning_platform
      MYSQL_ROOT_PASSWORD: <your_password>
    ports:
      - "3306:3306"

  app:
    build: .
    ports:
      - "8080:8080"
    environment:
      SPRING_DATASOURCE_URL: jdbc:mysql://mysql:3306/learning_platform
      SPRING_DATASOURCE_USERNAME: root
      SPRING_DATASOURCE_PASSWORD: <your_password>
    depends_on:
      - mysql
```

```bash
docker compose up
```

---

### Running Tests

Tests use H2 in-memory database and do not require MySQL:

```bash
./mvnw test
```

| Test Class | Type | What It Covers |
|------------|------|----------------|
| `OfferingServiceTest` | Unit | Create offering, role validation, get offerings |
| `BookingServiceTest` | Unit | Book offering, conflict detection, duplicate guard |
| `ParentControllerIntegrationTest` | Integration | All parent endpoints, conflict and error scenarios |
| `TeacherControllerIntegrationTest` | Integration | All teacher endpoints, validation and error scenarios |
