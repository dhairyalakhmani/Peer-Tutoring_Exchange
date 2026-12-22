# Peer Tutoring Exchange (Spring Boot / Lab 02)

A directory of tutors and their tutoring offers. Each listing describes what a tutor will teach and the
intended learner level.

The application has two persisted modules, **TutorProfile** and **TutoringOffer**. Each module has a REST
controller, a service, and a Spring Data JPA repository, and exposes a DTO-based API.

- Base package: `edu.sst.peertutoringexchange`
- Entry point: `edu.sst.peertutoringexchange.PeerTutoringExchangeApplication`
- Stack: Java 21, Spring Boot 4.2.1 (Web MVC, Data JPA, Validation), PostgreSQL, Maven (wrapper included)

Out of scope for this lab: bookable slots, booking requests, confirmations, session history,
authentication, pagination, and a global error handler.

---

## Project structure

```
src/main/java/edu/sst/peertutoringexchange
├── PeerTutoringExchangeApplication.java
├── controller
│   ├── TutorProfileController.java      /api/profiles
│   └── TutoringOfferController.java     /api/listings
├── dto
│   ├── TutorProfileCreateRequest.java   TutoringOfferCreateRequest.java
│   ├── TutorProfileReplaceRequest.java  TutoringOfferReplaceRequest.java
│   ├── TutorProfilePatchRequest.java    TutoringOfferPatchRequest.java
│   └── TutorProfileResponse.java        TutoringOfferResponse.java
├── entity
│   ├── TutorProfile.java
│   └── TutoringOffer.java
├── repository
│   ├── TutorProfileRepository.java
│   └── TutoringOfferRepository.java
└── service
    ├── TutorProfileService.java
    └── TutoringOfferService.java
src/main/resources/application.properties
peer-tutoring-exchange.postman_collection.json
```

---

## Setup and database

### Prerequisites

- JDK 21
- PostgreSQL (tested with PostgreSQL 19) running on `localhost:5432`
- Maven is **not** required: the Maven wrapper (`mvnw` / `mvnw.cmd`) is included

### 1. Create the database

```powershell
& "C:\Program Files\PostgreSQL\19\bin\createdb.exe" -U postgres -h localhost peer_tutoring_exchange
```

(On macOS/Linux: `createdb -U postgres -h localhost peer_tutoring_exchange`.)

Hibernate creates the tables on first start (`spring.jpa.hibernate.ddl-auto=update`). Existing tables and
rows are kept, so records survive an application restart.

### 2. Database connection settings

`src/main/resources/application.properties` reads the connection from environment variables, with defaults:

| Property | Environment variable | Default |
|---|---|---|
| `spring.datasource.url` | `DB_URL` | `jdbc:postgresql://localhost:5432/peer_tutoring_exchange` |
| `spring.datasource.username` | `DB_USERNAME` | `postgres` |
| `spring.datasource.password` | `DB_PASSWORD` | `postgres` |

The real password is never committed; set `DB_PASSWORD` for your own PostgreSQL user.

### 3. Run the application

**IntelliJ IDEA**

1. Open the project folder (it is imported as a Maven project).
2. Run `PeerTutoringExchangeApplication` once to create a run configuration.
3. **Run → Edit Configurations… → Environment variables**:
   `DB_USERNAME=postgres;DB_PASSWORD=<your password>`
4. Run it again. The log shows `Started PeerTutoringExchangeApplication`.

If the Maven import fails with `No implementation for ArtifactHandlerManager was bound`, set
**Settings → Build, Execution, Deployment → Build Tools → Maven → Maven home path** to
**Bundled (Maven 3)** and reload the Maven project.

**Command line (PowerShell)**

```powershell
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="<your password>"
.\mvnw spring-boot:run
```

**Command line (macOS/Linux)**

```bash
DB_USERNAME=postgres DB_PASSWORD='<your password>' ./mvnw spring-boot:run
```

The API is served at `http://localhost:8080`.

---

## Data model

### TutorProfile (`tutor_profiles`)

| Field | Java type | Notes |
|---|---|---|
| `id` | `Long` | Generated (`IDENTITY`) |
| `name` | `String` | Tutor name, required |
| `email` | `String` | Contact email, required, **unique** (DB constraint + case-insensitive check in the service) |
| `bio` | `String` | Bio, required, up to 2000 characters |
| `tags` | `Set<String>` | Subject tags, `@ElementCollection` in table `tutor_profile_tags` |

### TutoringOffer (`tutoring_offers`)

| Field | Java type | Notes |
|---|---|---|
| `id` | `Long` | Generated (`IDENTITY`) |
| `title` | `String` | Offer title, required |
| `description` | `String` | Description of the topic and learner level, required, up to 2000 characters |
| `tags` | `Set<String>` | Topic tags, `@ElementCollection` in table `tutoring_offer_tags` |
| `owner` | `TutorProfile` | `@ManyToOne(optional = false)`, foreign key column `tutor_id` |

