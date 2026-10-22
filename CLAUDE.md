# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

A Spring Boot 4 "identity-service": username/password + Google OAuth2 login issuing self-signed JWTs, with role/permission-based authorization. Java 21, Maven, MySQL (JPA) for persistence, Redis for refresh tokens.

## Commands

Use the Maven wrapper (`./mvnw`). Java 21 is required.

- Build (skips tests): `./mvnw clean package -DskipTests`
- Run app locally: `./mvnw spring-boot:run` — serves at `http://localhost:8080/api/v1/identity` (note the context-path); Swagger UI at `/api/v1/identity/swagger-ui.html`
- Run tests: `./mvnw test`
- Single test class / method: `./mvnw test -Dtest=UserServiceImplTest` or `-Dtest=UserServiceImplTest#methodName`
- Full verify (what CI runs for integration): `./mvnw verify`

**Integration tests require Docker.** Tests under `src/test/.../integration/` extend `BaseIntegrationTest`, which spins up MySQL and Redis via Testcontainers. Their class names end in `*IntegrationTest`, so Surefire's default pattern runs them during `./mvnw test` too — without a running Docker daemon they are skipped (`disabledWithoutDocker = true`). Unit tests live under `src/test/.../unitest/`.

Spotless (palantir-java-format, tabs, custom import order `java,javax,org,com,com.diffplug,`) is bound to the `compile` phase with goal `apply`, so **any build auto-reformats sources in place** — expect formatting changes on build and commit them.

## Configuration

`application.yaml` reads everything from env vars with defaults, and imports an optional `.env` (`spring.config.import: optional:file:.env[.properties]`). Key settings: `app.jwt.signerKey` (HS512 secret), token expirations, Google OAuth2 client id/secret, SMTP mail creds, MySQL datasource, Redis. Local dev defaults point at MySQL on `localhost:3306/identity_db` (root/123456) and Redis on `localhost:6379`. `docker-compose.yml` brings up MySQL + Redis + the app image.

## Architecture

**Layering.** `controller/` → `service/` (interfaces) → `service/impl/` (implementations) → `repository/`. Controllers wrap every response in `ApiResponse<T>` (`{code, message, result}`). DTOs split into `dto/resquest/` (note the spelling) and `dto/response/`; entity↔DTO conversion uses MapStruct mappers in `mapper/`.

**Dependency injection style.** Service/config classes use Lombok `@RequiredArgsConstructor` + `@FieldDefaults(level = PRIVATE, makeFinal = true)` — declare a dependency as a plain field and it becomes a constructor-injected `private final`. Fields that must stay mutable/injected-by-value (e.g. `@Value` config) are marked `@NonFinal`.

**Authentication & tokens** (`AuthenticationServiceImpl`):
- JWTs are signed/verified manually with Nimbus JOSE (`MACSigner`/`MACVerifier`, HS512) using `app.jwt.signerKey` — not Spring's issuer. The `scope` claim is a space-joined string of `ROLE_<roleName>` plus each permission name (`buildScope`).
- Google login (`oauth2Authentication`): exchanges the auth code and fetches user info through OpenFeign clients in `repository/Oauth2/` (`GoogleClient`, `GoogleUserInfo`); auto-provisions a `Users` with `ROLE_USER` on first login.
- Refresh tokens are stored in **Redis** (`RefreshToken` is a `@RedisHash`), managed by `RefreshTokenService`. Logout/refresh record the old JWT's `jti` in `InvalidatedToken` (JPA/MySQL); `verifyToken` rejects any jti present there.

**Authorization** (`SecurityConfig`): stateless OAuth2 resource server validating the self-signed JWT via a `NimbusJwtDecoder` built from the same signer key. `JwtGrantedAuthoritiesConverter` has an empty authority prefix, so the raw `scope` values become authorities. `PUBLIC_ENDPOINTS` (all POST) are the auth/user-creation endpoints; everything else requires authentication. Method-level checks use `@PreAuthorize` with those authority strings.

**RBAC model & bootstrap.** `Users` ⇄ `Role` ⇄ `Permission` (many-to-many). Role/permission name constants live in `constant/PredefinedRole` and `constant/PredefinedPermission`. `ApplicationInitConfig` runs at startup to ensure `ROLE_SUPPER_ADMIN` / `ROLE_USER` exist and seed a default admin (`admin` / `Admin@123`) if missing.

**Errors.** Throw `AppException(ErrorCode.X)`; `ErrorCode` enum carries a numeric code + message + `HttpStatus`; `GlobalExceptionHandler` maps exceptions (and validation failures) into `ApiResponse`. Custom bean-validation lives in `validator/` (e.g. `@RegexConstraint`, email/phone/password constraints).

**Work in progress** (uncommitted): OTP + transactional email (`OneTimePassword`, `EmailOutbox` with `EmailStatus`, `EmailService`, `OneTimePasswordService`) and user search/pagination projections (`projection/`). Note `OneTimePasswordServiceImpl` is currently a stub returning empty/`null`.

## CI/CD

`Jenkinsfile` pipeline: unit tests (`./mvnw test`) → integration tests (`./mvnw verify`) → OWASP dependency-check → build Docker image (`okits02/identity-service`) → deploy over SSH to an EC2 host. The multi-stage `Dockerfile` builds the jar with Maven and runs it on a JRE as a non-root `spring` user.
