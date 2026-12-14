# IronWill – Workout Tracker: System Design Diagrams

This document collects the main design diagrams of the **IronWill** workout tracking app (Firebase Auth/DB + external Exercise API).

## Table of Contents

1. [Activity Diagram](#1-activity-diagram)
2. [Entity Relationship Diagram (ERD)](#2-entity-relationship-diagram-erd)
3. [Data Flow Diagram – Level 1](#3-data-flow-diagram--level-1)
4. [Class Diagram](#4-class-diagram)
5. [CPM Network Diagram](#5-cpm-network-diagram)
6. [Context Diagram (DFD Level 0)](#6-context-diagram-dfd-level-0)
7. [Gantt Chart](#7-gantt-chart)

---

## 1. Activity Diagram

Describes the main user flow: login, logging a workout, and viewing stats.

```mermaid
flowchart TD
    S(("●")) --> A["Open the app"]
    A --> B["Enter email & password"]
    B --> C{"Valid credentials?"}
    C -- No --> E["Show error"]
    E --> B
    C -- Yes --> D["Home screen"]
    D --> F["Tap Start Empty Workout"]
    F --> G["Pick exercise (Library)"]
    G --> H["Log set (reps, weight)"]
    H --> I{"More sets?"}
    I -- Yes --> H
    I -- No --> J["Finish workout"]
    J --> K["Save session to Firebase"]
    K --> L["View stats"]
    L --> Z((("●")))
```

---

## 2. Entity Relationship Diagram (ERD)

```mermaid
erDiagram
    USER ||--o{ WORKOUT_SESSION : performs
    WORKOUT_SESSION ||--|{ WORKOUT_SET : contains
    EXERCISE ||--o{ WORKOUT_SET : "used in"

    USER {
        string user_id PK
        string name
        string email
        date created_at
    }
    WORKOUT_SESSION {
        string session_id PK
        string user_id FK
        string title
        datetime started_at
        int duration_min
    }
    EXERCISE {
        string exercise_id PK
        string name
        string muscle_group
        string equipment
    }
    WORKOUT_SET {
        string set_id PK
        string session_id FK
        string exercise_id FK
        int set_number
        int reps
        float weight_kg
    }
```

**Relationships**

| Relationship | Cardinality | Meaning |
|---|---|---|
| USER – WORKOUT_SESSION | 1 to 0..* | A user performs many sessions |
| WORKOUT_SESSION – WORKOUT_SET | 1 to 1..* | A session contains at least one set |
| EXERCISE – WORKOUT_SET | 1 to 0..* | An exercise is used in many sets |

---

## 3. Data Flow Diagram – Level 1

```mermaid
flowchart LR
    U["User"]
    FB["Firebase<br/>Auth / DB"]
    API["Exercise API"]

    P1("1.0 Auth")
    P2("2.0 Manage Workouts")
    P3("3.0 Browse Library")
    P4("4.0 View Stats")

    D1[("D1 Workouts")]
    D2[("D2 Stats")]

    U -- "Login credentials" --> P1
    P1 -- "Login status" --> U
    P1 -- "Sign-in request" --> FB
    FB -- "Auth result" --> P1

    U -- "Workout entries" --> P2
    P2 -- "Workout summary" --> U
    P2 -- "Workout data" --> FB
    FB -- "Saved data" --> P2
    P2 -- "Save session" --> D1
    P2 -- "Session totals" --> D2

    D1 -- "Workout history" --> P4
    D2 -- "Stored stats" --> P4
    U -- "Stats request" --> P4
    P4 -- "Stats & charts" --> U

    U -- "Search / filter" --> P3
    P3 -- "Exercise list" --> U
    P3 -- "Exercise query" --> API
    API -- "Exercise details" --> P3
```

**Legend:** rounded = Process · rectangle = External entity · cylinder = Data store

---

## 4. Class Diagram

```mermaid
classDiagram
    class User {
        +String userId
        +String name
        +String email
        +Long createdAt
    }
    class WorkoutSession {
        +String sessionId
        +String userId
        +String title
        +Long startedAt
        +Int durationMin
        +totalVolume() Double
    }
    class WorkoutSet {
        +String setId
        +String sessionId
        +String exerciseId
        +Int setNumber
        +Int reps
        +Double weightKg
        +volume() Double
    }
    class Exercise {
        +String exerciseId
        +String name
        +String muscleGroup
        +String equipment
    }
    class AuthRepository {
        +signUp(email, password) User
        +signIn(email, password) User
        +signOut() Unit
        +getCurrentUser() User
    }
    class WorkoutRepository {
        +saveSession(session, sets) Unit
        +getSessions(userId) List~WorkoutSession~
        +getSets(sessionId) List~WorkoutSet~
        +getStats(userId) Map
    }
    class ExerciseRepository {
        +getAll() List~Exercise~
        +search(query) List~Exercise~
        +getById(id) Exercise
    }

    User "1" --> "*" WorkoutSession : performs
    WorkoutSession "1" *-- "1..*" WorkoutSet : contains
    WorkoutSet "*" --> "1" Exercise : uses

    AuthRepository ..> User
    WorkoutRepository ..> WorkoutSession
    WorkoutRepository ..> WorkoutSet
    ExerciseRepository ..> Exercise
```

---

## 5. CPM Network Diagram

```mermaid
flowchart LR
    A["Analysis<br/>2w · slack 0<br/>ES 0 / EF 2<br/>LS 0 / LF 2"]
    B["Design<br/>2w · slack 0<br/>ES 2 / EF 4<br/>LS 2 / LF 4"]
    C["UI<br/>5w · slack 0<br/>ES 4 / EF 9<br/>LS 4 / LF 9"]
    D["Auth<br/>2w · slack 1<br/>ES 4 / EF 6<br/>LS 5 / LF 7"]
    E["DB / API<br/>2w · slack 1<br/>ES 6 / EF 8<br/>LS 7 / LF 9"]
    F["Testing<br/>3w · slack 0<br/>ES 9 / EF 12<br/>LS 9 / LF 12"]

    A --> B --> C --> F
    B --> D --> E --> F

    style A fill:#fbeae5,stroke:#c8553d
    style B fill:#fbeae5,stroke:#c8553d
    style C fill:#fbeae5,stroke:#c8553d
    style F fill:#fbeae5,stroke:#c8553d
```

| Task | Duration | ES | EF | LS | LF | Slack | Critical |
|---|---|---|---|---|---|---|---|
| Analysis | 2w | 0 | 2 | 0 | 2 | 0 | Yes |
| Design | 2w | 2 | 4 | 2 | 4 | 0 | Yes |
| UI | 5w | 4 | 9 | 4 | 9 | 0 | Yes |
| Auth | 2w | 4 | 6 | 5 | 7 | 1 | No |
| DB / API | 2w | 6 | 8 | 7 | 9 | 1 | No |
| Testing | 3w | 9 | 12 | 9 | 12 | 0 | Yes |

**Critical path:** Analysis → Design → UI → Testing = **12 weeks**.

---

## 6. Context Diagram (DFD Level 0)

```mermaid
flowchart TB
    FB["Firebase<br/>Auth / DB"]
    API["Exercise API"]
    U["User"]
    SYS(("IronWill System<br/>Process 0"))

    U -- "Login, workout data" --> SYS
    SYS -- "Stats & exercises" --> U
    SYS -- "Sign-in, workout data" --> FB
    FB -- "Auth result, saved data" --> SYS
    SYS -- "Exercise search query" --> API
    API -- "Exercise details" --> SYS
```

---

## 7. Gantt Chart

| Task | Phase | W1 | W2 | W3 | W4 | W5 | W6 | W7 | W8 | W9 | W10 | W11 | W12 |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Analysis | Planning | ██ | ██ | | | | | | | | | | |
| Design | Planning | | | ██ | ██ | | | | | | | | |
| Auth (Firebase) | Development | | | | | ██ | ██ | | | | | | |
| UI (4 screens) | Development | | | | | ██ | ██ | ██ | ██ | ██ | | | |
| Database / API | Development | | | | | | | ██ | ██ | | | | |
| Testing | Testing | | | | | | | | | | ██ | ██ | ██ |

**Phases:** Planning (Wk 1–4) · Development (Wk 5–9) · Testing (Wk 10–12)
