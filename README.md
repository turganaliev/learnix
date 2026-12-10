# Learnix

A learning platform where students read lesson material and ask an AI assistant about it, with the assistant grounded in whatever page they are actually on. Conversations are saved per lesson, so a question asked last week is still there next to the lesson it was about.

Built this as a capstone project to go deeper than a typical CRUD app — the goal was a full-stack application with real authentication, real persistence, and a working third-party AI integration, deployed and reachable rather than just running on my machine.

**Live demo:** [https://learnix-n16i.onrender.com](https://learnix-n16i.onrender.com) 

> No sign-up needed: the sign-in page has **As a student** and **As a teacher**
> buttons. The teacher account can write and edit course material; the student
> account reads it and asks the assistant about it. Register instead if you want
> a private account — conversations belong to one user and are never shared.
>
> The API sleeps on the free tier, so the first page load takes about a minute
> while it starts up. The page says so while you wait.

![Learnix chat interface](docs/screenshot.png)

## Features

- **JWT authentication** — register, sign in, sign out, with tokens signed and verified server-side
- **Role-based authorization** — students read; teachers and admins author course material
- **Course and lesson authoring** — teachers write lessons in Markdown with a live preview, and reorder, edit or delete sections
- **Markdown lessons** — lesson notes render as formatted reading material, including tables and code blocks
- **Context-aware AI assistant** — the assistant sits beside the lesson and answers from the material on the page
- **One conversation per lesson** — chats are scoped to a section, created on the first question, and resumable; students can clear one and start over
- **A second assistant on the courses page** — same engine, different context: it knows which courses the student is enrolled in
- **Per-user data isolation** — users can only reach their own conversations; the API verifies ownership on every request
- **Structured logging** — request traces, timings, and failures at levels that make a production problem findable
- **Graceful degradation** — rate limits and API failures return readable messages instead of errors

## Tech stack

**Backend**
- Java 21, Spring Boot 4
- Spring Security + JWT (jjwt), method-level authorization
- Spring Data JPA / Hibernate
- PostgreSQL (Docker locally, managed instance in production)
- SLF4J / Logback
- JUnit 5, Mockito

**Frontend**
- React 19, React Router
- react-markdown + remark-gfm
- Axios with an auth interceptor
- Jest, React Testing Library

**Infrastructure**
- Docker (multi-stage build)
- GitHub Actions (CI on every pull request)
- Render (backend, database, and static frontend)

## Architecture

The backend follows a layered structure — controllers stay thin and delegate to services, which own the business logic and talk to repositories:

```
Controller  →  Service  →  Repository  →  PostgreSQL
                  ↓
           ContextProvider          (builds the prompt context)
                  ↓
             AiService     →        Gemini API
```

A few decisions worth noting:

**The server builds the AI context, not the client.** A question arrives as `{ sectionId, message }`. The server loads that section's content itself and sends it to Gemini as a *system instruction*, alongside the conversation so far. The alternative — letting the browser send the lesson text with the question — would mean trusting the client to describe what it is reading, and would put several KB on the wire with every message.

**Context sources are pluggable.** `ContextProvider` is an interface with one implementation per kind of page: `SectionContextProvider` reads the lesson, `DashboardContextProvider` reads the student's enrolments. The chat service resolves the right one by type and knows nothing about either. Adding a new kind of page means adding one class, not editing a growing `if` chain.

**Lesson text is framed, not trusted.** Section content is teacher-authored free text, so it is wrapped in an explicit delimiter and labelled as *material* in the system instruction. That does not solve prompt injection — nothing currently does — but it is the minimum that keeps a sentence inside a lesson from reading as an instruction to the model.

**One session per (user, section).** Chat sessions carry a nullable foreign key to a section: null means the standalone chat page, non-null means a lesson conversation. One entity serves both, and a unique constraint keeps a student from accumulating duplicate conversations on the same lesson.

**History is capped.** Each request carries at most the last 20 messages. The whole lesson already travels as context, so an unbounded history would make every question slower and more expensive than the one before it.

**JWT over sessions.** The API is stateless (`SessionCreationPolicy.STATELESS`), so no server-side session storage. A custom `JwtAuthenticationFilter` runs before the controllers, verifies the signature, and populates the security context — including the caller's role, which is read from the database rather than from the token so that a role change takes effect immediately rather than when the token expires.

**Ownership checks at the service layer.** A valid token proves *who* you are, not *what* you're allowed to see. Every request for a chat session compares the session's owner against the authenticated user before returning anything — preventing IDOR (Insecure Direct Object Reference), where a user could otherwise read someone else's conversation by guessing an ID. Role checks sit on top of this, not instead of it.

**DTOs at every boundary.** Entities are never serialized directly. Besides avoiding infinite JSON nesting from bidirectional relationships, this keeps sensitive fields (like password hashes) out of API responses entirely.

**Schema.** Users own many chat sessions; sessions own many messages, with cascade and orphan removal so deleting a session cleans up its messages. Courses own many sections. Courses and users are many-to-many via a join table.

## Logging

SLF4J has five levels and no `CRITICAL`, so rather than invent a sixth, the handful of conditions that take the whole assistant down — a rejected API key, for instance — are logged at `ERROR` with a `CRITICAL` marker that a log aggregator can alert on.

| Level | Used for | Example |
|---|---|---|
| `DEBUG` | request traces | `User izat called GET /api/courses/1/sections` |
| `INFO` | significant state changes | `Server started listening on port 8080` |
| `WARN` | handled problems | `Gemini rate limit hit; returning a holding message` |
| `ERROR` | unhandled failures | `POST /api/chat/request returned 500` |
| `ERROR` + `CRITICAL` | the service cannot do its job | `Gemini rejected our API key` |

Logs go to the console and to a rolling file under `logs/`.

## API

| Method | Path | Who |
|---|---|---|
| `POST` | `/api/users/register`, `/api/users/login` | anyone |
| `GET` | `/api/courses`, `/api/courses/{id}`, `/api/courses/{id}/sections` | signed in |
| `GET` | `/api/courses/enrolled` | signed in |
| `POST`/`DELETE` | `/api/courses/{id}/enrollment` | signed in |
| `POST`/`PUT`/`DELETE` | `/api/courses`, `/api/courses/{id}` | teacher, admin |
| `POST`/`PUT`/`DELETE` | `/api/courses/{id}/sections[/{sectionId}]` | teacher, admin |
| `POST` | `/api/chat/request` | signed in |
| `GET` | `/api/chat/sections/{id}/messages` | signed in |
| `DELETE` | `/api/chat/sections/{id}/messages` | signed in |
| `GET` | `/api/chat/sessions`, `/api/chat/sessions/{id}` | signed in |

## Running locally

**Prerequisites:** JDK 21+, Maven, Node.js, Docker, and a [Gemini API key](https://ai.google.dev/).

**1. Start PostgreSQL:**

```bash
docker run --name learnix-postgres \
  -e POSTGRES_USER=lms_user \
  -e POSTGRES_PASSWORD=your_password \
  -e POSTGRES_DB=lms_db \
  -p 5432:5432 \
  -d postgres:16
```

**2. Configure the backend.** Copy the example config and fill in your values:

```bash
cp src/main/resources/application-dev.properties.example \
   src/main/resources/application-dev.properties
```

You'll need a database password, a Gemini API key, and a JWT secret of at least 32 characters (HS256 requires a 256-bit key):

```bash
openssl rand -base64 48
```

**3. Run the backend:**

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

On first start the application seeds two courses with Markdown lessons and enrols any account that has no courses yet, so there is something to read immediately. Seeding matches on title, so it never overwrites material a teacher has edited.

**4. Run the frontend:**

```bash
cd frontend
npm install
npm start
```

Open `http://localhost:3000`.

**5. To author courses**, give your account the teacher role and sign in again:

```sql
UPDATE users SET role = 'TEACHER' WHERE username = 'your_username';
```

A *Teach* link then appears in the navigation.

## Tests

```bash
mvn clean test            # backend
cd frontend && npm test   # frontend
```

Backend tests cover service logic, controllers, authorization rules, and the Gemini integration (with the HTTP client mocked, so tests run offline). Frontend tests cover rendering, user interaction, and API calls including auth headers.

## Known limitations

What isn't done yet:

- **No progress tracking.** The home-page assistant knows which courses a student is enrolled in, but not how far through them they are. The shape is ready for it — a `SectionProgress` entity would be read inside `DashboardContextProvider` and nothing else would change.
- **Prompt injection is mitigated, not solved.** Lesson content is delimited and labelled, but a determined teacher-authored prompt could still influence the assistant.
- **CI runs against embedded H2**, not PostgreSQL, since the pipeline has no database service configured. Tests pass, but PostgreSQL-specific behavior isn't verified in CI.
- **No repository-layer tests** (`@DataJpaTest`) yet.
- **No schema migrations.** Hibernate's `ddl-auto=update` handles additive changes; a real deployment would want Flyway or Liquibase.
