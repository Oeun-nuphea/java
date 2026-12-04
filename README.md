# Demo – Notes API (Spring Boot)

A simple REST API where users manage their own notes and admins manage users.
Built with Spring Boot 4, Java 21, PostgreSQL and JWT authentication.

> Coming from NestJS? See [NestJS → Spring cheat sheet](#nestjs--spring-cheat-sheet) at the bottom.

---

## Table of contents

1. [Features](#features)
2. [Tech stack](#tech-stack)
3. [Prerequisites](#prerequisites)
4. [Installation](#installation)
5. [Environment variables (.env)](#environment-variables-env)
6. [Running locally](#running-locally)
7. [API reference](#api-reference)
8. [Project structure](#project-structure)
9. [Running with Docker](#running-with-docker)
10. [Production deployment](#production-deployment)
11. [Troubleshooting](#troubleshooting)
12. [NestJS → Spring cheat sheet](#nestjs--spring-cheat-sheet)

---

## Features

- Register / login with **JWT** (Bearer token)
- Roles: `USER` and `ADMIN`
- **Users** can create, read, update and delete **their own** notes
- **Admins** can list users, view a user, view a user's notes, and delete a user (**soft delete** – the user disappears, their notes stay in the database but are unreachable)
- First admin account is **seeded automatically** on startup from environment variables
- Request validation (400 on invalid input)
- **Swagger UI** for interactive API docs (enabled in dev, off in prod by default)
- Secrets loaded from `.env` locally, real environment variables in production

## Tech stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.2 (Spring Web MVC, Spring Security, Spring Data JPA, Validation) |
| Auth | Spring Security OAuth2 Resource Server (JWT, HS256) |
| API docs | springdoc-openapi (Swagger UI / OpenAPI 3) |
| Database | PostgreSQL |
| Build | Maven |
| Other | Lombok, Spring DevTools |

---

## Prerequisites

| Tool | Version | Check |
|---|---|---|
| JDK | 21 | `java -version` |
| Maven | 3.9+ | `mvn -version` |
| PostgreSQL | 14+ (only if not using Docker) | `psql --version` |
| Docker + Docker Compose *(recommended)* | any recent | `docker compose version` |

### Installing the tools (Linux)

**Java 21 + Maven via SDKMAN (recommended, works on any distro):**

```bash
curl -s "https://get.sdkman.io" | bash
source "$HOME/.sdkman/bin/sdkman-init.sh"
sdk install java 21-tem
sdk install maven
```

**Or with your package manager:**

```bash
# Debian / Ubuntu
sudo apt update
sudo apt install openjdk-21-jdk maven

# Fedora
sudo dnf install java-21-openjdk-devel maven

# Arch
sudo pacman -S jdk21-openjdk maven
```

**PostgreSQL – option A: Docker Compose (recommended, no install needed)**

Nothing to install besides Docker – see [Start the database](#3-start-the-database).

**PostgreSQL – option B: native install**

```bash
# Debian / Ubuntu
sudo apt install postgresql
sudo systemctl enable --now postgresql
```

---

## Installation

### 1. Get the code

```bash
git clone <your-repo-url> demo
cd demo
```

### 2. Create your `.env`

```bash
cp .env.example .env
```

Then edit `.env` and fill in real values (see [Environment variables](#environment-variables-env)).
The same file is used by **both** Docker Compose and Spring.

### 3. Start the database

**Option A – Docker Compose (recommended):**

```bash
docker compose up -d          # start Postgres in the background
docker compose ps             # should show demo-postgres as "healthy"
```

Docker Compose reads `.env` automatically and creates the database `DB_NAME`
with user `DB_USERNAME` / password `DB_PASSWORD`.

| Command | What it does |
|---|---|
| `docker compose up -d` | Start Postgres |
| `docker compose logs -f postgres` | Follow Postgres logs |
| `docker compose stop` | Stop (keep container and data) |
| `docker compose down` | Remove container (data kept in volume) |
| `docker compose down -v` | Remove container **and delete all data** |
| `docker compose exec postgres psql -U postgres -d demo` | Open a SQL shell |

> The `POSTGRES_*` values are applied **only when the volume is first created**.
> If you change `DB_USERNAME`, `DB_PASSWORD` or `DB_NAME` later, run `docker compose down -v` (deletes data) and start again.

**Option B – native PostgreSQL:**

```bash
sudo -u postgres createdb demo

# (optional) set a password for the postgres user
sudo -u postgres psql -c "ALTER USER postgres PASSWORD 'postgres';"
```

Tables are created automatically on first app start by **Flyway migrations** (see [Database migrations](#database-migrations-flyway)).

### 4. Download dependencies

```bash
mvn dependency:resolve
```

(Optional – `mvn spring-boot:run` also downloads them on first run.)

---

## Environment variables (.env)

Configuration lives in `src/main/resources/application.yml`. It only contains **variable names**
like `${DB_PASSWORD}` – the actual values come from:

1. **Real environment variables** (highest priority – used in production / Docker)
2. **`.env` file in the project root** (local development, like `dotenv` in NestJS)
3. Defaults in `application.yml` (only for non-secret settings)

`application.yml` loads `.env` with:

```yaml
spring:
  config:
    import: optional:file:.env[.properties]
```

### Variables

| Variable | Required | Default | Description |
|---|---|---|---|
| `DB_URL` | ✅ | – | JDBC URL, e.g. `jdbc:postgresql://localhost:5432/demo` |
| `DB_USERNAME` | ✅ | – | Database user |
| `DB_PASSWORD` | ✅ | – | Database password |
| `JWT_SECRET` | ✅ | – | Secret used to sign tokens. **At least 32 characters.** |
| `ADMIN_EMAIL` | ✅ | – | Email of the admin seeded on startup |
| `ADMIN_PASSWORD` | ✅ | – | Password of the seeded admin (min 8 chars) |
| `ADMIN_NAME` | ❌ | `Admin` | Display name of the seeded admin |
| `DB_NAME` | ✅ (Docker Compose) | – | Database created by `docker-compose.yml`. Must match the name in `DB_URL` |
| `DB_PORT` | ❌ | `5432` | Host port used by `docker-compose.yml`. If changed, update `DB_URL` too |
| `JWT_EXPIRATION_MINUTES` | ❌ | `60` | Token lifetime |
| `PORT` | ❌ | `8080` | HTTP port |
| `SPRING_PROFILES_ACTIVE` | ❌ | – | Set to `prod` in production |
| `JPA_DDL_AUTO` | ❌ | `validate` (prod only) | Hibernate schema mode in prod. Leave as `validate` – Flyway manages the schema |
| `SWAGGER_ENABLED` | ❌ | `false` (prod only) | Set `true` to expose Swagger UI in prod |

### Example `.env`

```properties
DB_NAME=demo
DB_URL=jdbc:postgresql://localhost:5432/demo
DB_USERNAME=postgres
DB_PASSWORD=postgres

JWT_SECRET=replace-with-a-long-random-secret-at-least-32-chars

ADMIN_EMAIL=admin@example.com
ADMIN_PASSWORD=admin12345
```

Generate a strong JWT secret:

```bash
openssl rand -base64 48
```

### `.env` rules

- Format is `KEY=VALUE`, one per line. Lines starting with `#` are comments.
- **No** `export` keyword, **no** multi-line values.
- The file is read relative to the **directory you start the app from** – always run from the project root.
- `.env` is in `.gitignore` – **never commit it**. Commit `.env.example` instead.
- If a required variable is missing, the app fails at startup with
  `Could not resolve placeholder 'XYZ'` – this is intentional.

---

## Running locally

From the project root:

```bash
docker compose up -d      # if the database is not running yet
mvn spring-boot:run
```

The API is available at **http://localhost:8080**.

On first start you should see a log line like:

```
Seeded admin account: admin@example.com
```

DevTools is enabled, so the app restarts automatically when you recompile
(in IntelliJ: *Build → Build Project*; in VS Code the Java extension compiles on save).

### Build a jar and run it

```bash
mvn clean package
java -jar target/demo-0.0.1-SNAPSHOT.jar
```

(Run it from the project root so `.env` is found.)

### Run tests

```bash
mvn test
```

---

## API reference

### Swagger UI

Open **http://localhost:8080/swagger-ui.html** in your browser.

| URL | Content |
|---|---|
| `/docs.html` | Swagger UI that **auto-applies the token** after login/register (recommended) |
| `/swagger-ui.html` | Standard Swagger UI (manual Authorize) |
| `/v3/api-docs` | OpenAPI JSON (import into Postman / Insomnia) |
| `/v3/api-docs.yaml` | OpenAPI YAML |

**Auto token (`/docs.html`):** run **POST /auth/login** (or `/auth/register`) with *Try it out* – the
returned `accessToken` is applied to **Authorize** automatically and kept after page refresh.

**Manual token (`/swagger-ui.html`):**

1. Expand **Auth → POST /auth/login**, click **Try it out**, enter credentials (e.g. the admin from `.env`) and **Execute**.
2. Copy `accessToken` from the response.
3. Click **Authorize** (top right), paste the token (without `Bearer `), click **Authorize**.
4. All other requests now send `Authorization: Bearer <token>`.

Swagger is **disabled in production** (`prod` profile) unless `SWAGGER_ENABLED=true`.

### Authentication header

All endpoints except `/auth/register` and `/auth/login` require:

```
Authorization: Bearer <accessToken>
```

### Auth

| Method | Path | Auth | Body | Description |
|---|---|---|---|---|
| POST | `/auth/register` | Public | `{ "name", "email", "password" }` | Create a USER account, returns token |
| POST | `/auth/login` | Public | `{ "email", "password" }` | Returns token |
| GET | `/auth/me` | Any user | – | Current user's profile |

**Auth response:**

```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresIn": 3600,
  "user": { "id": 2, "name": "Alice", "email": "alice@example.com", "role": "USER", "createdAt": "..." }
}
```

### Notes (own notes only)

| Method | Path | Body | Description |
|---|---|---|---|
| GET | `/notes` | – | List my notes (newest first) |
| GET | `/notes/{id}` | – | Get one of my notes |
| POST | `/notes` | `{ "title", "content" }` | Create a note |
| PUT | `/notes/{id}` | `{ "title", "content" }` | Update a note |
| DELETE | `/notes/{id}` | – | Delete a note |

Accessing another user's note returns **404**.

### Admin – users (ADMIN role only)

| Method | Path | Description |
|---|---|---|
| GET | `/users` | List all users |
| GET | `/users/{id}` | Get a user |
| GET | `/users/{id}/notes` | List a user's notes |
| DELETE | `/users/{id}` | Soft-delete a user (cannot delete yourself). Their email can be registered again |

### Validation rules

| Field | Rule |
|---|---|
| `name` | required, max 100 |
| `email` | required, valid email, unique among active users |
| `password` | required, 8–72 chars |
| `title` | required, max 200 |
| `content` | optional, max 10 000 |

### Status codes

| Code | Meaning |
|---|---|
| 200 / 201 / 204 | Success |
| 400 | Validation failed / bad request |
| 401 | Missing, invalid or expired token; wrong login credentials |
| 403 | Logged in but not allowed (e.g. USER calling `/users`) |
| 404 | Not found (or not yours) |
| 409 | Email already in use |

### Quick test with curl

```bash
# 1. Register a user
curl -s -X POST localhost:8080/auth/register \
  -H "Content-Type: application/json" \
  -d '{"name":"Alice","email":"alice@example.com","password":"password123"}'

# 2. Login and store the token (requires jq)
TOKEN=$(curl -s -X POST localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"alice@example.com","password":"password123"}' | jq -r .accessToken)

# 3. Create and list notes
curl -s -X POST localhost:8080/notes \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"title":"First note","content":"Hello"}'

curl -s localhost:8080/notes -H "Authorization: Bearer $TOKEN"

# 4. Login as admin and list users
ADMIN_TOKEN=$(curl -s -X POST localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@example.com","password":"admin12345"}' | jq -r .accessToken)

curl -s localhost:8080/users -H "Authorization: Bearer $ADMIN_TOKEN"
```

---

## Project structure

```
.
├── .env                      # local secrets (git-ignored)
├── .env.example              # template for .env (committed)
├── Dockerfile
├── docker-compose.yml        # local Postgres for development
├── pom.xml                   # dependencies (like package.json)
└── src/main
    ├── java/com/example/demo
    │   ├── DemoApplication.java      # entry point (like main.ts)
    │   ├── config
    │   │   ├── SecurityConfig.java   # JWT, route protection, password hashing
    │   │   ├── OpenApiConfig.java    # Swagger / OpenAPI setup
    │   │   └── AdminSeeder.java      # creates the first admin on startup
    │   ├── auth                      # register / login / me
    │   │   ├── AuthController.java
    │   │   ├── AuthService.java
    │   │   ├── JwtService.java
    │   │   └── dto/
    │   ├── user                      # User entity + admin endpoints
    │   │   ├── User.java
    │   │   ├── Role.java
    │   │   ├── UserRepository.java
    │   │   ├── UserService.java
    │   │   ├── UserController.java
    │   │   └── dto/
    │   └── note                      # Note entity + CRUD for own notes
    │       ├── Note.java
    │       ├── NoteRepository.java
    │       ├── NoteService.java
    │       ├── NoteController.java
    │       └── dto/
    └── resources
        ├── application.yml           # base config (dev)
        ├── application-prod.yml      # production overrides
        ├── db/migration/             # Flyway SQL migrations (V1__init.sql, V2__..., ...)
        └── static/docs.html          # Swagger UI with auto token
```

---

## Database migrations (Flyway)

The schema is managed by **Flyway** (like TypeORM / Prisma migrations). Hibernate runs with
`ddl-auto: validate`: it only checks that the entities match the tables and **never changes** them.

- Migrations live in `src/main/resources/db/migration/`.
- They run **automatically on app startup**, in version order. No separate command is needed.
- Applied migrations are recorded in the `flyway_schema_history` table.

### Adding a change

1. Change the entity (e.g. add a field to `Note.java`).
2. Create the next migration file with the matching SQL:

   ```
   src/main/resources/db/migration/V2__add_pinned_to_notes.sql
   ```
   ```sql
   ALTER TABLE notes ADD COLUMN pinned BOOLEAN NOT NULL DEFAULT FALSE;
   ```
3. Restart the app – Flyway applies `V2`, then Hibernate validates the result.

### Rules

- File name format: `V<version>__<description>.sql` – **two** underscores, e.g. `V3__create_tags.sql`.
- **Never edit or delete a migration that has already run** (Flyway checks checksums and the app will fail to start). Fix mistakes with a new migration.
- Unlike `typeorm migration:generate`, Flyway does **not** generate SQL from entities – you write it yourself.
- There is no automatic "down"/revert in Flyway Community; write a new migration to undo a change.

### Existing databases

`spring.flyway.baseline-on-migrate: true` handles databases whose tables were created earlier
(e.g. by Hibernate `ddl-auto: update`): Flyway marks them as version 1 and **skips** `V1__init.sql`,
then applies `V2+` normally. On an empty database, `V1__init.sql` runs and creates all tables.

Reset a **development** database completely (deletes all data):

```sql
DROP SCHEMA public CASCADE;
CREATE SCHEMA public;
```

---

## Running with Docker

The `Dockerfile` builds the jar and runs it with `SPRING_PROFILES_ACTIVE=prod`.
`.env` is **not** copied into the image (see `.dockerignore`) – pass variables at runtime.

```bash
docker build -t demo .
```

**Using your `.env` file:**

```bash
docker run --rm -p 8080:8080 --env-file .env demo
```

**Or explicit variables:**

```bash
docker run --rm -p 8080:8080 \
  -e DB_URL=jdbc:postgresql://<db-host>:5432/demo \
  -e DB_USERNAME=demo \
  -e DB_PASSWORD=<strong-password> \
  -e JWT_SECRET=<random-32+-chars> \
  -e ADMIN_EMAIL=admin@yourdomain.com \
  -e ADMIN_PASSWORD=<strong-password> \
  demo
```

> **Database on your host machine?** Inside a container, `localhost` is the container itself.
> On Linux add `--add-host=host.docker.internal:host-gateway` and use
> `DB_URL=jdbc:postgresql://host.docker.internal:5432/demo`.
> If PostgreSQL runs in Docker too, put both containers on the same Docker network and use the container name as host.

---

## Production deployment

Set `SPRING_PROFILES_ACTIVE=prod`. This loads `application-prod.yml`, which:

- has **no defaults** for secrets → the app refuses to start if any are missing
- runs Flyway migrations on startup, then uses `ddl-auto: validate` → Hibernate never modifies the schema
- turns off SQL logging
- disables Swagger UI and `/v3/api-docs` (override with `SWAGGER_ENABLED=true`)

Provide variables through your platform (never ship a `.env` inside the image):

| Platform | How |
|---|---|
| Linux server / systemd | `Environment=` or `EnvironmentFile=/etc/demo/demo.env` in the unit file |
| Docker / Compose | `-e`, `--env-file`, or `environment:` / `env_file:` |
| Kubernetes | `Secret` + `ConfigMap`, mounted with `envFrom` |
| PaaS (Render, Railway, Fly.io, Cloud Run, …) | Environment variables in the dashboard / CLI |

### First deployment (empty database)

Nothing special: Flyway runs `V1__init.sql` on the first start and creates all tables.

### Production checklist

- [ ] Strong, unique `JWT_SECRET` (`openssl rand -base64 48`)
- [ ] Strong `ADMIN_PASSWORD`, and change it / keep it secret
- [ ] Dedicated DB user (not `postgres`) with a strong password
- [ ] `SPRING_PROFILES_ACTIVE=prod`
- [ ] HTTPS in front of the app (reverse proxy / load balancer)

---

## Troubleshooting

| Problem | Cause / fix |
|---|---|
| `Could not resolve placeholder 'DB_URL'` (or another var) | `.env` missing, variable missing, or app not started from project root |
| `app.jwt.secret must be at least 32 bytes for HS256` | Make `JWT_SECRET` longer |
| `Connection to localhost:5432 refused` | PostgreSQL not running (`docker compose up -d`), wrong host/port in `DB_URL` |
| `port is already allocated` on `docker compose up` | Another Postgres uses 5432 – stop it, or set `DB_PORT=5433` and `DB_URL=...localhost:5433/...` |
| `password authentication failed` after changing `.env` | Compose volume was created with old values – `docker compose down -v` then `up -d` (deletes data) |
| `password authentication failed for user` | Wrong `DB_USERNAME` / `DB_PASSWORD` |
| `database "demo" does not exist` | Docker: check `DB_NAME` matches `DB_URL`. Native: run `createdb demo` (see [Installation](#3-start-the-database)) |
| `Schema-validation: missing table` / `missing column` | An entity changed without a matching Flyway migration – add `V<next>__....sql` |
| `Validate failed: Migrations have failed validation` / checksum mismatch | An already-applied migration file was edited – revert the edit and add a new migration instead |
| Startup error adding column `password` | Old `users` rows from an earlier version – clear the `users` table in dev |
| `Port 8080 already in use` | Set `PORT=8081` in `.env` or stop the other process |
| 401 on every request | Missing `Authorization: Bearer <token>` header, or token expired |
| 403 on `/users` | Your token belongs to a `USER`, log in as admin |
| Swagger UI returns 404 | Running with `prod` profile – set `SWAGGER_ENABLED=true`, or use `/swagger-ui.html` (not `/swagger`) |
| Swagger "Try it out" returns 401 | Click **Authorize** and paste the token from `/auth/login` |
| `release version 21 not supported` | Maven is using an older JDK – check `mvn -version` and `JAVA_HOME` |

---

## NestJS → Spring cheat sheet

| NestJS | Spring Boot (this project) |
|---|---|
| `package.json` | `pom.xml` |
| `main.ts` | `DemoApplication.java` |
| `@Module` | Packages (`auth`, `user`, `note`) – components are auto-discovered |
| `@Controller('notes')`, `@Get()` | `@RestController`, `@RequestMapping("/notes")`, `@GetMapping` |
| `@Injectable()` service | `@Service` |
| Constructor injection | Constructor injection (`@RequiredArgsConstructor` from Lombok) |
| DTO + `class-validator` + `ValidationPipe` | `record` DTO + `@NotBlank`, `@Email` + `@Valid` |
| TypeORM entity / repository | JPA `@Entity` / `JpaRepository` |
| `synchronize: true` | `spring.jpa.hibernate.ddl-auto: update` (not used here) |
| TypeORM / Prisma migrations | Flyway – `src/main/resources/db/migration/V*__*.sql`, run on startup |
| `@nestjs/config` + `.env` | `application.yml` + `spring.config.import: optional:file:.env[.properties]` |
| `@nestjs/jwt` + `passport-jwt` | `spring-boot-starter-security-oauth2-resource-server` |
| `@UseGuards(AuthGuard('jwt'))` | Global in `SecurityConfig` (`anyRequest().authenticated()`) |
| `@Roles('admin')` + RolesGuard | `@PreAuthorize("hasRole('ADMIN')")` |
| `@Req() req.user` | `@AuthenticationPrincipal Jwt jwt` |
| `throw new NotFoundException()` | `throw new ResponseStatusException(HttpStatus.NOT_FOUND)` |
| `@nestjs/swagger`, `SwaggerModule.setup()` | `springdoc-openapi-starter-webmvc-ui` (auto-configured) |
| `@ApiTags('notes')` | `@Tag(name = "Notes")` |
| `@ApiBearerAuth()` / `addBearerAuth()` | `@SecurityScheme` + `@SecurityRequirement` in `OpenApiConfig` |
| `npm run start:dev` | `mvn spring-boot:run` (with DevTools) |
| `npm run build` | `mvn clean package` |

