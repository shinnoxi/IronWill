# IronWill

IronWill is an offline-first Android workout tracker built with Kotlin and Jetpack Compose. It lets you log workouts, browse and customize a library of 800+ exercises, track your training volume over time, record form-check videos, and back up your sessions to Supabase.

## Features

- **Home & Active Workout:** See your weekly workouts, total volume, active streak, and recent sessions at a glance. Start a workout, pick exercises from the library, log sets with weight and reps, use the built-in rest timer with active workout notifications, and save completed sets.
- **Exercise Library:** Browse 800+ exercises sourced from [`exercises.json`](app/src/main/assets/exercises.json). Search by name, filter by muscle group, inspect exercise details and instructions, and add your own custom exercises.
- **Workout Stats:** Review your training volume over the last week, month, or 3 months with a muscle-group breakdown.
- **Form Videos:** Record workout videos directly from an active session. Videos are saved to your device gallery (`Movies/IronWill`) and listed under your Account for quick playback.
- **Authentication:** Sign in with Email & Password (with 8-digit OTP email verification and Forgot Password via deep link) or Google Sign-In.
- **Offline-First Cloud Sync:** Workouts are saved locally in Room first and synced two-way (push and pull) with Supabase in the background via WorkManager when online.
- **Account & Preferences:** Manage your profile, persistent settings (weight unit `KG`/`LBS`, default rest timer, notifications), recorded workout videos, and sign out.

## Built With

