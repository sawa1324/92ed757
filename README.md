# Yuki School

An Android companion for the Russian "Моя школа" app.

## Product direction
- Kotlin + Jetpack Compose
- Dark graphite UI with icy blue and violet accents
- Local-first homework and document library
- Import teacher attachments through Android's system share sheet / document picker
- Manual timetable and grade tracking until an authorized integration is available
- AI study helper as a later opt-in module

## Important integration boundary
This project does **not** automate Gosuslugi login, collect passwords, bypass authentication, scrape protected pages, or impersonate the official app. Direct account synchronization will only be added if an official, permitted student-facing API or integration is confirmed.

## Current milestone
MVP foundation: dashboard, homework list, local document import, and local persistence.
