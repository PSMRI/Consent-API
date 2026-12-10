# AMRIT - Consent-API

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](https://www.gnu.org/licenses/gpl-3.0)

Consent-API is the AMRIT consent manager for the Digital Personal Data Protection Act, 2023 (DPDPA). It is the only
AMRIT service that stores or decides consent: what a patient was told (the notice), what they agreed to per purpose,
how it was captured and proved, and every later change (preference, withdrawal, re-consent). See the approved
proposal: [docs/proposal/consent-manager-proposal.md](docs/proposal/consent-manager-proposal.md).

### Primary Features

- **Consent capture (HWC, TM, MMU and FLW):** notice languages and the active notice (the project's own, or the
  service-neutral central notice), OTP for the patient or guardian, proof upload (recording or signed-form photo, encrypted at rest),
  and saving Accept or Decline per purpose with the declaration shown. An SMS with the Consent ID is sent after the
  save.
- **Preference centre:** a patient's current consents and history, pending actions (missing consent, legacy
  consent, re-consent, guardian-to-self), turning purposes on (with OTP) or off, and withdrawal with a reason.
- **Doctor access grants:** time-limited access requested by a doctor and approved by the patient or guardian with
  an OTP.
- **Admin (through Common-API):** consent message authoring per project (draft, publish, translate) and the legacy
  consent upload (check, then import once).
- **Audit:** every consent change and every read of a full consent or a proof file is written to a hash-chained
  audit log.
- **Offline (vans):** consent data uses the existing AMRIT data sync. Consent tables upload with the van-to-server
  sync, notices, purposes and project configuration come down with Download Masters, and proof files follow their
  rows to central.
- **FLW mobile app:** consent syncs like every other FLW module, through its own `saveAll` (consents, purposes
  turned off and withdrawals captured offline, saved row by row) and `getAll` (consent changes to the ASHA's
  patients in a date window, including those made on web or by a helpline, with pending actions). Rows are saved under the `FLW` service line; OTP is not offered offline.

### Endpoints

