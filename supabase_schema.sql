-- IronWill Supabase Schema & Row Level Security (RLS)
-- Run this in Supabase Dashboard -> SQL Editor

create table if not exists public.workout_sessions (
    id text primary key,
    user_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
    title text not null,
    started_at timestamptz not null,
    duration_min integer not null,
    custom_highlight_text text,
    rpe_text text,
    updated_at timestamptz not null default now()
);

create table if not exists public.workout_sets (
    id text primary key,
    session_id text not null references public.workout_sessions(id) on delete cascade,
    exercise_id text,
    exercise_name text not null,
    set_number integer not null,
    weight_kg double precision not null,
    reps integer not null,
    is_pr boolean not null default false,
    created_at timestamptz not null,
    updated_at timestamptz not null default now()
);

create index if not exists idx_workout_sessions_user_id on public.workout_sessions(user_id);
create index if not exists idx_workout_sets_session_id on public.workout_sets(session_id);

alter table public.workout_sessions enable row level security;
alter table public.workout_sets enable row level security;


-- Policies for workout_sessions
drop policy if exists "Users can manage own workout sessions" on public.workout_sessions;
create policy "Users can manage own workout sessions"
    on public.workout_sessions
    for all
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);

-- Policies for workout_sets (scoped via parent session's user_id)
drop policy if exists "Users can manage own workout sets" on public.workout_sets;
create policy "Users can manage own workout sets"
    on public.workout_sets
    for all
    using (
        exists (
            select 1 from public.workout_sessions s
            where s.id = workout_sets.session_id
              and s.user_id = auth.uid()
        )
    )
    with check (
        exists (
            select 1 from public.workout_sessions s
            where s.id = workout_sets.session_id
              and s.user_id = auth.uid()
        )
    );

-- ============================================================================
-- IronWill Supabase Schema & Row Level Security (RLS)
-- ============================================================================
-- الغرض من الملف:
--   1. إنشاء جدولَي `workout_sessions` (جلسات التمرين) و `workout_sets` (المجموعات)
--      وربط كل جلسة بالمستخدم (`user_id` -> `auth.users`) مع حذف المجموعات تلقائياً
--      عند حذف الجلسة (`ON DELETE CASCADE`).
--   2. إنشاء Indexes على `user_id` و `session_id` لتسريع الاستعلامات والمزامنة.
--   3. تفعيل Row Level Security (RLS) لضمان أن كل مستخدم يستطيع فقط قراءة
--      وتعديل وحذف بياناته الخاصة (`auth.uid() = user_id`).
--
-- طريقة الاستخدام:
--   انسخ محتوى الملف وشغّله مرة واحدة داخل: Supabase Dashboard -> SQL Editor.
-- ============================================================================