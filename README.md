<div align="center">
  <img src="assets/logo.svg" alt="NourishNest" width="120" />

  <h1>NourishNest</h1>

  <p>Smart meal plans, recipes, grocery lists, and feeding guidance for babies and toddlers.</p>

  <p>
    <img src="https://img.shields.io/badge/Platform-Android-1f8f5f" alt="Platform" />
    <img src="https://img.shields.io/badge/Design-Material%203-0f766e" alt="Material 3" />
    <img src="https://img.shields.io/badge/Auth-Firebase-ffb300" alt="Firebase Auth" />
    <img src="https://img.shields.io/badge/Database-Firebase%20RTDB-039be5" alt="Firebase RTDB" />
    <img src="https://img.shields.io/badge/Storage-Firebase-43a047" alt="Firebase Storage" />
    <img src="https://img.shields.io/badge/Status-Active-0aa06e" alt="Status" />
  </p>
</div>

---

## Overview

NourishNest is a baby‑meal companion that combines feeding guidance with curated recipes and a smart grocery list. Parents set up a child profile (age, allergies, eating style), and the app surfaces daily meal plans, categorized recipes, and shopping items—all backed by Firebase Realtime Database for fast sync.

---

## Table of Contents

- [Why It Matters](#why-it-matters)
- [Key Features](#key-features)
- [User Flow](#user-flow)
- [Architecture](#architecture)
- [Tech Stack](#tech-stack)
- [Project Structure](#project-structure)
- [Firebase Data Model](#firebase-data-model)
- [Scripts](#scripts)
- [Getting Started](#getting-started)
- [Environment Variables](#environment-variables)
- [Run, Build, Test](#run-build-test)
- [Configuration](#configuration)
- [Security Notes](#security-notes)
- [Troubleshooting](#troubleshooting)
- [License](#license)

---

## Why It Matters

- Baby feeding plans change quickly with age, allergies, and preferences.
- Parents need reliable, structured meal ideas without guesswork.
- Grocery prep should be driven by the meal plan, not manual notes.

---

## Key Features

| Capability | Description |
| --- | --- |
| Child profile onboarding | Age, allergies, eating pattern, and notes to personalize meals. |
| Daily meal plan | Auto‑selects recipes by age and allergen filters. |
| Recipe detail | Ingredients, steps, nutrition highlights, and storage tips. |
| Grocery list | Auto‑generated and grouped by category. |
| Learning hub | Feeding tips, articles, and guidance. |
| Chat assistant | Quick help for feeding questions and next steps. |
| Offline cache | Daily recipe caching for smoother use. |

---

## User Flow

1. Sign in (Email/Password or Google).
2. Complete child profile and allergies.
3. Open Home → see today’s recipes + quick actions.
4. View Today’s Plan → meals for the day.
5. Jump into a recipe → read steps and nutrition.
6. Generate Grocery List → items grouped by type.

---

## Architecture

```mermaid
flowchart LR
  U[Parent / Caregiver] --> AND[Android App\nNourishNest]
  AND -->|Firebase Auth| AUTH[Auth Service]
  AND -->|Realtime Database| DB[(Firebase RTDB)]
  AND -->|Storage| FS[Firebase Storage]

  subgraph Data
    R[recipes/*]
    CR[categoryrecipes/*]
    K[kids_data/*]
  end

  DB --- R
  DB --- CR
  DB --- K
```

---

## Tech Stack

- Android: Java, XML layouts
- UI: Material 3 (light + dark)
- Auth: Firebase Auth + Google Sign‑In
- Database: Firebase Realtime Database
- Storage: Firebase Storage
- Images: Picasso
- Animation: Lottie

---

## Project Structure

```text
.
|-- app/
|   |-- src/main/
|   |   |-- AndroidManifest.xml
|   |   |-- java/com/nourishnest/app/
|   |   |-- res/
|   |-- google-services.json
|   |-- build.gradle.kts
|-- assets/
|   |-- logo.svg
|-- set_recipes.js
|-- upload_recipes.js
|-- firebase.json
|-- database.rules.json
|-- README.md
```

---

## Firebase Data Model

```text
kids_data/
  {uid}/
    childName: "..."
    dateOfBirth: "dd/MM/yyyy"
    gender: "Boy/Girl"
    allergies: "..."
    eatingPattern: "..."

recipes/
  recipe1/
    title, description, image, age, ingredients, method, nutrition, storage

categoryrecipes/
  recipe1/
    category, title, description, image, age, ingredients, method
```

---

## Scripts

Seed the RTDB with recipes:

```bash
set FIREBASE_ADMIN_SDK_PATH=C:\path\to\serviceAccount.json
set FIREBASE_DATABASE_URL=https://YOUR_PROJECT_ID.firebaseio.com
node set_recipes.js
```

Upload categorized recipes:

```bash
set FIREBASE_ADMIN_SDK_PATH=C:\path\to\serviceAccount.json
set FIREBASE_DATABASE_URL=https://YOUR_PROJECT_ID.firebaseio.com
node upload_recipes.js
```

---

## Getting Started

### Prerequisites

- Android Studio (stable)
- JDK 17
- Firebase project (Auth, RTDB, Storage enabled)

### Android Setup

```bash
git clone <REPO_URL>
cd nourishnest-android
```

Open in Android Studio and sync Gradle.

---

## Environment Variables

| Key | Used By | Example |
| --- | --- | --- |
| `FIREBASE_ADMIN_SDK_PATH` | Node scripts | `C:\keys\nourishnest-adminsdk.json` |
| `FIREBASE_DATABASE_URL` | Node scripts | `https://nourishnest-prod.firebaseio.com` |

---

## Run, Build, Test

```bash
./gradlew :app:assembleDebug
./gradlew :app:installDebug
./gradlew test
```

---

## Configuration

- Replace `app/google-services.json` with your Firebase config.
- Update `default_web_client_id` in `app/src/main/res/values/strings.xml`.
- Enable Email/Password and Google Sign‑In in Firebase Auth.

---

## Security Notes

- Do not commit real service account JSON or keystore files.
- Keep `google-services.json` in a secure CI secret or local dev config.
- Use Firebase Security Rules for RTDB/Storage before production.

---

## Troubleshooting

- Build fails at `GradleWrapperMain`: ensure `gradle/wrapper/gradle-wrapper.jar` exists.
- Auth issues: verify SHA‑1 in Firebase project settings.
- Data not loading: confirm RTDB rules and `FIREBASE_DATABASE_URL`.

---

## License

MIT License. See `LICENSE` if included.
