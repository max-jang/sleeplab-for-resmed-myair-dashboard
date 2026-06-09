# SleepLab for ResMed myAir

![ResMed myAir Dashboard screenshot](src/main/resources/static/image/screenshot.png)

A web dashboard for viewing ResMed myAir therapy data.

Production site: [https://myair.maxjang.com](https://myair.maxjang.com)

This project is built with Java 17, Spring Boot, Gradle, Thymeleaf, and Chart.js. It signs in with a ResMed account through the myAir Okta flow and shows therapy metrics such as AHI, leak, mask on/off count, usage hours, myAir sleep score, score breakdown, device information, and device image.

## Features

- Login through the myAir Okta flow
- No manually pasted bearer token
- Overview, Trends, and Records sections
- Daily therapy summaries and trend charts
- myAir score breakdown using sleep, usage, AHI, mask, and leak score fields
- ResMed device model and device image from myAir equipment data
- Dark operations-console UI
- Collapsible sidebar and skeleton loading state
- English and Korean UI
- Optional email-only remember feature
- Build output name: `myair-dashboard.jar`

## Tested Scope

This implementation was tested with a Korean myAir account on the APAC myAir service flow. The history data used by the dashboard includes `sleepScore`, `usageScore`, `ahiScore`, `maskScore`, `leakScore`, and `maskPairCount`.

## Requirements

- Java 17
- A valid myAir account
- Network access to ResMed myAir services

## Run

For local development, create a private `.env` file or export environment variables in your shell. Do not commit real secrets.

```bash
export MYAIR_API_KEY="..."
./gradlew bootRun
```

Open:

[http://localhost:8080/auth/login](http://localhost:8080/auth/login)

## Build

```bash
./gradlew clean bootJar
```

Output:

```text
build/libs/myair-dashboard.jar
```

Run:

```bash
java -jar build/libs/myair-dashboard.jar
```

## Configuration

myAir data requests use two different credentials:

- User credential: the user signs in with their myAir email and password. The server receives an access token from ResMed Okta and stores it only in the server-side HTTP session.
- Application credential: myAir GraphQL requests also require the app-level `x-api-key`. This is not user-specific and should be configured by the server operator, not typed by end users.

For a hosted deployment, set `MYAIR_API_KEY` on the server. End users should only see the myAir login form.

For a public GitHub repository, do not hardcode or commit a real `MYAIR_API_KEY`. Keep it in deployment secrets, local `.env`, or your hosting provider's secret manager.

Required:

```bash
export MYAIR_API_KEY="..."
```

Optional mobile-app compatibility settings such as handset id, handset model, country, language, app version, and user agent are defined in `src/main/resources/application.yml` and can be overridden with environment variables.

Translation files use Spring's standard `.properties` message bundle format.

## Privacy and Security

- Users sign in with a ResMed account through the Spring Boot server
- Passwords are sent to the ResMed Okta login endpoint
- Passwords are not stored by this app
- The myAir access token is kept in the server-side HTTP session
- The myAir app key must stay on the server and must not be exposed in frontend JavaScript, HTML, screenshots, logs, or public commits
- "Remember email" stores only the email address in the browser
- CSRF protection, no-store responses, SameSite session cookies, and basic browser security headers are enabled

If you deploy this publicly, use HTTPS, deployment secrets, strict logging policy, dependency vulnerability scanning, and normal production hardening. Because this app handles health-related therapy data, treat logs, sessions, database snapshots, and backups as sensitive.

## Medical Data and Responsibility

This project is a personal dashboard viewer only. It is not a medical device, diagnostic tool, treatment guide, or replacement for professional medical care.

All medical and therapy information shown by this app comes from ResMed myAir services. This app does not measure, verify, correct, certify, or medically interpret that data.

This project is provided as-is. The author and maintainer are not responsible for data accuracy, missing data, API changes, service outages, medical interpretation, treatment decisions, device settings, or any consequence caused by using this dashboard.

Use of this app, interpretation of the data, and every decision made from it are entirely the user's responsibility. For medical questions or unexpected data, use the official myAir service and contact a qualified healthcare professional.

## Affiliation

This is an independent project. It is not affiliated with, endorsed by, certified by, or supported by ResMed.