- **UI & Language:** Kotlin, Jetpack Compose, Material 3 (dark theme)
- **Architecture:** MVVM and Clean Architecture (`data`, `domain`, `ui`)
- **Local Storage:** Room, `SharedPreferences`, `MediaStore` / `FileProvider`
- **Backend:** Supabase (Auth, Postgrest, Row Level Security)
- **Background Sync:** WorkManager
- **Image Loading:** Coil
- **Exercise Data:** [yuhonas/free-exercise-db](https://github.com/yuhonas/free-exercise-db) (public domain)
- **Design:** [Figma](https://www.figma.com/design/Rb8rkhiV3k6RwGsSD9FVMz/IronWill?node-id=0-1&t=JFJyvDJDhhc3uHHD-1)
- **Minimum Android Version:** 7.0 (API 24)

## Project Structure

```text
app/src/main/java/com/example/ironwill
├── data        Room database, Supabase client, SharedPreferences, repositories, mappers, WorkManager sync
├── domain      Pure Kotlin models, repository interfaces, and use cases
└── ui
    ├── auth        Login, Sign Up, Email Verification, AuthViewModel, and auth components
    ├── home        Home dashboard, active Workout screen, ActiveWorkoutManager, ExercisePicker, media helper
    ├── library     Exercise Library, search & muscle filters, detail & custom-exercise sheets, LibraryViewModel
    ├── stats       Training volume charts and muscle-group progress
    ├── account     Profile, persistent preferences, recorded workout videos, AccountViewModel
    ├── components  Shared Material 3 components (cards, inputs, buttons, search bar, segmented controls)
    ├── navigation  Bottom navigation bar, auth-aware routing, and password-reset deep link dialog
    └── theme       Dark Material 3 palette, typography, and spacing tokens
```

The `domain` layer has no dependency on Android, Room, or Supabase. Local storage is the primary source of truth, and Supabase keeps each user's workout history backed up in the cloud.

## Diagrams

### User flow

```mermaid
flowchart TD
    A(["Open app"]) --> B{"Signed in?"}
    B -- No --> C["Login or Sign up"]
    C -- "Forgot password" --> FP["Reset email -> New password"]
    FP --> C
    C --> D{"Email confirmed?"}
    D -- No --> E["Verify email (8-digit OTP)"]
    E --> C
    D -- Yes --> F["Home"]
    B -- Yes --> F

    F --> L["Library (search, filter, details, add custom)"]
    F --> S["Stats (week / month / 3 months)"]
    F --> AC["Account (profile, settings, recorded videos)"]
    F --> G["Start workout"]

    G --> H["Pick exercise from Library"]
    H --> I["Log sets & optionally record video"]
    I --> J{"More exercises?"}
    J -- Yes --> H
    J -- No --> K["Finish"]
    K --> R["Save to Room (PENDING)"]
    R --> SY["Sync with Supabase (push & pull)"]
    SY --> S
```

### Data model

The phone stores exercises, workout sessions, sets, video references, and user preferences. Supabase stores each user's workout sessions and sets (see [`supabase_schema.sql`](supabase_schema.sql)).

```mermaid
erDiagram
    AUTH_USER ||--o{ WORKOUT_SESSION : performs
    AUTH_USER ||--o{ WORKOUT_VIDEO : records
    WORKOUT_SESSION ||--|{ WORKOUT_SET : contains
    EXERCISE ||--o{ WORKOUT_SET : "referenced by id"
    EXERCISE ||--o{ EXERCISE_MUSCLE : targets

    AUTH_USER {
        uuid id PK
        string email
    }
    WORKOUT_SESSION {
        text id PK
        uuid user_id FK
        text title
        timestamptz started_at
        int duration_min
        text custom_highlight_text
        text rpe_text
        timestamptz updated_at
    }
    WORKOUT_SET {
        text id PK
        text session_id FK
        text exercise_id
        text exercise_name
        int set_number
        double weight_kg
        int reps
        bool is_pr
        timestamptz created_at
        timestamptz updated_at
    }
    EXERCISE {
        string id PK
        string name
        string category
        string level
        string equipment
        bool is_custom
    }
    EXERCISE_MUSCLE {
        string exercise_id FK
        string muscle
        bool is_primary
    }
    WORKOUT_VIDEO {
        string id PK
        string owner_user_id FK
        string exercise_name
        string video_uri
        long created_at
    }
```

> Locally, Room also tracks `syncStatus` (`PENDING` / `SYNCED`) and `ownerUserId` on `workout_sessions` to power background synchronization.

### Data flow

```mermaid
flowchart LR
    U["User"]
    SA["Supabase Auth"]
    PG[("Supabase Postgres<br/>RLS per user")]
    AS[["exercises.json<br/>app assets"]]
    MS[("MediaStore Gallery<br/>Movies/IronWill")]

    P1("Auth")
    P2("Library")
    P3("Workout logging")
    P4("Stats")
    P5("Sync - WorkManager")
    P6("Account & Settings")

    D1[("Room: exercises, muscles")]
    D2[("Room: sessions, sets")]
    D3[("Room: workout_videos")]
    D4[("SharedPreferences: settings")]

    U -- "email / OTP / Google" --> P1
    P1 <--> SA
    AS -- "first launch import" --> D1
    U -- "search, filter, add custom" --> P2
    D1 <--> P2
    P2 -- "pick exercise" --> P3
    U -- "log sets" --> P3
    P3 -- "record video" --> MS
    P3 -- "save URI" --> D3
    P3 -- "save PENDING" --> D2
    D2 --> P4
    P4 -- "charts" --> U
    D2 <-- "push / pull" --> P5
    P5 <--> PG
    D3 --> P6
    D4 <--> P6
    D4 --> P3
```

## Run It Yourself

**Requirements:** Android Studio, JDK, and a free Supabase project. A Google Cloud Web Client ID is optional (needed only for Google Sign-In).

**1. Clone the repository**
```bash
git clone https://github.com/shinnoxi/IronWill.git
```

**2. Configure `local.properties`** in the project root (git-ignored):
```properties
SUPABASE_URL=https://YOUR-PROJECT-REF.supabase.co
SUPABASE_ANON_KEY=YOUR_SUPABASE_PUBLISHABLE_KEY
GOOGLE_WEB_CLIENT_ID=YOUR_GOOGLE_WEB_CLIENT_ID
```
Use the **publishable** key (`sb_publishable_...`). Never commit a `secret` or `service_role` key to the repository.

**3. Set up Supabase**
1. In **Authentication > Sign In / Providers**, enable **Email** (with **Confirm email** on) and **Google** if needed.
   - For Google Sign-In, create an **Android OAuth Client ID** with package `com.example.ironwill` and your keystore **SHA-1** in the same Google Cloud project as `GOOGLE_WEB_CLIENT_ID`.
2. In **Authentication > Emails > Templates > Confirm sign up**, include `{{ .Token }}` so users receive an 8-digit verification code.
3. In **Authentication > URL Configuration > Redirect URLs**, add `ironwill://reset-password`.
4. In the **SQL Editor**, run [`supabase_schema.sql`](supabase_schema.sql) to create `workout_sessions`, `workout_sets`, indexes, and Row Level Security policies.

> Supabase's built-in email sender is limited to 2 emails/hour. Configure a custom SMTP provider (in **Authentication > Emails > SMTP Settings**) for regular usage.

**4. Build and run**

Open the project in Android Studio, let Gradle sync, and run the `app` configuration on a device or emulator.

## About

IronWill started as a Mobile Application Development course project and evolved into a full offline-first Android app backed by Supabase.
