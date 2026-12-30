# secure-llm-gateway

Public portfolio project: a Spring Boot gateway that checks, masks and audits prompts
before they reach a language model.

## Commands
- `./gradlew test` runs the tests. Those that need Postgres and Redis are skipped without Docker
- `docker compose up postgres redis` starts the databases
- `./gradlew bootRun --args='--spring.profiles.active=local'` starts the app on port 8080

## Layout (`io.github.ankita1604.gateway`)
- `access/`: API keys, rate limits, and the interceptor that applies both
- `chat/`: `POST /chat`; `ChatService` holds the order of the steps
- `guard/`: `POST /guard/check`, `PromptGuard` (scoring), `GuardRule` (patterns and points)
  and `Readings` (undoes disguises)
- `pii/`: masks personal data
- `model/`: the `ModelClient` interface and the mock
- `audit/`: writes the audit row; the table is in `src/main/resources/db/migration`
- `web/`: error responses and interceptor setup

## How to work here
- The owner is learning while building. Make one small change at a time and explain the design choice.
- Every new rule needs a test for an attack it catches and a harmless sentence it must not flag.
- Keep repetition between words bounded in patterns, so hostile input cannot slow them down.
- When a rule changes, run `GuardEvaluationTest` and update its limits and the README numbers.
- Never write a rule for a line in a `heldout` file. Those files are only for counting.
- Never edit a Flyway migration that has been deployed. Add a new one.
- Never log or return the submitted text in errors.
- Add a dependency only when the current feature uses it.
- This repo is public: no secrets, and no employer names, internal API names or incident details.
