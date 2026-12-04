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
- **Admins** can list users, view a user, view a user's notes, and delete a user (their notes are deleted too)
- First admin account is **seeded automatically** on startup from environment variables
- Request validation (400 on invalid input)
- Secrets loaded from `.env` locally, real environment variables in production

## Tech stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.2 (Spring Web MVC, Spring Security, Spring Data JPA, Validation) |
| Auth | Spring Security OAuth2 Resource Server (JWT, HS256) |
| Database | PostgreSQL |
| Build | Maven |
| Other | Lombok, Spring DevTools |

---

## Prerequisites

| Tool | Version | Check |
|---|---|---|
| JDK | 21 | `java -version` |
| Maven | 3.9+ | `mvn -version` |
| PostgreSQL | 14+ (or Docker) | `psql --version` |
| Docker *(optional)* | any recent | `docker --version` |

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

**PostgreSQL – option A: native install**

```bash
# Debian / Ubuntu
sudo apt install postgresql
sudo systemctl enable --now postgresql
```

**PostgreSQL – option B: Docker (no install needed)**

```bash
docker run -d --name demo-postgres \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=postgres \
  -e POSTGRES_DB=demo \
  -p 5432:5432 \
  postgres:17
```

> With option B the `demo` database is created automatically; you can skip "Create the database" below.

---

## Installation

### 1. Get the code

```bash
git clone <your-repo-url> demo
cd demo
```

### 2. Create the database

```bash
# native PostgreSQL
sudo -u postgres createdb demo

# (optional) set a password for the postgres user
sudo -u postgres psql -c "ALTER USER postgres PASSWORD 'postgres';"
```

Tables are created automatically on first start (`ddl-auto: update` in development).

### 3. Create your `.env`

```bash
cp .env.example .env
```

Then edit `.env` and fill in real values (see next section).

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
| `JWT_EXPIRATION_MINUTES` | ❌ | `60` | Token lifetime |
| `PORT` | ❌ | `8080` | HTTP port |
| `SPRING_PROFILES_ACTIVE` | ❌ | – | Set to `prod` in production |
| `JPA_DDL_AUTO` | ❌ | `validate` (prod only) | Override schema mode in prod (see [Production](#production-deployment)) |

### Example `.env`

```properties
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
| DELETE | `/users/{id}` | Delete a user and their notes (cannot delete yourself) |

### Validation rules

| Field | Rule |
|---|---|
| `name` | required, max 100 |
| `email` | required, valid email, unique |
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
├── pom.xml                   # dependencies (like package.json)
└── src/main
    ├── java/com/example/demo
    │   ├── DemoApplication.java      # entry point (like main.ts)
    │   ├── config
    │   │   ├── SecurityConfig.java   # JWT, route protection, password hashing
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
        └── application-prod.yml      # production overrides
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
docker run --rm -p 8080:8080 --env-file .env -e JPA_DDL_AUTO=update demo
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
- uses `ddl-auto: validate` → the schema is checked but **never modified**
- turns off SQL logging

Provide variables through your platform (never ship a `.env` inside the image):

| Platform | How |
|---|---|
| Linux server / systemd | `Environment=` or `EnvironmentFile=/etc/demo/demo.env` in the unit file |
| Docker / Compose | `-e`, `--env-file`, or `environment:` / `env_file:` |
| Kubernetes | `Secret` + `ConfigMap`, mounted with `envFrom` |
| PaaS (Render, Railway, Fly.io, Cloud Run, …) | Environment variables in the dashboard / CLI |

### First deployment (empty database)

`validate` fails if tables don't exist yet. For the **first** start only, set:

```
JPA_DDL_AUTO=update
```

then remove it. For long-term schema changes, adding migrations (Flyway or Liquibase) is recommended.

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
| `Connection to localhost:5432 refused` | PostgreSQL not running, wrong host/port in `DB_URL` |
| `password authentication failed for user` | Wrong `DB_USERNAME` / `DB_PASSWORD` |
| `database "demo" does not exist` | Run `createdb demo` (see [Installation](#2-create-the-database)) |
| `Schema-validation: missing table` (prod) | First deploy – set `JPA_DDL_AUTO=update` once |
| Startup error adding column `password` | Old `users` rows from an earlier version – clear the `users` table in dev |
| `Port 8080 already in use` | Set `PORT=8081` in `.env` or stop the other process |
| 401 on every request | Missing `Authorization: Bearer <token>` header, or token expired |
| 403 on `/users` | Your token belongs to a `USER`, log in as admin |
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
| `synchronize: true` | `spring.jpa.hibernate.ddl-auto: update` |
| `@nestjs/config` + `.env` | `application.yml` + `spring.config.import: optional:file:.env[.properties]` |
| `@nestjs/jwt` + `passport-jwt` | `spring-boot-starter-security-oauth2-resource-server` |
| `@UseGuards(AuthGuard('jwt'))` | Global in `SecurityConfig` (`anyRequest().authenticated()`) |
| `@Roles('admin')` + RolesGuard | `@PreAuthorize("hasRole('ADMIN')")` |
| `@Req() req.user` | `@AuthenticationPrincipal Jwt jwt` |
| `throw new NotFoundException()` | `throw new ResponseStatusException(HttpStatus.NOT_FOUND)` |
| `npm run start:dev` | `mvn spring-boot:run` (with DevTools) |
| `npm run build` | `mvn clean package` |

