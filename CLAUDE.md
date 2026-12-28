# secure-llm-gateway

Public portfolio project: a Spring Boot service that checks text for prompt injection.

## Commands
- `./gradlew test` runs the tests
- `./gradlew bootRun` starts the app on port 8080

## Layout (`io.github.ankita1604.gateway`)
- `guard/`: the `/guard/check` endpoint, `PromptGuard` (scoring) and `GuardRule` (patterns and points)
- `web/`: error responses shared by all endpoints

## How to work here
- The owner is learning while building. Make one small change at a time and explain the design choice.
- Every new rule needs a test for an attack it catches and a harmless sentence it must not flag.
- Keep repetition between words bounded in patterns, so hostile input cannot slow them down.
- Never log or return the submitted text in errors.
- Add a dependency only when the current feature uses it.
- This repo is public: no secrets, and no employer names, internal API names or incident details.
