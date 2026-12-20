# IronWill
 
IronWill is an Android workout tracker. Log your sets, search a library of 800+ exercises, and follow your training volume over time. It works offline and backs up your workouts to the cloud.
 
## Features
 
- **Sign in:** Email and password, or Google. Includes email verification.
- **Exercise library:** 800+ exercises. Search by name and filter by muscle group.
- **Workout logging:** Pick exercises from the library, log weight and reps for each set, and use the rest timer. Only the sets you mark as done are saved.
- **Stats:** See your training volume by week, month, or 3 months, with a muscle group breakdown.
- **Cloud backup:** Workouts are saved on the phone first, then uploaded to Supabase in the background when you are online.
- **Account:** Profile, preferences, and sign out.
 
## Built With
 
- **App:** Kotlin, Jetpack Compose, Material 3
- **Architecture:** MVVM and Clean Architecture (`data`, `domain`, `ui`)
- **Local database:** Room, with migrations
- **Backend:** Supabase (Auth and Postgres with Row Level Security)
- **Background work:** WorkManager
- **Exercise data:** [free-exercise-db](https://github.com/yuhonas/free-exercise-db) (public domain)
- **Design:** [Figma](https://www.figma.com/design/Rb8rkhiV3k6RwGsSD9FVMz/IronWill?node-id=0-1&t=JFJyvDJDhhc3uHHD-1)
- **Minimum Android version:** 7.0 (API 24)
 
## How It Is Organized
 
```
app/src/main/java/com/example/ironwill
├── data      Room database, Supabase client, repositories, sync worker
├── domain    Models, repository interfaces, use cases
└── ui        Screens (auth, home, library, stats, account), shared components, navigation, theme
```
 
The `domain` layer does not depend on Android, Room, or Supabase. The phone's database is the main source of truth, and Supabase is a backup copy.
 
## Diagrams
 
### User flow
 
```mermaid
flowchart TD
    A(["Open app"]) --> B{"Signed in?"}
    B -- No --> C["Login or Sign up"]
    C --> D{"Email confirmed?"}
    D -- No --> E["Verify email screen"]
    E --> C
    D -- Yes --> F["Home"]
    B -- Yes --> F
    F --> G["Start workout"]
    G --> H["Pick exercise from Library"]
    H --> I["Log sets and mark them done"]
    I --> J{"More exercises?"}
    J -- Yes --> H
    J -- No --> K["Finish"]
    K --> L["Save to the phone as PENDING"]
    L --> M["Upload to Supabase when online"]
    M --> N["Stats updated"]
```
 
### Data model
 
The phone stores everything. Supabase stores each user's workouts only. The exercise list lives in the app, so the cloud keeps just the exercise id as text.
 
```mermaid
erDiagram
    AUTH_USER ||--o{ WORKOUT_SESSION : performs
    WORKOUT_SESSION ||--|{ WORKOUT_SET : contains
    EXERCISE ||--o{ WORKOUT_SET : "referenced by id"
    EXERCISE ||--o{ EXERCISE_MUSCLE : targets
 
    AUTH_USER {
        uuid id PK
        string email
    }
    WORKOUT_SESSION {
        uuid id PK
        uuid user_id FK
        string title
        datetime started_at
        int duration_min
        datetime updated_at
    }
    WORKOUT_SET {
        uuid id PK
        uuid session_id FK
        string exercise_id
        string exercise_name
        int set_number
        float weight_kg
        int reps
        bool is_pr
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
```
 
### Data flow
 
```mermaid
flowchart LR
    U["User"]
    SA["Supabase Auth"]
    PG[("Supabase Postgres<br/>RLS per user")]
    AS[["exercises.json<br/>app assets"]]
 
    P1("Auth")
    P2("Library")
    P3("Workout logging")
    P4("Stats")
    P5("Sync - WorkManager")
 
    D1[("Room: exercises, muscles")]
    D2[("Room: sessions, sets")]
 
    U -- "email or Google" --> P1
    P1 <--> SA
    AS -- "first launch import" --> D1
    U -- "search, filter" --> P2
    D1 --> P2
    P2 -- "pick exercise" --> P3
    U -- "log sets" --> P3
    P3 -- "finished workout PENDING" --> D2
    D2 --> P4
    P4 -- "charts" --> U
    D2 -- "pending sessions" --> P5
    P5 -- "upsert" --> PG
```
 
## Run It Yourself
 
**You need:** Android Studio and a free Supabase project. A Google Cloud Web client ID is optional (only for Google sign-in).
 
**1. Clone**
```bash
git clone https://github.com/shinnoxi/IronWill.git
```
 
**2. Add your keys** to `local.properties` in the project root. This file is git-ignored, so never commit it.
```properties
SUPABASE_URL=https://YOUR-PROJECT-REF.supabase.co
SUPABASE_ANON_KEY=YOUR_SUPABASE_PUBLISHABLE_KEY
GOOGLE_WEB_CLIENT_ID=YOUR_GOOGLE_WEB_CLIENT_ID
```
Use the **publishable** key (`sb_publishable_...`). It is safe in the app because every table has Row Level Security. Never put a `secret` or `service_role` key in the app or the repository.
 
**3. Set up Supabase**
1. In **Authentication > Sign In / Providers**, enable Email (and Google if you want it).
2. In **Authentication > URL Configuration**, set the Site URL to a real https page.
3. In the **SQL Editor**, run the script below.
 
> Supabase's built-in email service is only for testing (2 emails per hour, team members only). Use a custom SMTP provider for real users.
 
<details>
<summary>Supabase tables and security rules</summary>
 
```sql
create table public.workout_sessions (
  id uuid primary key,
  user_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
  title text not null,
  started_at timestamptz not null,
  duration_min int not null check (duration_min >= 0),
  custom_highlight_text text,
  rpe_text text,
  updated_at timestamptz not null default now()
);
 
create table public.workout_sets (
  id uuid primary key,
  user_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
  session_id uuid not null references public.workout_sessions(id) on delete cascade,
  exercise_id text,
  exercise_name text not null,
  set_number int not null check (set_number > 0),
  weight_kg numeric(6,2) not null check (weight_kg >= 0),
  reps int not null check (reps > 0),
  is_pr boolean not null default false,
  created_at timestamptz not null,
  updated_at timestamptz not null default now()
);
 
create index on public.workout_sets (session_id);
create index on public.workout_sets (user_id, exercise_id);
 
alter table public.workout_sessions enable row level security;
alter table public.workout_sets enable row level security;
 
-- Each signed-in user can read and write only their own rows.
create policy "own sessions" on public.workout_sessions
  for all to authenticated
  using (user_id = (select auth.uid()))
  with check (user_id = (select auth.uid()));
 
create policy "own sets" on public.workout_sets
  for all to authenticated
  using (user_id = (select auth.uid()))
  with check (user_id = (select auth.uid()));
```
 
</details>
 
**4. Run.** Open the project in Android Studio, wait for Gradle to sync, and run the `app` configuration.
 
## About
 
Started as a Mobile Application Development course project and extended into a portfolio project focused on offline-first design and a secure Supabase backend.
 
