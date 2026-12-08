# SplitSmart Backend — Full Project Breakdown

> Senior-level audit: every file, every setting, every gap, and a build plan.
> Generated from the actual repository contents and a real build + boot run on this branch.
> Branch `generate-output`, HEAD `5644379`.

---

## 0. Snapshot

| Item | Value |
|---|---|
| Project | SplitSmart Backend (`com.splitsmart:splitsmart-backend:1.0.0`) |
| Purpose | Expense-splitting / shared-expense manager API (Splitwise-style) |
| Stack | Java 17, Spring Boot 3.1.5, Spring Data JPA, Spring Security, MySQL 8, JWT (jjwt), Lombok, Maven |
| Total Java code | **111 lines across 6 files** |
| Endpoints | **0** |
| Tests | **0** |
| UI / frontend | **None** (API only, port 8080) |
| Containerization | **None** (no Dockerfile, no compose) |
| CI/CD | **None** (no `.github/`) |
| DB migrations | **None** (Hibernate `ddl-auto=update`) |
| Builds? | **Yes** — `BUILD SUCCESS` (verified) |
| Boots? | **Yes** — Tomcat on 8080, 3 tables created (verified) |
| Usable as a product? | **No** — it authenticates everything and serves nothing |

**One-line verdict:** this is a *skeleton*, not an application. It is a correctly-wired Spring Boot
project with three database tables and two repository interfaces, but it has no business logic,
no API, no authentication implementation, no tests, and no deployment story. It is roughly
**10–15% of a working expense-splitting backend**.

---

## 1. What the project is meant to be

Inferred from the artifact description ("Java Spring Boot Backend for SplitSmart Expense Manager"),
the entity names, and the repository query methods:

- Users register and log in (JWT dependencies + `jwt.*` properties are configured).
- Users belong to **groups** (implied by `Expense.groupId`, `findByGroupId`).
- Users record **expenses** paid by one member of a group.
- Expenses are split among members (implied by `Settlement`, `recipientId`, `payerId`).
- Members **settle up** with each other.

The *vocabulary* of the domain is present. The *behaviour* is entirely absent.

---

## 2. File-by-file inventory

Every tracked file in the repository, with its real state.

| # | File | Lines | What it does | State |
|---|---|---|---|---|
| 1 | `README.md` | 1 (13 bytes, no newline) | Contains only `# split-Smart` | Placeholder — no setup docs |
| 2 | `pom.xml` | 103 | Maven build: Boot parent 3.1.5, web, JPA, security, MySQL, jjwt, Lombok, test | **Repaired this session** (was truncated) |
| 3 | `.gitignore` | 1 | Ignores `target/` | **Added this session** (was missing entirely) |
| 4 | `src/main/java/com/splitsmart/SplitSmartApplication.java` | 12 | `@SpringBootApplication` + `main()` | **Added this session** (was missing → app could not start) |
| 5 | `src/main/java/com/splitsmart/models/User.java` | 20 | `@Entity users`: id, name, email (unique), passwordHash | Real, minimal |
| 6 | `src/main/java/com/splitsmart/models/Expense.java` | 26 | `@Entity expenses`: id, groupId, paidById, amount, description, createdAt | **Added this session** (was referenced but missing) |
| 7 | `src/main/java/com/splitsmart/models/Settlement.java` | 26 | `@Entity settlements`: id, expenseId, payerId, recipientId, amount, settledAt | **Added this session** (was referenced but missing) |
| 8 | `src/main/java/com/splitsmart/repositories/ExpenseRepository.java` | 13 | `JpaRepository<Expense, Long>` + `findByGroupId`, `findByPaidById` | Real |
| 9 | `src/main/java/com/splitsmart/repositories/SettlementRepository.java` | 14 | `JpaRepository<Settlement, Long>` + `findByExpenseId`, `findByPayerId`, `findByRecipientId` | Real |
| 10 | `src/main/resources/application.properties` | 23 | Datasource, JPA, JWT, logging config | Real, but has committed credentials and production-unsafe defaults |

