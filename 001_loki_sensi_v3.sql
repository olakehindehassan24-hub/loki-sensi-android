-- Additive LOKI SENSI V3 tables. Does not modify existing Loki Store tables.
create table if not exists public.sensi_profiles (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  device_key text not null,
  device_name text not null,
  general integer not null check (general between 0 and 200),
  red_dot integer not null check (red_dot between 0 and 200),
  scope_2x integer not null check (scope_2x between 0 and 200),
  scope_4x integer not null check (scope_4x between 0 and 200),
  sniper integer not null check (sniper between 0 and 200),
  free_look integer not null check (free_look between 0 and 200),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique(user_id, device_key)
);
create table if not exists public.sensi_player_settings (
  user_id uuid primary key references auth.users(id) on delete cascade,
  display_name text,
  avatar_url text,
  dark_mode boolean not null default true,
  notifications_enabled boolean not null default true,
  updated_at timestamptz not null default now()
);
create table if not exists public.sensi_activity (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  event_type text not null,
  detail jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);
alter table public.sensi_profiles enable row level security;
alter table public.sensi_player_settings enable row level security;
alter table public.sensi_activity enable row level security;
drop policy if exists "players manage own sensitivity profiles" on public.sensi_profiles;
create policy "players manage own sensitivity profiles" on public.sensi_profiles for all to authenticated using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);
drop policy if exists "players manage own settings" on public.sensi_player_settings;
create policy "players manage own settings" on public.sensi_player_settings for all to authenticated using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);
drop policy if exists "players read own activity" on public.sensi_activity;
create policy "players read own activity" on public.sensi_activity for select to authenticated using ((select auth.uid()) = user_id);
drop policy if exists "players create own activity" on public.sensi_activity;
create policy "players create own activity" on public.sensi_activity for insert to authenticated with check ((select auth.uid()) = user_id);
grant select, insert, update, delete on public.sensi_profiles to authenticated;
grant select, insert, update, delete on public.sensi_player_settings to authenticated;
grant select, insert on public.sensi_activity to authenticated;
