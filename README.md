# REST Assured Java API Automation Framework

A portfolio-oriented, production-inspired API test automation framework built with **REST Assured**, **TestNG**, and **Allure**, targeting the public [JSONPlaceholder](https://jsonplaceholder.typicode.com/) REST API.

This is the third framework in a three-part QA automation portfolio:

1. Selenium Java Automation Framework — classic UI automation
2. Playwright Java Automation Framework — modern UI automation
3. **REST Assured Java API Automation Framework** (this repository) — API automation

---

## 1. Project Overview

This framework demonstrates how to structure a maintainable, interview-explainable API test suite: a layered architecture (test → API client → request spec → REST Assured → HTTP), typed request/response models, data-driven and negative testing, Allure reporting with failure diagnostics, and CI/Docker execution — all without pulling in frameworks the project doesn't need (no Spring Boot, no database, no UI driver).

It is a **learning and interview artifact**, not a claim of production experience. Every architectural choice below is one I can defend and explain in an interview, not boilerplate copied from a UI framework.

---

## 2. Target API

**[JSONPlaceholder](https://jsonplaceholder.typicode.com/)** — a free fake REST API for testing, backed by [json-server](https://github.com/typicode/json-server). It exposes six resources (`/users`, `/posts`, `/comments`, `/albums`, `/photos`, `/todos`) and supports `GET`, `POST`, `PUT`, `PATCH`, and `DELETE`.

## 3. Why JSONPlaceholder

- It's a real, publicly reachable HTTP API with realistic resource relationships (users → posts → comments, albums → photos), so tests exercise genuine request/response cycles instead of mocked stubs.
- It requires no authentication and no test-account provisioning, so the repository is runnable by anyone, including in CI, with zero setup.
- It has known, documented quirks (see [§20](#20-known-limitations-of-the-public-test-api)) that make for good negative-testing material and an honest discussion point about testing against a system you don't control.

---

## 4. Tech Stack

| Concern | Choice |
|---|---|
| Language | Java 17 |
| HTTP / API testing | REST Assured 5.5.0 |
| Test runner | TestNG 7.10.2 |
| JSON (de)serialization | Jackson Databind 2.17 |
| Reporting | Allure 2.29 (allure-testng, allure-rest-assured) |
| Logging | SLF4J 2.0 + Logback 1.5 |
| Build | Maven |
| CI | GitHub Actions |
| Containerization | Docker (official `maven` image) |

---

## 5. Architecture

```
Test (business scenario, assertions)
  │
  ▼
API Client (UsersClient, PostsClient, ...)   — owns endpoint paths & HTTP verbs
  │
  ▼
BaseApiClient                                — shared verb helpers + logging
  │
  ▼
RequestSpecFactory                           — base URI, headers, timeouts, filters
  │
  ▼
REST Assured
  │
  ▼
JSONPlaceholder API
  │
  ▼
Response  →  assertions live back in the Test
```

Each layer has exactly one job:

- **Tests** describe a business/API scenario and hold every assertion.
- **API clients** know endpoint paths and HTTP verbs; they return an unwrapped `Response` and assert nothing.
- **`RequestSpecFactory`** centralizes everything every request needs (base URI, content type, timeouts, Allure/logging filters) in one place.
- **Models** are typed POJOs for request/response payloads.
- **Utils** hold genuinely reusable code (JSON round-tripping, test-data loading) — not a dumping ground.

This is *not* the Selenium/Playwright page-object layout. There's no "page" concept in an API framework — the closest analogue to a Page Object is the **API Client**, and the closest analogue to a UI element locator is an **endpoint path constant**.

---

## 6. Package Structure

```
src/main/java/com/samvel/restassured/
    config/
        ConfigManager.java          # env/system-property/file config resolution
    clients/
        BaseApiClient.java          # shared HTTP verb helpers, no assertions
        UsersClient.java
        PostsClient.java
        CommentsClient.java
        AlbumsClient.java
        TodosClient.java
    models/
        User.java, Address.java, Geo.java, Company.java
        Post.java
        Comment.java
        Album.java
        Todo.java
    specs/
        RequestSpecFactory.java     # single source of request configuration
    utils/
        JsonUtils.java              # manual serialize/deserialize helper
        TestDataLoader.java         # loads JSON fixtures for DataProviders

src/main/resources/
    config.properties
    logback.xml

src/test/java/com/samvel/restassured/
    base/BaseApiTest.java           # client wiring only, no assertions
    listeners/TestListener.java     # test-level logging + failure diagnostics
    tests/
        UsersTests.java
        PostsTests.java
        CommentsTests.java
        AlbumsTests.java
        TodosTests.java

src/test/resources/testdata/
    valid-user-ids.json
    valid-todo-query-params.json

.github/workflows/tests.yml
Dockerfile
docker-compose.yml
testng.xml
pom.xml
```

No `PhotosClient` was added: the brief's suggested package structure doesn't include one, and album→photo coverage is exercised through `AlbumsClient.getPhotosForAlbum()` (the nested `/albums/{id}/photos` route), which is enough to validate the relationship without a sixth client class or an unused `Photo` POJO.

---

## 7. API Client Architecture

Each client extends `BaseApiClient`, which provides `get/post/put/patch/delete` helpers over a fresh `RequestSpecification` per call, plus request-level logging. Clients own endpoint path constants and translate a method call into an HTTP call — nothing else:

```java
public class UsersClient extends BaseApiClient {
    private static final String USER_BY_ID = "/users/{id}";

    public Response getUserById(int id) {
        return get(USER_BY_ID, id);
    }
}
```

Tests call `usersClient.getUserById(1)`, never `get("/users/1")`. This is the single most important rule in the framework: **endpoint strings live in exactly one place per resource.** Grep `src/test` for `"/users`, `"/posts`, etc. — there are no hits.

Clients return the raw REST Assured `Response`. They never call `.then().statusCode(...)` or any assertion — that decision belongs to the test, which knows what "correct" means for its specific scenario (a 404 is correct for one test and a failure for another).

---

## 8. Request Specification Architecture

`RequestSpecFactory.defaultSpec()` builds one `RequestSpecification` with:

- base URI (from `ConfigManager`, never hardcoded)
- `Content-Type: application/json` / `Accept: application/json`
- connection/socket timeouts
- the `AllureRestAssured` filter (attaches every request/response to the Allure report)
- request/response logging filters

Because a spec built via `RequestSpecBuilder` isn't fully usable standalone in REST Assured (it must be applied through `given().spec(...)` — see [§ Debugging note](#a-debugging-note-worth-mentioning-in-an-interview) below), `BaseApiClient.spec()` returns `RestAssured.given().spec(RequestSpecFactory.defaultSpec())`. If this project ever needed authentication against a real API, there is exactly one line to change — an `.addHeader("Authorization", ...)` in `RequestSpecFactory.defaultSpec()` — with zero changes to any client or test.

---

## 9. Models

POJOs exist for every JSON payload the tests actually assert on or construct: `User` (with nested `Address`/`Geo`/`Company`), `Post`, `Comment`, `Album`, `Todo`. Jackson does the (de)serialization; `@JsonIgnoreProperties(ignoreUnknown = true)` keeps models resilient to fields the API might add later.

`Post` is also reused as a partial PATCH body: `@JsonInclude(NON_NULL)` means only the fields you actually set get serialized, so `new Post(){{ setTitle("x"); }}` sends `{"title":"x"}`, not `{"title":"x","userId":null,"body":null}`.

No POJO was created for `Photo`: the one test that touches photos (`AlbumsTests.getPhotosForAlbum_allBelongToParentAlbum`) only asserts on `albumId` and `url` via JSONPath, so a dedicated model would add a file without adding value.

---

## 10. Test Scenarios

37 tests across 5 classes. Every test asserts on real behavior, not just a status code — see [§17](#17-example-api-flow) for one flow in detail.

**UsersTests** (6 methods, 10 executions — `getUserById_validId_returnsMatchingUser` is data-driven over `[1, 3, 5, 10]`) — full collection shape, valid ID lookup, non-existent numeric ID → 404, non-numeric ID → 404, username filter match, username filter no-match, create user. `UsersClient` also exposes `updateUser`/`deleteUser` to match the brief's requested interface, but their write-path semantics (PUT vs PATCH, negative-ID edge cases) are deliberately tested once and thoroughly on `PostsTests` rather than duplicated per resource — five near-identical "PUT replaces a resource" tests would add line count, not coverage.

**PostsTests** (12) — full collection count, valid/invalid ID lookup, filter by `userId` (relationship assertion: every returned post has the requested `userId`), filter by non-existent `userId`, full create→deserialize→assert round trip, `PUT` full replace, `PATCH` partial update (asserts untouched fields survive), `DELETE`, `DELETE` on a non-existent ID (200, documented quirk), `PUT` on a non-existent ID (500, documented quirk), post→comments relationship.

**CommentsTests** (4) — full collection count, filter by `postId`, cross-check that the query-param route and the nested `/posts/{id}/comments` route return identical data, filter by non-existent `postId`.

**AlbumsTests** (5) — full collection count, valid/invalid ID lookup, filter by `userId`, album→photos relationship.

**TodosTests** (4 methods, 6 executions — the `userId`+`completed` filter test is data-driven over 3 cases) — full collection count, structure validation, combined filter, filter by `userId`.

Total: **37 test executions** (`5 + 4 + 12 + 6 + 10`), all passing against the live API as of the last verified run.

---

## 11. Configuration

`ConfigManager` resolves every key with this precedence:

1. JVM system property — `-DbaseUrl=https://...`
2. Environment variable — `BASE_URL=https://...` (camelCase keys are converted to `UPPER_SNAKE_CASE`)
3. `src/main/resources/config.properties` — the checked-in default

No secrets live in `config.properties`; if this framework ever tested an authenticated API, a token would be read the same way (`ConfigManager.get("apiToken")`), sourced from an environment variable or CI secret, never committed.

---

## 12. How to Run Locally

Prerequisites: JDK 17+, Maven 3.9+.

```bash
mvn clean test
```

Override the target base URL without touching code:

```bash
mvn clean test -DbaseUrl=https://jsonplaceholder.typicode.com
```

## 13. Maven Commands

| Command | Purpose |
|---|---|
| `mvn clean test` | Compile and run the full suite |
| `mvn clean compile` | Compile main sources only |
| `mvn clean test-compile` | Compile main + test sources |
| `mvn allure:report` | Generate the static Allure HTML report into `target/site/allure-maven-plugin` |
| `mvn allure:serve` | Generate and open the Allure report in a browser |

## 14. Allure Reporting

Every test carries `@Epic("JSONPlaceholder API")`, `@Feature`, `@Story`, `@Severity`, and a `@Description` where the scenario isn't self-evident from its name — not on every line, only where it adds signal. Every HTTP call is attached to the report automatically via the `AllureRestAssured` filter wired into `RequestSpecFactory`, so each test's report shows the literal request and response.

Generate results with `mvn clean test` (they land in `target/allure-results`), then view them with:

```bash
mvn allure:serve
```

## 15. Docker

The container is deliberately minimal: `maven:3.9.9-eclipse-temurin-17` as the base image, source copied in, `mvn -B clean test` as the entrypoint. No browser binaries, no Selenium/Playwright — this is an API suite, so it needs a JDK and Maven and nothing else.

```bash
docker build -t rest-assured-java-api-framework .
docker run --rm rest-assured-java-api-framework
```

**Verified**: both commands were run during development of this repository — the image builds and the container runs all 37 tests to a green `BUILD SUCCESS`, identical to the local `mvn clean test` result. `docker-compose.yml` wraps the same image with volume mounts for `target/allure-results`, `target/surefire-reports`, and `logs/` so reports survive the container's lifetime, plus a `BASE_URL` environment variable as an example override point — there's only one service because the system under test is an external API, not something this repo needs to stand up itself.

## 16. GitHub Actions

`.github/workflows/tests.yml` runs on push to `main`, on PRs to `main`, and on manual `workflow_dispatch`. It sets up JDK 17 with Maven dependency caching, runs `mvn -B clean test` (no `|| true` — a real failure fails the build), and uploads Surefire reports, Allure results, and logs as build artifacts on every run (`if: always()`), so a failure is diagnosable from the Actions UI without re-running anything. A 20-minute job timeout caps runaway CI time if the external API is ever unreachable.

**Not verified**: this workflow has not been run in an actual GitHub Actions environment (the repository has not been pushed to GitHub as part of this exercise). It has been reviewed for correctness against the local Maven/JDK behavior that *was* verified.

## 17. Example API Flow

The clearest end-to-end example of serialize → send → deserialize → assert is `PostsTests.createPost_returnsCreatedPostWithGeneratedId`:

```java
Post newPost = new Post(1, "Portfolio framework test post", "Body created by REST Assured framework test.");

Response response = postsClient.createPost(newPost);   // Post -> JSON, sent as request body

response.then().statusCode(201);

Post created = response.as(Post.class);                // JSON response -> Post
assertEquals(created.getUserId(), newPost.getUserId());
assertEquals(created.getTitle(), newPost.getTitle());
assertEquals(created.getBody(), newPost.getBody());
assertNotNull(created.getId());                          // server-generated id (101)
```

Jackson serializes the `Post` object to a JSON request body under the hood when REST Assured calls `.body(post)`; the response is deserialized back into a `Post` via `.as(Post.class)`. Both directions are exercised in one test, and the assertions live in the test — not in `PostsClient`.

## 18. Positive/Negative Testing Strategy

Every negative test in this suite reflects **verified, reproducible behavior** — curl was used against the live API before writing each assertion. No error behavior was assumed. Concretely:

| Scenario | Verified behavior |
|---|---|
| `GET` a non-existent numeric ID | `404` |
| `GET` a non-numeric ID (`/users/abc`) | `404` |
| `GET` a collection filtered by a non-existent relationship (`?userId=999999`) | `200` with `[]`, not `404` |
| `DELETE` a non-existent ID | `200` (fake success — see §20) |
| `PUT` a non-existent ID | `500` (json-server bug — see §20) |
| `PATCH` a non-existent ID | `200` (fake success) |

## 19. Serialization/Deserialization Explanation

**Serialization** is the `Post`/`User` Java object → JSON text conversion REST Assured performs (via Jackson) when a POJO is passed to `.body(...)` in a `POST`/`PUT`/`PATCH` call. **Deserialization** is the reverse: JSON response text → typed Java object, done here via `response.as(Post.class)` (or, for one-off cases outside a REST Assured chain, `JsonUtils.fromJson(...)`). The create-post flow in [§17](#17-example-api-flow) demonstrates both directions in a single test.

## 20. Known Limitations of the Public Test API

JSONPlaceholder is a fake/mock API (`json-server` under the hood) — it does **not** persist writes. These behaviors were verified directly against the live API during development, not assumed:

- **Writes don't persist.** `POST`, `PUT`, `PATCH`, and `DELETE` all return a plausible success response, but the underlying dataset never actually changes. A `POST /posts` always returns `id: 101` no matter how many times you call it; a follow-up `GET /posts/101` will 404. No test in this suite assumes otherwise.
- **`DELETE` on a non-existent ID still returns `200`**, not `404` — the fake server can't tell "deleted" from "never existed" because it isn't really deleting anything.
- **`PUT` on a non-existent ID returns `500`**, not `404` — this is a genuine bug in the underlying `json-server` (`TypeError: Cannot read properties of undefined (reading 'id')`), reproduced twice during development. It's asserted on directly in `PostsTests.updatePost_nonExistingId_returns500`, documented as a quirk rather than silently worked around.
- **Query-parameter filters that match nothing return `200` with `[]`**, not `404` — this is standard, sensible REST behavior, just worth stating explicitly since it differs from the path-based 404 behavior.

## 21. Future Improvements

- Add contract/schema validation (e.g. `rest-assured` JSON Schema matcher) once schemas are defined for each resource.
- Add a `docker-compose` profile that also spins up the Allure report server for local viewing.
- Add mutation-style chained scenarios (create → read-back within the same test) — not included here because JSONPlaceholder's non-persistence (§20) would make such a test misleading rather than illustrative.
- If retried against a real, stateful API, add idempotency-aware retry-on-network-error logic (not retry-on-assertion-failure, which would hide bugs).

## 22. Interview Talking Points

- The layered architecture (Test → Client → Spec → REST Assured) mirrors how you'd structure a real API test framework at scale: it isolates "what changed" (an endpoint URL, a header) from "what broke" (a business assertion).
- The `PUT`-on-missing-ID → `500` discovery is a good live example of *verifying instead of assuming* API behavior before writing a test around it — and of treating a dependency's bug as a documented, asserted-on fact rather than noise.
- The config precedence chain (system property → env var → file) is the same pattern used to keep secrets out of source control in real projects, demonstrated here even though JSONPlaceholder needs no auth.

---

### A debugging note worth mentioning in an interview

While building this framework, every single test initially failed with a Groovy `NullPointerException: Cannot get property 'assertionClosure' on null object` deep inside REST Assured's internals. The root cause: a `RequestSpecification` built via `RequestSpecBuilder().build()` is not fully initialized for standalone use — REST Assured expects it to be applied through `RestAssured.given().spec(...)`, not have HTTP verb methods (`.get()`, `.post()`, ...) called on it directly. `BaseApiClient.spec()` was fixed accordingly. This is exactly the kind of framework-level bug that's easy to miss and worth being able to explain: it wasn't a test bug, it was a request-spec wiring bug, caught immediately by running the full suite rather than trusting compilation alone.