A profile can own multiple listings, and every listing must refer to an existing profile. The relationship is
persisted through JPA as a required many-to-one foreign key (`tutoring_offers.tutor_id → tutor_profiles.id`).
The relationship field is named `owner`, so the derived repository method `findByOwner_Id` works without an
explicit query. The API exposes the tutor ID as `ownerId`.

### Repositories

Both extend `JpaRepository<Entity, Long>` and reuse the inherited `save`, `findById`, and `findAll`.

| Repository | Method | Query |
|---|---|---|
| `TutorProfileRepository` | `findByEmailIgnoreCase(String email)` | Derived query; checks whether a contact email is taken |
| `TutorProfileRepository` | `findDistinctByTag(String tag)` | `select distinct p from TutorProfile p join p.tags t where lower(t) = lower(:tag)` |
| `TutoringOfferRepository` | `findDistinctByTag(String tag)` | `select distinct o from TutoringOffer o join o.tags t where lower(t) = lower(:tag)` |
| `TutoringOfferRepository` | `findByOwner_Id(Long ownerId)` | Derived query through the `owner` relationship |

Tag search uses a bound parameter (`:tag`), matches the **complete** tag ignoring case (`JaVa` matches `java`,
`jav` does not), and returns each record once (`distinct`). For owner lookups the service first checks that
the profile exists (404 if not) and only then calls `findByOwner_Id`.

---

## Endpoints

### TutorProfileController: `/api/profiles`

| HTTP | Path | Java method | Success |
|---|---|---|---|
| POST | `/api/profiles` | `create` | 201 |
| GET | `/api/profiles` | `findAll` | 200 |
| GET | `/api/profiles/{id}` | `findById` | 200 |
| PUT | `/api/profiles/{id}` | `replace` | 200 |
| PATCH | `/api/profiles/{id}` | `patch` | 200 |
| GET | `/api/profiles/search?tag={tag}` | `searchByTag` | 200 |

### TutoringOfferController: `/api/listings`

| HTTP | Path | Java method | Success |
|---|---|---|---|
| POST | `/api/listings` | `create` | 201 |
| GET | `/api/listings` | `findAll` | 200 |
| GET | `/api/listings/{id}` | `findById` | 200 |
| PUT | `/api/listings/{id}` | `replace` | 200 |
| PATCH | `/api/listings/{id}` | `patch` | 200 |
| GET | `/api/listings/search?tag={tag}` | `searchByTag` | 200 |
| GET | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | 200 |

### Status codes

| Status | When |
|---|---|
| 201 Created | Successful `create` |
| 200 OK | Successful reads and updates; a search or list with no matches returns `[]` |
| 400 Bad Request | Invalid input: failed bean validation, blank or missing `tag`, malformed JSON, non-numeric ID |
| 404 Not Found | Missing profile or listing, or an `ownerId` that does not refer to an existing profile |
| 409 Conflict | Contact email already used by another profile (case-insensitive) |

There is no global error handler (out of scope). Services throw Spring's `ResponseStatusException` with the
status above, and validation and parsing errors use Spring Boot's default 400 handling. Error bodies are
Spring Boot's default error JSON (`timestamp`, `status`, `error`, `path`).

### Endpoint examples (walk-through sample)

Create Asha Rao:

```http
POST /api/profiles
Content-Type: application/json

{ "name": "Asha Rao", "email": "asha@example.test", "bio": "Teaches Java to beginners", "tags": ["java"] }
```
```http
201 Created
{ "id": 1, "name": "Asha Rao", "email": "asha@example.test", "bio": "Teaches Java to beginners", "tags": ["java"] }
```

Create "Java collections practice" under that profile:

```http
POST /api/listings
Content-Type: application/json

{ "title": "Java collections practice", "description": "Beginner exercises on lists and maps", "tags": ["collections"], "ownerId": 1 }
```
```http
201 Created
{ "id": 1, "title": "Java collections practice", "description": "Beginner exercises on lists and maps", "tags": ["collections"], "ownerId": 1 }
```

Find each record by tag:

```http
GET /api/profiles/search?tag=java
200 OK
[ { "id": 1, "name": "Asha Rao", "email": "asha@example.test", "bio": "Teaches Java to beginners", "tags": ["java"] } ]
```
```http
GET /api/listings/search?tag=collections
200 OK
[ { "id": 1, "title": "Java collections practice", "description": "Beginner exercises on lists and maps", "tags": ["collections"], "ownerId": 1 } ]
```

Retrieve the listing through its owner:

```http
GET /api/listings/by-owner/1
200 OK
[ { "id": 1, "title": "Java collections practice", "description": "Beginner exercises on lists and maps", "tags": ["collections"], "ownerId": 1 } ]
```

