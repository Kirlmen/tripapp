# TripApp Backend

REST and WebSocket backend for a mobile application that matches people who are
travelling to the same city around the same dates. Users sign in with Google or
Apple, create a trip for a destination and date range, and receive a ranked feed
of compatible travel companions scored on overlapping dates, shared languages,
age proximity, traveller style and interests. Once matched, users can add each
other, share location, and chat in real time with presence and online status.

## Tech stack

- Java 21, Spring Boot 3.5
- Spring Security — OAuth2 resource server and client, Nimbus JOSE for JWT
- Spring Data JPA / Hibernate, with Hibernate Spatial
- PostgreSQL with the PostGIS extension
- WebSocket over STOMP for chat and presence
- Caffeine (caching) and Bucket4j (rate limiting)
- AWS SDK v2 S3 client, pointed at Cloudflare R2
- MapStruct, Lombok
- springdoc-openapi, Actuator, Micrometer/Prometheus
- Docker and GitHub Actions

## Architecture

The code is organised **by feature, not by layer** — `auth`, `trips`, `matching`,
`chat`, `social`, `presence`, `users`, `cities`, `home` — each holding its own
controller, service, entities and DTOs. Cross-cutting concerns live in `shared`.
The intent is that a change to matching touches one directory rather than four
parallel controller/service/repository/dto trees.

**Authentication is provider-agnostic by construction.** `AuthService<T>` defines
the contract and `AbstractAuthService<T>` implements the whole login flow once,
leaving three abstract hooks: `getJwtDecoder()`, `getClientRegistration()` and
`validateUserData()`. `GoogleAuthService` and `AppleAuthService` implement only
those. Adding a third provider means one subclass, not a second copy of the flow.
Apple additionally needs a client secret that is itself a signed JWT rather than a
static string, so `TokenService` builds and signs one from the `.p8` key on demand.

**Refresh tokens are never stored in readable form.** The database holds a SHA-256
hash, alongside `revoked`, `issued_at`, `last_used_at`, `expires_at`, `ip_address`
and a `replaced_by` self-reference. Storing hashes means a database leak yields
nothing usable, and the `replaced_by` chain records rotation history so a reused
old token is detectable rather than silently accepted.

**Security is profile-split rather than toggled by flags.** `DevSecurityConfig`
(`@Profile("dev")`) leaves endpoints and Swagger open for local work;
`ProdSecurityConfig` (`@Profile("prod")`) authenticates everything and puts HTTP
basic auth in front of Swagger UI. Both are stateless. Because the two are separate
beans, a permissive development rule cannot reach production through a misread
property.

In production two extra filters run. `X-Tripapp-Version` must be a semantic
version, and a mismatch returns `426 Upgrade Required` so outdated clients can be
forced to update. `X-Tripapp-Nonce` carries a `timestamp:uuid` pair whose freshness
and uniqueness are checked against a Caffeine cache, which makes captured requests
useless to replay.

**Rate limiting is tiered by endpoint sensitivity.** General endpoints allow 10
requests per minute. The token refresh endpoint carries two simultaneous limits —
5 per 5 minutes and 15 per 15 minutes — so a legitimate burst still succeeds while
sustained abuse of the most security-relevant endpoint stays capped.

**Errors are machine-readable first.** A single `ErrorCode` enum maps around ninety
conditions to an HTTP status and an i18n message key, and every error
response carries the stable code as well as the translated text. The mobile client
branches on the code and displays the message, so wording can change in any of the
four bundled locales (en, de, pl, tr) without breaking client behaviour.

**Image uploads bypass the backend.** Rather than accepting multipart bodies and
forwarding them, `R2Service` issues a presigned `PUT` valid for one minute; the
client uploads straight to Cloudflare R2 and the server afterwards verifies the
object exists. The application never sits on the upload data path, so large images
cost no application memory or request time.

**Proximity search runs in the database.** `UserLocation` stores a
`geography(Point,4326)` column and nearby lookups use `ST_DWithin` in a native
query, letting PostGIS answer radius searches from a spatial index instead of
loading candidates and computing distances in Java.