**Directories that do not exist but must, in any real service:**
`src/main/java/com/splitsmart/controllers/`, `.../services/`, `.../dto/`, `.../config/`, `.../security/`,
`.../exceptions/`, `.../mappers/`, `src/main/resources/db/migration/`, `src/test/java/...`

---

## 3. Dependency audit

| Dependency | Declared | Actually used | Verdict |
|---|---|---|---|
| `spring-boot-starter-web` | yes | Tomcat runs, but **no `@RestController` exists** | Needed, unused |
| `spring-boot-starter-data-jpa` | yes | Yes — repositories + Hibernate DDL | ✅ Used |
| `spring-boot-starter-security` | yes | **No `SecurityConfig`** → Boot defaults lock everything | Needed, unconfigured (this is why everything returns 401) |
| `mysql-connector-j:8.0.33` | yes | Yes — connects to MySQL | ✅ Used (**coordinates fixed this session**) |
| `jjwt-api / jjwt-impl / jjwt-jackson 0.11.5` | yes | **Zero JWT code anywhere** | Dead weight |
| `lombok` | yes | `@Data` on all 3 entities | ✅ Used |
| `spring-boot-starter-test` | yes | **No test sources** | Unused |

**Missing dependencies a production service needs:**

| Missing | Why it matters |
|---|---|
| `spring-boot-starter-validation` | No `@Valid`, `@NotBlank`, `@Email` — requests can't be validated |
| `flyway-core` (or Liquibase) | Schema is currently mutated by Hibernate at runtime — unacceptable for real data |
| `spring-boot-starter-actuator` | No `/actuator/health` → no container healthcheck, no readiness probe |
| `springdoc-openapi-starter-webmvc-ui` | No API documentation for a public API |
| `spring-boot-configuration-processor` | No typed `@ConfigurationProperties` for `jwt.secret` / `jwt.expiration` |
| `testcontainers:mysql` | No way to integration-test against real MySQL |
| `maven-checkstyle-plugin` / `spotless` | No enforced code style |

---

## 4. Configuration audit — every property

`src/main/resources/application.properties`

| Property | Current value | Verdict | What a senior would do |
|---|---|---|---|
| `spring.application.name` | `splitsmart-backend` | ✅ Fine | — |
| `server.port` | `8080` | ✅ Fine | Keep, but allow `${PORT:8080}` |
| `spring.datasource.url` | `jdbc:mysql://localhost:3306/splitsmart` | ❌ Hardcoded host | `jdbc:mysql://${DB_HOST:localhost}:${DB_PORT:3306}/${DB_NAME:splitsmart}` |
| `spring.datasource.username` | `root` | ❌ Using DB superuser | Dedicated app user with least privilege |
| `spring.datasource.password` | `root` | 🔴 **Secret committed to git history** | `${DB_PASSWORD}` from env / secret store |
| `spring.datasource.driver-class-name` | `com.mysql.cj.jdbc.Driver` | ⚠️ Redundant | Boot infers it from the URL; harmless but noise |
| `spring.jpa.hibernate.ddl-auto` | `update` | 🔴 **Production data risk** | `validate` + Flyway migrations; `update` only in a local dev profile |
| `spring.jpa.show-sql` | `true` | ⚠️ Perf/noise | Dev profile only |
| `spring.jpa.properties.hibernate.dialect` | `MySQLDialect` | ⚠️ Redundant in Boot 3 | Boot auto-detects; remove |
| `spring.jpa.properties.hibernate.format_sql` | `true` | ⚠️ Noise | Dev profile only |
| `jwt.secret` | `your_super_secret_jwt_key_change_this_in_production_environment` | 🔴 **Committed placeholder secret** | `${JWT_SECRET}`, ≥256-bit random, rotated per environment |
| `jwt.expiration` | `86400000` (24 h) | ⚠️ Long-lived token, no refresh strategy | Short access token + refresh token |
| `logging.level.root` | `INFO` | ✅ Fine | — |
| `logging.level.com.splitsmart` | `DEBUG` | ⚠️ Chatty in prod | Dev profile only |

**Missing entirely:** `spring.jpa.open-in-view=false` (Boot warned about it at startup — see Appendix B),
profiles (`application-dev.properties` / `application-prod.properties`), HikariCP pool sizing,
`server.error.include-message`, graceful shutdown, request timeouts, CORS settings.