Replace (PUT, full editable state):

```http
PUT /api/profiles/1
Content-Type: application/json

{ "name": "Asha Rao", "email": "asha@example.test", "bio": "Teaches Java and OOP to beginners", "tags": ["java", "oop"] }
```

Patch (only supplied fields):

```http
PATCH /api/listings/1
Content-Type: application/json

{ "title": "Java collections practice (beginner)" }
```

The same requests as curl (PowerShell: use `curl.exe`):

```bash
curl -X POST http://localhost:8080/api/profiles -H "Content-Type: application/json" \
  -d '{"name":"Asha Rao","email":"asha@example.test","bio":"Teaches Java to beginners","tags":["java"]}'
curl "http://localhost:8080/api/profiles/search?tag=JaVa"
curl http://localhost:8080/api/listings/by-owner/1
```

---

## DTO decisions

DTOs live in `edu.sst.peertutoringexchange.dto` and are Java `record`s. Each resource has a separate
`CreateRequest`, `ReplaceRequest`, `PatchRequest`, and `Response`.

| DTO | Fields | Validation |
|---|---|---|
| `TutorProfileCreateRequest` | `name`, `email`, `bio`, `tags` | All required; `email` must be a valid email; at least one tag; no blank tags |
| `TutorProfileReplaceRequest` | `name`, `email`, `bio`, `tags` | Same as create (PUT supplies the full editable state) |
| `TutorProfilePatchRequest` | `name`, `email`, `bio`, `tags` | All optional; a supplied value must not be blank, `email` must be valid, `tags` must not be empty |
| `TutorProfileResponse` | `id`, `name`, `email`, `bio`, `tags` | n/a |
| `TutoringOfferCreateRequest` | `title`, `description`, `tags`, `ownerId` | All required; at least one tag; no blank tags |
| `TutoringOfferReplaceRequest` | `title`, `description`, `tags`, `ownerId` | Same as create |
| `TutoringOfferPatchRequest` | `title`, `description`, `tags`, `ownerId` | All optional; a supplied value must not be blank, `tags` must not be empty |
| `TutoringOfferResponse` | `id`, `title`, `description`, `tags`, `ownerId` | n/a |

- **No `id` in request DTOs.** IDs are generated by the database and cannot be set or changed by clients.
  `replace` and `patch` load the existing entity and modify it, so the generated ID is preserved.
- **The owner is referenced by `ownerId`**, not by a nested profile object. The service loads the profile and
  returns 404 if it does not exist (on create, replace, and a patch that supplies `ownerId`).
- **Entities never leave the service layer.** Controllers accept request DTOs for writes and return response
  DTOs; the services map between DTOs and entities.
- **Normalization:** the service trims leading and trailing spaces from text fields and tags before saving.
- **Tags are a set**, so duplicates are removed and the order in a response is not guaranteed.

### PUT vs PATCH and explicit `null`

- **PUT** (`replace`) requires the full editable state. A missing or `null` field fails validation with 400.
- **PATCH** (`patch`) changes only the fields that are supplied. A field that is **absent or explicitly `null`
  is treated the same way: it is ignored and the stored value is kept.** PATCH therefore cannot clear a field,
  which is intended, because every field is required. A supplied value must still be valid (for example
  `"name": "   "` or `"tags": []` returns 400).

---

## Verification results

All requests below were run against the running application with PostgreSQL, starting from an empty
database. Every request returned the expected status.

### Tutor profiles

| # | Request | Expected | Result |
|---|---|---|---|
| 1 | `POST /api/profiles` Asha Rao | 201 | 201, `{"id":1,"name":"Asha Rao","email":"asha@example.test","bio":"Teaches Java to beginners","tags":["java"]}` |
| 2 | `POST /api/profiles` with `ASHA@example.test` (duplicate, different case) | 409 | 409 |
| 3 | `POST /api/profiles` with blank name/bio, invalid email, empty tags | 400 | 400 |
| 4 | `GET /api/profiles` | 200 | 200, list containing Asha Rao |
| 5 | `GET /api/profiles/1` | 200 | 200, DTO fields `id`, `name`, `email`, `bio`, `tags` |
| 6 | `GET /api/profiles/999999` (missing record) | 404 | 404 |
| 7 | `GET /api/profiles/abc` (non-numeric ID) | 400 | 400 |
| 8 | `GET /api/profiles/search?tag=JaVa` (mixed case) | 200 | 200, `[Asha Rao]` |
| 9 | `GET /api/profiles/search?tag=jav` (partial tag) | 200 `[]` | 200, `[]` |
| 10 | `GET /api/profiles/search?tag=python` (no results) | 200 `[]` | 200, `[]` |
| 11 | `GET /api/profiles/search` (no `tag`) | 400 | 400 |
| 12 | `PUT /api/profiles/1` full state (new bio, tags `java`,`oop`) | 200 | 200, `{"id":1,...,"bio":"Teaches Java and OOP to beginners","tags":["oop","java"]}` |
| 13 | `PUT /api/profiles/1` with only `name` and `email` | 400 | 400 |
| 14 | `PATCH /api/profiles/1` `{"bio":"Teaches Java to beginners"}` | 200 | 200, bio changed; `name`, `email`, `tags` preserved |
| 15 | `PATCH /api/profiles/1` `{"name":null}` (explicit null) | 200 | 200, `name` still `"Asha Rao"` |
| 16 | `PATCH /api/profiles/1` `{"name":"   "}` | 400 | 400 |
| 17 | `PATCH /api/profiles/999999` | 404 | 404 |
| 18 | `POST /api/profiles` Ravi Kumar (`ravi@example.test`) | 201 | 201, `id` 2 |
| 19 | `PATCH /api/profiles/2` `{"email":"Asha@Example.test"}` | 409 | 409 |

