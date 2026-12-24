# Yuki School

Yuki School is a native Android school companion built with Kotlin and Jetpack Compose.

## Current app functionality

- Dark graphite interface with ice-blue and violet accents.
- Homework list with manual creation, subject, due date, notes and completion state.
- Grade journal with manually entered marks and average calculation.
- Local document library with Android document picker and share-sheet file import.
- Study-helper handoff to an installed AI assistant.

## Official «Моя школа» API integration

The app does not currently claim live synchronization with «Моя школа». The public technical material we located describes a REST Schedule resource used in the **opposite integration direction**: when a user enters «Моя школа», the federal system requests schedule and diary data from a regional education information system. The described regional API uses OAuth 2.0 `client_credentials` and a regional base URL. It is not documented there as a public student-facing API for arbitrary third-party mobile clients.

Relevant public technical material:
- FIC ТO methodical recommendations, Appendix 5, «REST API для запроса расписания и журнала»: https://xn--33-6kcadhwnl3cfdx.xn--p1ai/fgis-moya-shkola/instruktsii-i-vebinary/dlya-pedagogov/
- Government regulation 1241, information exchange through API/SMEV and agreements: https://base.garant.ru/405000799/
- Official «Моя школа» FAQ: https://myschool.eduprosvet.ru/support/faq/

### Integration architecture added

`app/src/main/java/ru/yukischool/app/integration/SchoolDiaryProvider.kt` defines:
- A provider-neutral homework DTO and date-range query.
- A `SchoolDiaryProvider` interface for connection state and homework retrieval.
- Connection states for not configured, authorization required, connected and failed.
- A narrow Yuki School backend contract for status, authorization and homework endpoints.

This is an integration boundary, **not a live connector**. No official endpoint, credentials, or permission to access a regional system have been supplied. The Android APK must not contain a regional OAuth client secret. Once an authorized integration is granted, a server-side connector can implement this interface and keep those credentials on the server.

### Security rules

- Never ask for or store a Gosuslugi password.
- Never extract session cookies/tokens from the official app or replay private app requests.
- Never embed regional OAuth client secrets in the APK.
- Only synchronize a student's records after an authorized identity/consent flow.
- Keep local homework available offline and merge imported records by stable provider ID to avoid duplicates.

## Build

- Native Android app (not a WebView wrapper).
- Kotlin, Jetpack Compose, Material 3.
- minSdk 26, targetSdk 35.
- GitHub Actions workflow publishes the debug APK as `yuki-school-debug`.

Run `gradle assembleDebug` from the project root.

## Privacy

Homework, grades and imported files are currently stored in app-private local storage. No Gosuslugi credentials are collected.