---

## 5. Data model — what actually exists

Verified DDL, as Hibernate generated it at boot:

```sql
create table users (
    id bigint not null auto_increment,
    email varchar(255),
    name varchar(255),
    password_hash varchar(255),
    primary key (id)
) engine=InnoDB;

create table expenses (
    id bigint not null auto_increment,
    amount decimal(38,2),
    created_at datetime(6),
    description varchar(255),
    group_id bigint,
    paid_by_id bigint,
    primary key (id)
) engine=InnoDB;

create table settlements (
    id bigint not null auto_increment,
    amount decimal(38,2),
    expense_id bigint,
    payer_id bigint,
    recipient_id bigint,
    settled_at datetime(6),
    primary key (id)
) engine=InnoDB;

alter table users add constraint UK_6dotkott2kjsp8vw4d0m25fb7 unique (email);
```

### 5.1 Field-by-field problems

| Entity.field | Problem | Fix |
|---|---|---|
| `User.email` | Unique, but **nullable** — MySQL allows many `NULL` emails | `@Column(nullable = false, unique = true)` |
| `User.name` | Nullable | `@NotBlank` + `nullable = false` |
| `User.passwordHash` | **No hashing code exists** anywhere in the repo | BCrypt via `PasswordEncoder`; rename column to `password_hash` is already correct |
| `User` | **No `UserRepository`** — you cannot look a user up by email, so login is impossible | Add `UserRepository extends JpaRepository<User, Long>` with `findByEmail` |
| `Expense.groupId` | Raw `Long`; **there is no `Group` entity and no `groups` table** | Add `Group` + `Membership` entities, `@ManyToOne` relations |
| `Expense.paidById` | Raw `Long`, no FK, no relation to `User` | `@ManyToOne User paidBy` with `@JoinColumn(nullable = false)` |
| `Expense.amount` | `decimal(38,2)` (Hibernate default) | `@Column(precision = 12, scale = 2)` — money in `BigDecimal` is right, precision is not |
| `Expense.description` | Nullable, unbounded `varchar(255)` | Validate `@Size(max = 255)` |
| `Expense` | **No split/share table** — an expense has no per-member shares, so "splitting" cannot be computed | Add `ExpenseShare(userId, expenseId, amount)` or a `splitType` + shares |
| `Expense` | No `category`, no `currency`, no `@Version`, no `updatedAt` | Add as the product needs |
| `Settlement.expenseId` | Raw `Long`, no FK | `@ManyToOne Expense` |
| `Settlement.payerId` / `recipientId` | Raw `Long`, no FKs | `@ManyToOne User` ×2 |
| All entities | No indexes on `group_id`, `paid_by_id`, `payer_id`, `recipient_id` → every list query is a full scan | Add `@Index` on the FK/search columns |
| All entities | No `@Version` → concurrent edits silently overwrite | Add optimistic locking |
| All entities | `@Data` on a JPA entity generates `equals`/`hashCode` over **all** fields including `id` | Use `@Getter @Setter`, or `equals` on `id` only |
| All entities | No `@JsonIgnore` on `passwordHash` | Returning `User` directly would leak password hashes — use DTOs |

### 5.2 Schema churn — real evidence

On **every** startup the log shows:

```
alter table users drop index UK_6dotkott2kjsp8vw4d0m25fb7
alter table users add constraint UK_6dotkott2kjsp8vw4d0m25fb7 unique (email)
```

Hibernate is dropping and recreating the unique index on each boot because of `ddl-auto=update`.
That is a live demonstration of why schema must move to versioned migrations.

---

## 6. Runtime architecture — as it actually behaves today

```
HTTP request
   ↓
Tomcat (8080)
   ↓
Spring Security filter chain  ←── no SecurityConfig, so Boot's defaults apply
   ↓
   ├─ unknown path / any REST call → 401 Unauthorized (HTTP Basic challenge)
   └─ /login                       → 200, generated "Please sign in" form
   ↓
DispatcherServlet → no @RestController exists → nothing to route to
```

Verified responses:

```
GET /        -> 401   (WWW-Authenticate: Basic, Set-Cookie: JSESSIONID)
GET /login   -> 200   <title>Please sign in</title>
```