| Method | Path | Purpose |
|---|---|---|
| GET | `/consent/v1/notices/active/languages?context=&projectId=` | Languages of the central notice plus the project's own |
| GET | `/consent/v1/notices/active?context=&lang=&projectId=` | Active notice (the project's own when published), sections, declarations, grievance contact, fingerprint and purposes |
| GET | `/consent/v1/purposes` | Purpose master: every active purpose (read by Common-API for the consent configuration) |
| POST | `/consent/v1/otp/challenges` | Send an OTP (through Common-API) |
| POST | `/consent/v1/otp/challenges/{id}/verify` | Verify an OTP |
| POST | `/consent/v1/evidence` | Upload a recording or the signed-form photo (multipart; encrypted at rest; unused uploads removed after 24 h) |
| POST | `/consent/v1/consents` | Save Accept or Decline per purpose, with the declaration agreed to; optional SMS with the Consent ID |
| GET | `/consent/v1/consents/{consentId}` | One consent in full: patient, notice shown, purposes, guardian, proofs, SMS |
| GET | `/consent/v1/principals/{benRegId}/consents` | A patient's current consents and history |
| GET | `/consent/v1/principals/{benRegId}/pending-actions?context=&projectId=` | Consent still needed (missing, legacy, re-consent, guardian-to-self) |
| POST | `/consent/v1/principals/pending-actions/batch?context=&projectId=` | Pending actions of up to 100 patients (MMU search page) |
| POST | `/consent/v1/principals/{benRegId}/preferences` | Turn purposes on (with OTP) or off |
| POST | `/consent/v1/principals/{benRegId}/withdrawals` | Withdraw purposes or `ALL`, with a reason; ends doctor access for them |
| GET | `/consent/v1/principals/{benRegId}/access-grants?status=` | A patient's doctor access grants |
| POST | `/consent/v1/access-grants` | A doctor requests time-limited access |
| POST | `/consent/v1/access-grants/{grantId}/approve` | Patient or guardian approves by OTP |
| POST | `/consent/v1/access-grants/{grantId}/revoke` | Cancel a pending or active grant |
| GET | `/consent/v1/evidence?consentId=` | List the proofs of a consent |
| GET | `/consent/v1/evidence/{evidenceId}/content` | Play or view one proof file (decrypted, integrity-checked, audited) |
| GET | `/consent/v1/admin/projects/{projectId}/notices` | A project's consent messages (via Common-API; needs `X-Consent-Service-Key`) |
| PUT | `/consent/v1/admin/projects/{projectId}/notices/{context}/draft` | Save the English draft |
| POST | `/consent/v1/admin/projects/{projectId}/notices/{context}/publish` | Publish, translate, retire the previous version |
| POST | `/consent/v1/admin/legacy/batches` | Check a legacy consent file and store the batch (via Common-API) |
| POST | `/consent/v1/admin/legacy/batches/{batchId}/import` | Import the batch's valid rows as LEGACY consents, once |
| PUT | `/consent/v1/sync/evidence/{evidenceId}` | Central: receive the proof file of a synced evidence row (multipart `file` + `sha256`; safe to retry) |
| POST | `/consent/v1/sync/evidence/push` | Van: push synced proof files to central (called by MMU-API after its upload) |
| POST | `/consent/v1/sync/mobile/saveAll` | FLW mobile upsync: 1–100 consent, preference or withdrawal rows; one result per row (no `Idempotency-Key`: each row's `localId` is its key) |
| POST | `/consent/v1/sync/mobile/getAll` | FLW mobile downsync: consent changes (by anyone) between `fromDate` and `toDate` for the ASHA's patients, with current decisions and pending actions |
| GET | `/health`, `/version` | Health and build version (no login) |

Every write (`POST` and `PUT` above, except OTP verify and the sync calls) needs an **`Idempotency-Key`** header (a
UUID): a retry with the same key returns the original answer and never saves, sends or stores twice.

When deployed on Wildfly the service runs under the context root `/consent-api`
(`src/main/webapp/WEB-INF/jboss-web.xml`), for example `/consent-api/consent/v1/consents`. Run with
`mvn spring-boot:run` or `java -jar`, the paths start at `/consent/v1`.

## Environment and Setup

For setting up the development environment, please refer to the
[Developer Guide](https://piramal-swasthya.gitbook.io/amrit/developer-guide/development-environment-setup).

Prerequisites
* JDK 17
* Maven
* Spring Boot 3
* MySQL 8 (`db_identity`, with the AMRIT-DB consent migrations)
* Redis (the instance Common-API uses)

```bash
# 1. Local configuration (git-ignored; never commit real values)
cp src/main/environment/common_example.properties src/main/environment/common_local.properties
#    edit spring.datasource.*, spring.redis.*, jwt.secret (same as Common-API), cors.allowed-origins,
#    consent.encryption.key, consent.evidence.storage-dir, consent.common-api.base-url

# 2. Build: checkstyle, tests, JaCoCo >= 99 % line and branch coverage
mvn clean install -DENV_VAR=local

# 3. Run (port from server.port; 8100 in common_example.properties)
mvn spring-boot:run -DENV_VAR=local
```

The environment is chosen with `-DENV_VAR=<env>`, as in every AMRIT service:
`src/main/environment/common_<env>.properties` is merged into `application.properties` at build time. Files:
`common_example` (template), `common_local` (git-ignored), `common_ci` (dummy values for CI) and `common_docker`
(runtime environment variables).

### Configuration keys

| Key | Required | Notes |
|---|---|---|
| `spring.datasource.url` / `username` / `password` | yes | `db_identity` only; no schema changes (`ddl-auto=none`) |
| `spring.redis.host` | yes | the Redis instance Common-API uses |
| `spring.redis.port`, `spring.redis.password` | default `6379` / empty | same keys as Common-API |
| `jwt.secret` | yes | same signing secret as Common-API (at least 32 characters) |
| `cors.allowed-origins` | no | comma-separated, `*` wildcard; empty or missing refuses every browser origin |
| `iemr.session.expiry.time`, `iemr.extend.expiry.time`, `enableIPValidation` | defaults `7200` / `true` / `false` | same as Common-API |
| `springdoc.api-docs.enabled`, `springdoc.swagger-ui.enabled` | default `false` | enable in non-production environments |
| `consent.encryption.key` | yes (secret) | Base64 32-byte AES key for personal fields and evidence files; vans and central must share it |
| `consent.evidence.storage-dir` | yes | writable directory (a mounted volume) for encrypted evidence |
| `consent.common-api.base-url`, `consent.common-api.timeout-ms` | URL yes / `3000` | Common-API, used for OTP and SMS |
| `consent.admin.service-key` | for admin APIs | shared with Common-API (`X-Consent-Service-Key`) |
| `consent.request.max-body-bytes` | default `1048576` | larger bodies get 413 |
| `consent.health.check-timeout-ms` | default `1500` (100–1900) | keeps `/health` under 2 s |
| `consent.redis.timeout-ms` | default `1500` | Redis command timeout |
| `consent.rate-limit.retry-after-seconds` | default `60` | `Retry-After` on 429 |
| `consent.evidence.max-bytes`, `voice-min-seconds`, `voice-max-seconds` | `10485760` / `2` / `120` | upload ceiling and recording length |
| `consent.evidence.max-audio-bytes`, `max-photo-bytes`, `self-read-max-seconds` | `5242880` / `2097152` / `60` | per-type limits |
| `consent.evidence.unlinked-retention-hours`, `cleanup-cron` | `24` / `0 0 * * * ?` | unused evidence clean-up (Quartz, in-memory) |
| `consent.sms.template`, `consent.sms.timeout-ms` | see `application.properties` / `2000` | consent SMS via Common-API; `{consentId}`, `{grievance}` |
| `consent.capture.max-skew-minutes` | `1440` | device time further off is flagged |
| `consent.otp.ttl-seconds`, `retention-minutes`, `max-attempts` | `300` / `30` / `5` | OTP limits |
| `consent.notice.audio-base-url` | empty | prefix for notice audio links |
| `consent.access-grant.max-days`, `replay-hours` | `30` / `24` | longest doctor access; how long an approve or revoke key is remembered |
| `consent.legacy.batch-expiry-days` | `30` | how long a checked legacy batch can be imported |
| `consent.sync.van-id`, `parking-place-id`, `vehicle-no` | vans only | stamped on every consent row the van writes; leave unset on central |
| `consent.sync.central-base-url`, `push-batch-size`, `timeout-ms` | vans only / `200` / `30000` | where the van pushes proof files |

A missing required setting stops start-up with `Missing required setting: <name>` (the value is never printed).

### Docker

```bash
docker build -t consent-api:local .
docker run --rm -p 8100:8080 \
  -e DATABASE_IDENTITY_URL=... -e DATABASE_IDENTITY_USERNAME=... -e DATABASE_IDENTITY_PASSWORD=... \
  -e REDIS_HOST=... -e JWT_SECRET_KEY=... -e CORS_ALLOWED_ORIGINS=... -e SWAGGER_DOC_ENABLED=false \
  -e CONSENT_ENCRYPTION_KEY=... -e EVIDENCE_STORAGE_DIR=/data/evidence -e COMMON_API_BASE_URL=... \
  -e CONSENT_ADMIN_SERVICE_KEY=... \
  -v consent-evidence:/data/evidence \
  consent-api:local
```

All variables are listed in `src/main/environment/common_docker.properties`; the shared ones (`JWT_SECRET_KEY`,
`REDIS_HOST`, `CORS_ALLOWED_ORIGINS`, `SWAGGER_DOC_ENABLED`) have the same names as in Common-API.

### Database

The `cm_` tables live in `db_identity` and come from AMRIT-DB:

| Migration | Contents |
|---|---|
| `dbidentity/V33__Consent_Manager_Capture.sql` | purposes, notices, translations, consents, decisions, guardians, proofs, audit log |
| `dbidentity/V34__Consent_Access_Grant.sql` | doctor access grants |
| `dbidentity/V35__Consent_Capture_Review.sql` | project notices, declarations, grievance contact, SMS notifications |
| `dbidentity/V36__Consent_Message_Authoring.sql` | consent message authoring |
| `dbidentity/V37__Consent_Legacy_Upload.sql` | legacy consent upload |
| `dbidentity/V38__Consent_Table_Alignment.sql` | the standard AMRIT audit and sync columns on every `cm_` table |
| `dbidentity/V39__Consent_Withdrawal_Reason.sql` | withdrawal reason and remarks |
| `dbidentity/V41__Consent_Sync.sql` | offline sync: remaining sync columns, upload and Download Masters registration |
| `dbidentity/V42__Consent_Service_Lines.sql` | TM purpose `P-TELE`; service-neutral central notices for every service line |
| `dbiemr/V148__Consent_Management_Config.sql`, `dbiemr/V155__Consent_Config_Sync_Columns.sql` | project consent configuration (Common-API) |

## API Guide

Detailed information on API endpoints can be found in the
[API Guide](https://piramal-swasthya.gitbook.io/amrit/architecture/api-guide).

## Login

Consent-API accepts the existing AMRIT login; there is no separate login. The first credential found is used, in
Common-API's order:

1. `Jwttoken` cookie, then 2. `JwtToken` header (web UIs). An `Authorization` header sent with them must also be a
   live Redis session.
3. Mobile apps and server-to-server calls: `User-Agent` containing `okhttp` or `java/` plus the `Authorization`
   session key.

Public paths (no login): `/health`, `/version`, and the API docs where enabled. Everything else, including unknown
paths, returns 401 without a valid login.

## Response standard

Every response, including refusals by the login and origin checks, uses one body:

```json
{
  "success": false,
  "statusCode": 401,
  "message": "Session expired. Please login again",
  "data": null,
  "error": { "code": "SESSION_EXPIRED", "purposeCode": null, "details": null },
  "timestamp": "2026-10-29T10:00:00Z",
  "traceId": "4f1c2a9b7d3e8f60"
}
```

- `statusCode` always equals the HTTP status; the legacy 5000–5010 codes are never used.
- Clients act on `error.code`, never on the message text.
- `traceId` equals the `X-Trace-Id` response header and appears in the server logs.

Error codes (additive only; never renamed or reused):

| HTTP | Codes |
|---|---|
| 400 | `VALIDATION_FAILED`, `MALFORMED_REQUEST` |
| 401 | `UNAUTHENTICATED`, `SESSION_EXPIRED` |
| 403 | `ACCESS_DENIED`, `ORIGIN_NOT_ALLOWED`, `CONSENT_NOT_FOUND`, `CONSENT_DENIED`, `CONSENT_WITHDRAWN`, `CONSENT_EXPIRED`, `RECONSENT_REQUIRED`, `GUARDIAN_REQUIRED` |
| 404 | `NOT_FOUND` |
| 405 | `METHOD_NOT_ALLOWED` |
| 409 | `STALE_VERSION`, `STATE_CONFLICT` |
| 413 | `PAYLOAD_TOO_LARGE` |
| 415 | `UNSUPPORTED_MEDIA_TYPE` |
| 422 | `BUSINESS_RULE_VIOLATION`, `OTP_EXPIRED`, `OTP_INVALID`, `EVIDENCE_HASH_MISMATCH` |
| 429 | `RATE_LIMITED` |
| 500 | `INTERNAL_ERROR` |
| 503 | `DEPENDENCY_UNAVAILABLE` |

## Usage

All features are exposed as REST endpoints. Refer to the Swagger API specification for details: Swagger UI at
`/swagger-ui.html` (and `/v3/api-docs`) when `springdoc.swagger-ui.enabled=true`. Each push to `main` also publishes
`consent-api.json` to [AMRIT-Docs](https://github.com/PSMRI/AMRIT-Docs) (`.github/workflows/swagger-json.yml`).

## Setting Up Commit Hooks

Enable git hooks (run once after cloning):
   - Run the command `git config core.hooksPath .git-hooks`.

Commit messages follow Conventional Commits (`commitlint.config.js`); never use `--no-verify`.

## Code review and checks

Every pull request into `main` or a `release-*` branch is checked by:

- **Build On Pull Request**, **Package**: `mvn clean install -DENV_VAR=ci` (checkstyle, tests, JaCoCo 99 % gate);
- **TestCase Coverage Check**: coverage report on the pull request (99 % overall and on changed files);
- **Call Checkstyle**: the shared PSMRI checkstyle workflow;
- **CodeQL** (`sast.yml`) and GitHub Advanced Security;
- **Commit Message Check**: commitlint on every commit;
- **CodeRabbit** AI review (`.coderabbit.yaml` adds this service's rules) and **SonarQube Cloud**, as in the other
  AMRIT repositories.

Code must pass `checkstyle.xml`, and new code needs at least 99 % line and branch coverage with mock-based tests (no
real database or Redis).

## Filing Issues

If you encounter any issues, bugs, or have feature requests, please file them in the
[main AMRIT repository](https://github.com/PSMRI/AMRIT/issues). Centralizing all feedback helps us streamline
improvements and address concerns efficiently.

## Join Our Community

We’d love to have you join our community discussions and get real-time support!
Join our [Discord server](https://discord.gg/FVQWsf5ENS) to connect with contributors, ask questions, and stay
updated.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) and the [Code of Conduct](CODE_OF_CONDUCT.md).

## License

GNU General Public License v3.0. See [COPYING](COPYING) and
[https://www.gnu.org/licenses/](https://www.gnu.org/licenses/).
