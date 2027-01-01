# Brújula · Panel 360 (Android Widget + App)

Widget de pantalla completa para Android y app ligera que unifica tu vida personal en 3 pilares y una agenda diaria:

1. **Salud 360** → Salud Miquel (Garmin, Nutrición, 5 Pilares) + atajo directo a **Snacks** (`Movement_Snacks`)
2. **Academia 360** → Mis Estudios (UNED AEF + MB-820) + atajo directo a **Biblioteca** (`mi-biblioteca` / APK nativa)
3. **Hogar 360** → Finanzas, Vencimientos/Suscripciones + atajo a **Agua**

## Agenda Unificada de Hoy
- **Garmin** (verde): entrenos programados (`salud_garmin_plan`) y actividades del día (`salud_garmin_actividades`) desde Supabase.
- **Google Calendar** (azul): eventos de hoy leídos directamente del calendario sincronizado de tu Android (`READ_CALENDAR`).
- **Estudios** (morado): bloques activos del día desde `estudios_sesiones` en Supabase.
- **Hogar 360** (ámbar): suscripciones y vencimientos próximos (14 días) desde `hogar_vencimientos` en Supabase.

## Descarga directa de la APK
Cuando el workflow de GitHub Actions termine, descarga siempre la última versión en:
`https://github.com/MiquelAngelRibas/brujula/releases/latest/download/Brujula.apk`

## Instalación rápida en el móvil
1. Instala `Brujula.apk`.
2. Ábrela una vez y pulsa **Activar** en *Conectar Google Calendar*.
3. Mantén pulsada una pantalla vacía de tu móvil → **Widgets** → **Brújula · Panel 360** y estíralo a pantalla completa.