There is **no controller layer, no service layer, no DTO layer, no exception handling** — the
request path terminates in Spring Security. The app is currently a secured, empty shell.

---

## 7. API surface — exists vs. implied

### 7.1 Implemented endpoints

**None.** Zero `@RestController` / `@RequestMapping` classes exist in the repository.

### 7.2 Endpoints the repository methods imply

| Repository method | Implied endpoint |
|---|---|
| `ExpenseRepository.findByGroupId(Long)` | `GET /api/groups/{groupId}/expenses` |
| `ExpenseRepository.findByPaidById(Long)` | `GET /api/users/{userId}/expenses` |
| `SettlementRepository.findByExpenseId(Long)` | `GET /api/expenses/{expenseId}/settlements` |
| `SettlementRepository.findByPayerId(Long)` | `GET /api/users/{userId}/settlements?role=payer` |
| `SettlementRepository.findByRecipientId(Long)` | `GET /api/users/{userId}/settlements?role=recipient` |

### 7.3 Endpoints the product needs but nothing implies yet

`POST /api/auth/register`, `POST /api/auth/login`, `GET /api/users/me`,
`POST /api/groups`, `GET /api/groups`, `POST /api/groups/{id}/members`,
`POST /api/groups/{id}/expenses`, `PUT /api/expenses/{id}`, `DELETE /api/expenses/{id}`,
`GET /api/groups/{id}/balances` (**the core feature — net balances per member**),
`POST /api/groups/{id}/settle` (minimal "who pays whom" plan),
`POST /api/settlements/{id}/confirm`.

**Critically missing repositories:** `UserRepository`, `GroupRepository`, `MembershipRepository`,
`ExpenseShareRepository`. Without `UserRepository` there is no possible login flow.

---

## 8. Security review

| Finding | Severity | Detail |
|---|---|---|
| No `SecurityConfig` | 🔴 High | Boot defaults: HTTP Basic + form login + CSRF on, generated password printed to logs. Unusable for a JWT REST API and unsafe to expose |
| JWT never implemented | 🔴 High | `jjwt` is on the classpath, `jwt.*` properties are set, but there is no `JwtService`, no filter, no `UserDetailsService` — the token strategy exists only on paper |
| DB password in git | 🔴 High | `spring.datasource.password=root` is committed; must be treated as leaked |
| JWT secret in git | 🔴 High | Placeholder string committed; anyone can forge tokens once auth is wired |
| No password hashing code | 🔴 High | `passwordHash` field exists but nothing hashes anything |
| `ddl-auto=update` | 🟠 Medium | Schema changes can silently drop/alter production columns |
| No CORS config | 🟠 Medium | A browser frontend on another origin cannot call the API |
| No input validation | 🟠 Medium | `spring-boot-starter-validation` absent; malformed data reaches the DB |
| No rate limiting / lockout | 🟡 Low | Brute-force friendly |
| No audit trail | 🟡 Low | No `@CreatedDate`/`@LastModifiedDate`, no who-changed-what |
| `passwordHash` exposed by entity serialization | 🟠 Medium | No `@JsonIgnore`, no DTO boundary |

---

## 9. Test coverage

`src/test/` does not exist. **0 tests, 0% coverage.** No unit tests for split/balance math,
no `@WebMvcTest` slice tests, no Testcontainers integration tests, no contract tests.

For a money-handling service this is the single largest risk after security.

---

## 10. Risks a reviewer would block a release on

1. **No endpoint exists** — the service does nothing but 401.
2. **Credentials and JWT secret committed** to `application.properties` and therefore to git history.
3. **`ddl-auto=update`** on a financial dataset — no migrations, no rollback path.
4. **No `UserRepository`** — authentication is structurally impossible today.
5. **No share/split model** — the product's core calculation has no data to compute from.
6. **Money precision unconstrained** — `decimal(38,2)` by accident, not by design.
7. **No foreign keys** — orphan expenses and settlements are trivially possible.
8. **Zero tests** on money math.
9. **No health endpoint** — nothing can verify the service is alive.
10. **No CI** — nothing prevents a broken build from merging (this session's `pom.xml` was itself
    truncated and unrecoverable by the build for several commits).