### Tutoring offers (listings)

| # | Request | Expected | Result |
|---|---|---|---|
| 20 | `POST /api/listings` Java collections practice, `ownerId` 1 | 201 | 201, `{"id":1,"title":"Java collections practice","description":"Beginner exercises on lists and maps","tags":["collections"],"ownerId":1}` |
| 21 | `POST /api/listings` with `ownerId` 999999 (unknown owner) | 404 | 404 |
| 22 | `POST /api/listings` with blank fields, empty tags, null `ownerId` | 400 | 400 |
| 23 | `GET /api/listings` | 200 | 200, list containing the listing |
| 24 | `GET /api/listings/1` | 200 | 200, DTO fields `id`, `title`, `description`, `tags`, `ownerId` |
| 25 | `GET /api/listings/999999` (missing record) | 404 | 404 |
| 26 | `GET /api/listings/search?tag=COLLECTIONS` (mixed case) | 200 | 200, `[Java collections practice]` |
| 27 | `GET /api/listings/search?tag=python` (no results) | 200 `[]` | 200, `[]` |
| 28 | `GET /api/listings/by-owner/1` (existing owner) | 200 | 200, `[Java collections practice]` |
| 29 | `GET /api/listings/by-owner/2` (owner with no listings) | 200 `[]` | 200, `[]` |
| 30 | `GET /api/listings/by-owner/999999` (unknown owner) | 404 | 404 |
| 31 | `PUT /api/listings/1` full state (new description, tags `collections`,`java`) | 200 | 200, `id` 1 preserved, all fields replaced |
| 32 | `PATCH /api/listings/1` `{"title":"Java collections practice (beginner)"}` | 200 | 200, title changed; `description`, `tags`, `ownerId` preserved |
| 33 | `PATCH /api/listings/1` `{"description":null}` (explicit null) | 200 | 200, description unchanged |
| 34 | `PATCH /api/listings/1` `{"ownerId":999999}` | 404 | 404 |
| 35 | `PATCH /api/listings/1` `{"title":""}` | 400 | 400 |
| 36 | `POST /api/listings` with malformed JSON | 400 | 400 |

### Persistence across restart

After the requests above, the application was stopped and started again (`ddl-auto=update` keeps the tables
and rows). The same records were returned, including every PUT and PATCH change:

| Request | Result after restart |
|---|---|
| `GET /api/profiles` | 200, `[{"id":1,"name":"Asha Rao","email":"asha@example.test","bio":"Teaches Java to beginners","tags":["oop","java"]},{"id":2,"name":"Ravi Kumar","email":"ravi@example.test","bio":"Teaches Python","tags":["python"]}]` |
| `GET /api/listings` | 200, `[{"id":1,"title":"Java collections practice (beginner)","description":"Beginner exercises on lists, sets and maps","tags":["java","collections"],"ownerId":1}]` |
| `GET /api/listings/by-owner/1` | 200, `[{"id":1,"title":"Java collections practice (beginner)", ...,"ownerId":1}]` |

---

## Postman collection

`peer-tutoring-exchange.postman_collection.json` contains the 36 requests from the verification tables, in the
same order. Each request asserts the expected status code, and the create requests store the generated IDs in
the collection variables `profileId`, `profile2Id`, and `listingId`.

1. Postman → **Import** → select `peer-tutoring-exchange.postman_collection.json`.
2. Start the application against an **empty** `peer_tutoring_exchange` database.
3. Open the collection → **Run**, keeping the default order.

To reset the database before a re-run (with the application stopped):

```powershell
& "C:\Program Files\PostgreSQL\19\bin\dropdb.exe" -U postgres -h localhost peer_tutoring_exchange
& "C:\Program Files\PostgreSQL\19\bin\createdb.exe" -U postgres -h localhost peer_tutoring_exchange
```
