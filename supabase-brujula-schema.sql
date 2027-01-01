-- ============================================================================
-- Brújula (Panel 360) — Tablas ligeras para Hogar 360 y Plan de Entreno Garmin
-- Ejecuta este script una sola vez en el SQL Editor de tu Supabase:
--   https://supabase.com/dashboard/project/ocfsazmkorifqvhtnuoo/sql/new
-- ============================================================================

-- 1. Vencimientos, suscripciones y avisos de Hogar 360
create table if not exists public.hogar_vencimientos (
    id bigint generated always as identity primary key,
    titulo text not null,
    fecha_vencimiento date not null,
    categoria text not null default 'Suscripción',
    importe numeric(10,2),
    periodicidad text not null default 'puntual', -- puntual | mensual | bimestral | anual
    notas text not null default '',
    completado boolean not null default false,
    created_at timestamptz not null default timezone('utc', now()),
    updated_at timestamptz not null default timezone('utc', now())
);

create index if not exists idx_hogar_vencimientos_fecha
    on public.hogar_vencimientos (completado, fecha_vencimiento);

alter table public.hogar_vencimientos enable row level security;

drop policy if exists "hogar_vencimientos_all_anon" on public.hogar_vencimientos;
create policy "hogar_vencimientos_all_anon"
    on public.hogar_vencimientos
    for all
    to anon, authenticated
    using (true)
    with check (true);

-- 2. Plan de entrenamientos programados (Garmin Coach / sistema híbrido semanal)
create table if not exists public.salud_garmin_plan (
    id bigint generated always as identity primary key,
    fecha date not null,
    hora text not null default '07:30',
    titulo text not null,
    tipo text not null default 'garmin_coach',
    duracion_min integer,
    notas text not null default '',
    completado boolean not null default false,
    created_at timestamptz not null default timezone('utc', now())
);

create index if not exists idx_salud_garmin_plan_fecha
    on public.salud_garmin_plan (fecha);

alter table public.salud_garmin_plan enable row level security;

drop policy if exists "salud_garmin_plan_all_anon" on public.salud_garmin_plan;
create policy "salud_garmin_plan_all_anon"
    on public.salud_garmin_plan
    for all
    to anon, authenticated
    using (true)
    with check (true);