---

## 11. Build plan — phased, with the files each phase creates

Estimates assume one senior backend engineer, including review and tests.

### Phase 0 — Make it build and boot ✅ *done this session*
`pom.xml`, `SplitSmartApplication.java`, `Expense.java`, `Settlement.java`, `.gitignore`.
**Effort: 0.5 d (spent).**

### Phase 1 — Configuration hygiene (0.5 d)
- `application.properties` → env placeholders only (`${DB_HOST}`, `${DB_PASSWORD}`, `${JWT_SECRET}`).
- `application-dev.properties` — `ddl-auto=update`, `show-sql=true`, `DEBUG`.
- `application-prod.properties` — `ddl-auto=validate`, `open-in-view=false`, `INFO`.
- `.env.example` (names only, no values), extend `.gitignore` (`.env`, `.idea/`, `*.log`).
- Add `spring.jpa.open-in-view=false`.

### Phase 2 — Domain model & repositories (2 d)
- `models/Group.java`, `models/Membership.java`, `models/ExpenseShare.java`
  (+ `SplitType` enum in `models/enums/`).
- Relations: `Expense.paidBy → User`, `Expense.group → Group`, `Settlement.expense → Expense`,
  `Settlement.payer/recipient → User`; `@JoinColumn(nullable = false)`, `@Index` on every FK.
- Money: `@Column(precision = 12, scale = 2)`; `@Version`; `@CreatedDate`/`@LastModifiedDate` via
  `config/JpaAuditingConfig.java`.
- New repositories: `UserRepository` (`findByEmail`, `existsByEmail`), `GroupRepository`,
  `MembershipRepository`, `ExpenseShareRepository`.
- Add aggregate queries: `sumAmountByGroupAndPayer`, `findBalancesByGroup`.

### Phase 3 — DTO, validation, error handling (1.5 d)
- `dto/` request+response records: `RegisterRequest`, `LoginRequest`, `AuthResponse`,
  `GroupRequest/Response`, `ExpenseRequest/Response`, `SettlementRequest/Response`, `BalanceResponse`.
- `mappers/` entity↔DTO (`ExpenseMapper`, `UserMapper`) — keeps `passwordHash` out of responses.
- `exceptions/` `ResourceNotFoundException`, `BusinessRuleException`, `GlobalExceptionHandler`
  (`@RestControllerAdvice` → RFC-7807 `ProblemDetail`).
- Add `spring-boot-starter-validation`; annotate DTOs with `@NotBlank`, `@Email`, `@Positive`,
  `@Size`.

### Phase 4 — Service layer & the actual split math (3 d)
- `services/UserService`, `GroupService`, `ExpenseService`, `SettlementService`.
- **`services/BalanceService`** — the heart of the product: net balance per member per group,
  `BigDecimal` everywhere, `HALF_UP` rounding, remainder allocation so shares sum exactly to the
  expense amount, and a minimal "who pays whom" settle-up plan (greedy creditor/debtor matching).
- `@Transactional` on all write paths.

### Phase 5 — Security & auth (2 d)
- `security/SecurityConfig` — stateless session, CSRF off for the JSON API, `BCryptPasswordEncoder`,
  permit `/api/auth/**` + `/actuator/health`, authenticate everything else.
- `security/JwtService`, `security/JwtAuthenticationFilter`, `security/UserDetailsServiceImpl`.
- `controllers/AuthController` — `POST /api/auth/register`, `POST /api/auth/login`.
- Bind `jwt.secret`/`jwt.expiration` through `config/JwtProperties` (`@ConfigurationProperties`).
- CORS: allow only the configured frontend origin.

### Phase 6 — REST controllers (2 d)
- `controllers/UserController`, `GroupController`, `ExpenseController`, `SettlementController`,
  `BalanceController` — thin: validate → service → DTO.
- Consistent pagination on all list endpoints (`Pageable`, `Page<T>`).

### Phase 7 — Versioned migrations (1 d)
- `resources/db/migration/V1__init.sql` … `V4__add_expense_shares.sql`, add `flyway-core`,
  switch prod to `ddl-auto=validate`.