**The matching algorithm is a weighted, normalised score.** Date overlap counts for
30%, shared languages 20%, age proximity 20%, traveller style 15% and interests
15%; set-valued features use Jaccard similarity so every component lands in `[0,1]`
before weighting and stays comparable. Existing relationships subtract a penalty —
rejected `-0.40`, deleted `-0.60`, blocked `-0.80` — so a previously rejected user
sinks down the ranking rather than being hidden outright, which keeps the feed from
emptying out for users with a long history. Blocked users are additionally filtered
in the service layer, the penalty being a second line of defence. Relationship data
is batch-fetched into a map for O(1) lookups during scoring, avoiding an N+1 query
per candidate.

**Chat moderation normalises before matching.** Messages are folded through
`LeetSpeakTranslator` (`3` to `e`, `@` to `a`, and so on) before being checked
against the word list, because a plain list is trivially defeated by `h3ll0`.

**Presence is cache-backed, not database-backed.** Online status lives in a
Caffeine cache refreshed by WebSocket heartbeats, since it changes constantly and
is worthless once stale — persisting it would mean a write on every heartbeat for
data nobody reads later.

**The schema is authoritative, not generated.** There is no Flyway or Liquibase;
`schema.sql` defines the tables and Hibernate runs with `ddl-auto: validate`, so
the application refuses to start against a mismatched database instead of quietly
altering it.

## Running locally

Requires Docker and Docker Compose. A local JDK and Maven are not needed — the
image is built inside Compose.

```bash
cd tripapp-backend && cp .env.example .env && docker compose up --build
```

This starts PostGIS (seeded once from `schema.sql`) and the API on
`http://localhost:8080`. Fill in `.env` before starting; every value shipped in
`.env.example` is a placeholder.

Required environment variables:

| Variable | Purpose |
|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | Database connection. `DB_USER` must stay `tripapp` — `schema.sql` assigns table ownership to that role. |
| `ACTIVE_PROFILE` | `dev` or `prod`. |
| `JWT_SECRET` | HMAC-SHA256 signing key for access and refresh tokens, 32 bytes or more. |
| `PROVIDER_GOOGLE_CLIENTID`, `PROVIDER_GOOGLE_CLIENTID_PROD`, `PROVIDER_GOOGLE_SECRET`, `PROVIDER_GOOGLE_REDIRECT_URI` | Google Sign-In. |
| `PROVIDER_APPLE_APP_ID`, `PROVIDER_APPLE_CLIENTID`, `PROVIDER_APPLE_JWT_SECRET`, `PROVIDER_APPLE_KEYID`, `PROVIDER_APPLE_TEAMID` | Sign in with Apple. `PROVIDER_APPLE_JWT_SECRET` holds the `.p8` key contents. |
| `R2_ENDPOINT`, `R2_PUBLIC_BASE_URL`, `R2_ACCESS_KEY`, `R2_SECRET_KEY`, `R2_BUCKET_NAME` | Cloudflare R2 storage for avatars and trip thumbnails. |
| `SWAGGER_USERNAME`, `SWAGGER_PASSWORD` | HTTP basic credentials for Swagger UI. Read by the `prod` profile only. |

`.env.example` documents each variable individually.

Sign-in needs real Google and Apple credentials. Without them the service still
starts and unauthenticated endpoints work, but login does not.

The unit tests run standalone, with no database:

```bash
./mvnw test -Dtest=TokenServiceTest,MatchingAlgorithmTest,FriendshipServiceTest,TripsServiceTest,LeetSpeakTranslatorTest
```

`TripappBackendApplicationTests` loads the full application context and needs a
reachable PostGIS database, so run it with the Compose database up.

## API documentation

OpenAPI 3 is generated from the source by springdoc.

- Swagger UI — `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON — `http://localhost:8080/v3/api-docs`

Both are open under the `dev` profile and behind HTTP basic auth under `prod`.

The WebSocket API is not covered by OpenAPI and is documented separately in
`src/main/resources/docs/WEBSOCKET_API.md`. The full error code table is in
`src/main/resources/docs/ERROR_CODES_FRONTEND.md`.

Health and metrics are exposed at `/actuator/health`, `/actuator/info`,
`/actuator/metrics` and `/actuator/prometheus`.

## Deployment

`.github/workflows/deploy.yml` builds the image, pushes it to GitHub Container
Registry, and deploys over SSH to a Hetzner VM, writing the runtime `.env` from
repository secrets. All credentials are supplied at deploy time; none are stored
in this repository.