### Phase 8 — Tests (3 d)
- `services/BalanceServiceTest` — rounding, remainder distribution, settle-up minimality.
- `controllers/ExpenseControllerTest` (`@WebMvcTest` + `@WithMockUser`) — validation & status codes.
- `ExpenseRepositoryIT` (`@DataJpaTest` + Testcontainers MySQL) — real SQL.
- `AuthIT` — register → login → call a protected endpoint with the token.

### Phase 9 — Ops, docs, CI (1.5 d)
- `spring-boot-starter-actuator` + `management.endpoints.web.exposure.include=health,info`.
- Multi-stage `Dockerfile` (Maven build → `eclipse-temurin:17-jre`).
- `docker-compose.yml` (app + MySQL + healthchecks).
- `.github/workflows/ci.yml` — `mvn -B verify` on every PR.
- `springdoc-openapi` → Swagger UI at `/swagger-ui.html`.
- Rewrite `README.md`: prerequisites, env vars, run, test, API overview.

**Total remaining: ≈ 16.5 engineer-days (~3.5 weeks)** to a deployable v1.

---

## 12. Definition of Done for v1

- [ ] `mvn -B verify` green with ≥70% coverage on service layer
- [ ] No secret in any tracked file; all config via env
- [ ] Flyway migrations own the schema; `ddl-auto=validate`
- [ ] Every endpoint authenticated by JWT; `passwordHash` never serialized
- [ ] Balance math covered by tests, shares sum exactly to the expense total
- [ ] `/actuator/health` returns UP and is used by the container healthcheck
- [ ] README lets a new developer run the stack in one command

---

## 13. Fixes applied in this session

The project could not be built or started at all. Four blockers, all fixed:

| # | Blocker | Symptom | Fix |
|---|---|---|---|
| 1 | `pom.xml` truncated — no closing `</project>` | `Non-readable POM ... expected end tag </project>` | Restored the closing tag |
| 2 | Wrong MySQL driver coordinates `com.mysql:mysql-connector-java` | `Could not find artifact ... in central` | Changed to `com.mysql:mysql-connector-j:8.0.33` |
| 3 | `Expense` / `Settlement` entities referenced by repositories but absent | `cannot find symbol: class Expense` (10 compile errors) | Added both entities with the fields the queries require |
| 4 | No `@SpringBootApplication` class | Jar would have no entry point | Added `SplitSmartApplication` |

Also added `.gitignore` (`target/`) so build output cannot be committed.

---

## Appendix A — verified build & boot output

```
[INFO] Building jar: /workspace/target/splitsmart-backend-1.0.0.jar
[INFO] Replacing main artifact ... with repackaged archive, adding nested dependencies
[INFO] BUILD SUCCESS

Hibernate: create table expenses (...), settlements (...), users (...)
WARN  JpaBaseConfiguration$JpaWebConfiguration : spring.jpa.open-in-view is enabled by default
WARN  UserDetailsServiceAutoConfiguration : Using generated security password: 029f834d-...
INFO  TomcatWebServer : Tomcat started on port(s): 8080 (http) with context path ''
INFO  SplitSmartApplication : Started SplitSmartApplication in 3.665 seconds
```

## Appendix B — verified HTTP behaviour

```
GET /        -> 401   WWW-Authenticate: Basic realm="Realm"
GET /login   -> 200   <title>Please sign in</title>
tables       -> expenses, settlements, users
```

## Appendix C — how to run it locally

```bash
# 1. Database (matches application.properties)
docker run -d --name splitsmart-mysql \
  -e MYSQL_ROOT_PASSWORD=root -e MYSQL_DATABASE=splitsmart \
  -p 3306:3306 mysql:8

# 2. Build
docker run --rm -v "$PWD":/workspace -w /workspace \
  maven:3.9-eclipse-temurin-17 mvn -B package

# 3. Run
docker run -d --name splitsmart-app --network host \
  -v "$PWD":/workspace -w /workspace \
  eclipse-temurin:17-jre java -jar target/splitsmart-backend-1.0.0.jar

# 4. Inspect
docker logs -f splitsmart-app
curl -i http://localhost:8080/
```
