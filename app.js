(function () {
  const SUPABASE_URL = "https://ocfsazmkorifqvhtnuoo.supabase.co";
  const SUPABASE_KEY = "sb_publishable_UuPnFxL4cas-Pa0C5q4d2Q_aagSGsA-";
  const HEADERS = {
    apikey: SUPABASE_KEY,
    Authorization: "Bearer " + SUPABASE_KEY,
    "Content-Type": "application/json"
  };

  let config = {
    pillars: {
      salud: { title: "Salud 360", url: "https://miquelangelribas.github.io/salud-miquel-android/", chipLabel: "Snacks →", chipUrl: "https://miquelangelribas.github.io/Movement_Snacks/" },
      academia: { title: "Academia 360", url: "https://miquelangelribas.github.io/mi-estudio/", chipLabel: "Biblioteca →", chipUrl: "https://miquelangelribas.github.io/mi-biblioteca/" },
      hogar: { title: "Hogar 360", url: "#hogar", chipLabel: "Agua →", chipUrl: "#agua" }
    }
  };

  const native = window.BrujulaNative || null;

  function todayIso(offsetDays = 0) {
    const d = new Date();
    d.setDate(d.getDate() + offsetDays);
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, "0");
    const day = String(d.getDate()).padStart(2, "0");
    return `${y}-${m}-${day}`;
  }

  function formatSpanishDate() {
    const raw = new Intl.DateTimeFormat("es-ES", { weekday: "long", day: "numeric", month: "long" }).format(new Date());
    return raw.charAt(0).toUpperCase() + raw.slice(1);
  }

  function getTheme() {
    if (native && native.getThemeMode) return native.getThemeMode();
    return localStorage.getItem("brujula_theme") || "auto";
  }

  function applyTheme() {
    const mode = getTheme();
    const prefersLight = window.matchMedia && window.matchMedia("(prefers-color-scheme: light)").matches;
    const isLight = mode === "light" || (mode === "auto" && prefersLight);
    document.body.classList.toggle("light", isLight);
    const label = mode === "dark" ? "Oscuro" : mode === "light" ? "Claro" : "Auto";
    document.getElementById("btnTheme").textContent = "Tema: " + label;
  }

  function cycleTheme() {
    const order = ["auto", "light", "dark"];
    const next = order[(order.indexOf(getTheme()) + 1) % order.length];
    if (native && native.setThemeMode) native.setThemeMode(next);
    else localStorage.setItem("brujula_theme", next);
    applyTheme();
  }

  function getAgendaMode() {
    if (native && native.getAgendaMode) return native.getAgendaMode();
    return localStorage.getItem("brujula_agenda_mode") || "today";
  }

  function updateAgendaLabels() {
    const week = getAgendaMode() === "week";
    document.getElementById("btnAgendaMode").textContent = week ? "Agenda: 7 días" : "Agenda: Hoy";
    document.getElementById("agendaLabel").textContent = week ? "Agenda · Próximos 7 días" : "Agenda unificada de hoy";
  }

  function toggleAgendaMode() {
    const next = getAgendaMode() === "week" ? "today" : "week";
    if (native && native.setAgendaMode) native.setAgendaMode(next);
    else localStorage.setItem("brujula_agenda_mode", next);
    updateAgendaLabels();
    loadAll();
  }

  function openTarget(target, fallbackUrl) {
    if (target === "hogar" || target === "agua") {
      document.getElementById("hogarSection").scrollIntoView({ behavior: "smooth" });
      return;
    }
    if (native && native.openTarget) {
      native.openTarget(target);
      return;
    }
    if (fallbackUrl) window.open(fallbackUrl, "_blank");
  }

  async function sbGet(path) {
    try {
      const r = await fetch(SUPABASE_URL + path, { headers: HEADERS });
      if (!r.ok) return [];
      return await r.json();
    } catch {
      return [];
    }
  }

  async function loadConfig() {
    try {
      const r = await fetch("widget-config.json?t=" + Date.now());
      if (r.ok) config = await r.json();
    } catch {}
    document.getElementById("titleSalud").textContent = config.pillars.salud.title;
    document.getElementById("chipSnacks").textContent = config.pillars.salud.chipLabel;
    document.getElementById("titleAcademia").textContent = config.pillars.academia.title;
    document.getElementById("chipBiblioteca").textContent = config.pillars.academia.chipLabel;
    document.getElementById("titleHogar").textContent = config.pillars.hogar.title;
    document.getElementById("chipAgua").textContent = config.pillars.hogar.chipLabel;
  }

  async function loadHogarList() {
    const list = await sbGet("/rest/v1/hogar_vencimientos?completado=eq.false&order=fecha_vencimiento.asc&limit=15");
    const box = document.getElementById("hogarList");
    if (!list.length) {
      box.innerHTML = '<div class="muted-note">Sin avisos pendientes. Añade abajo tu primera suscripción o vencimiento.</div>';
      return list;
    }
    box.innerHTML = "";
    list.forEach((v) => {
      const row = document.createElement("div");
      row.className = "hogar-item";
      row.innerHTML = `
        <div>
          <div style="font-weight:700;font-size:15px;">${escapeHtml(v.titulo)}</div>
          <div class="muted-note">${escapeHtml(v.fecha_vencimiento)} · ${escapeHtml(v.categoria || "Hogar")}</div>
        </div>
        <button class="pill" data-id="${v.id}">✓</button>
      `;
      row.querySelector("button").addEventListener("click", async () => {
        await fetch(`${SUPABASE_URL}/rest/v1/hogar_vencimientos?id=eq.${v.id}`, {
          method: "PATCH",
          headers: HEADERS,
          body: JSON.stringify({ completado: true })
        });
        if (native && native.refreshWidget) native.refreshWidget();
        loadAll();
      });
      box.appendChild(row);
    });
    return list;
  }

  function escapeHtml(s) {
    return String(s || "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  }

  async function loadAll() {
    document.getElementById("dateTitle").textContent = formatSpanishDate();
    applyTheme();
    updateAgendaLabels();
    await loadConfig();

    const banner = document.getElementById("calendarBanner");
    if (native && native.hasCalendarPermission && !native.hasCalendarPermission()) {
      banner.classList.add("visible");
    } else {
      banner.classList.remove("visible");
    }

    // Si corre dentro de la APK, usamos la snapshot unificada (incluye Calendar nativo deduplicado)
    if (native && native.getSnapshotJson) {
      try {
        const snap = JSON.parse(native.getSnapshotJson());
        renderSnapshot(snap);
      } catch {}
    } else {
      // Modo navegador web puro (PC / Bigme)
      const today = todayIso(0);
      const [diario, sesiones, vencs] = await Promise.all([
        sbGet("/rest/v1/salud_garmin_diario?order=fecha.desc&limit=1"),
        sbGet(`/rest/v1/estudios_sesiones?fecha_inicio=lte.${today}&fecha_fin=gte.${today}&order=orden.asc`),
        sbGet(`/rest/v1/hogar_vencimientos?completado=eq.false&fecha_vencimiento=lte.${todayIso(14)}&order=fecha_vencimiento.asc`)
      ]);
      const d = diario[0];
      const saludSub = d ? `BB ${d.body_battery_max ?? "-"} · FC ${d.fc_reposo ?? "-"}` : "Garmin · Nutrición · 5 Pilares";
      const agenda = [];
      sesiones.forEach((s) => agenda.push({ category: "estudio", meta: `Hoy · ${(s.curso_id || "Estudio").toUpperCase()}`, title: s.titulo, target: "academia" }));
      vencs.forEach((v) => agenda.push({ category: "hogar", meta: `${v.fecha_vencimiento} · ${v.categoria || "Hogar"}`, title: v.titulo, target: "hogar" }));
      renderSnapshot({
        saludSubtitle: saludSub,
        academiaSubtitle: sesiones[0] ? `Hoy: ${sesiones[0].etiqueta}` : "UNED AEF · MB-820",
        hogarSubtitle: vencs.length ? `${vencs.length} aviso(s) próximos · Finanzas` : "Finanzas · Vencimientos",
        briefing: `• Salud 360: ${saludSub}\n• Academia 360: ${sesiones.length} bloque(s) activos\n• Hogar 360: ${vencs.length} aviso(s) próximos`,
        agenda
      });
    }

    await loadHogarList();
  }

  function renderSnapshot(snap) {
    if (!snap) return;
    document.getElementById("subSalud").textContent = snap.saludSubtitle || "Garmin · Nutrición · 5 Pilares";
    document.getElementById("subAcademia").textContent = snap.academiaSubtitle || "UNED AEF · MB-820";
    document.getElementById("subHogar").textContent = snap.hogarSubtitle || "Finanzas · Vencimientos";
    document.getElementById("briefingText").textContent = snap.briefing || "Todo sincronizado.";

    const container = document.getElementById("agendaContainer");
    const items = snap.agenda || [];
    if (!items.length) {
      container.innerHTML = '<div class="muted-note">Sin eventos pendientes en este periodo.</div>';
      return;
    }
    container.innerHTML = "";
    items.forEach((item) => {
      const row = document.createElement("div");
      row.className = "agenda-row";
      row.innerHTML = `
        <div class="bar ${escapeHtml(item.category || "calendar")}"></div>
        <div>
          <div class="agenda-meta">${escapeHtml(item.meta)}</div>
          <div class="agenda-title">${escapeHtml(item.title)}</div>
        </div>
      `;
      row.addEventListener("click", () => openTarget(item.target));
      container.appendChild(row);
    });
  }

  window.onBrujulaNativeUpdated = function () {
    loadAll();
  };

  // Eventos UI
  document.getElementById("inpFecha").value = todayIso(0);
  document.getElementById("btnSync").addEventListener("click", () => {
    if (native && native.refreshWidget) native.refreshWidget();
    loadAll();
  });
  document.getElementById("btnTheme").addEventListener("click", cycleTheme);
  document.getElementById("btnAgendaMode").addEventListener("click", toggleAgendaMode);
  document.getElementById("btnCalendars").addEventListener("click", () => {
    if (native && native.openCalendarPicker) native.openCalendarPicker();
    else alert("El filtro de calendarios funciona dentro de la app Android Brújula.");
  });
  document.getElementById("btnGrantCal").addEventListener("click", () => {
    if (native && native.requestCalendarPermission) native.requestCalendarPermission();
  });

  document.getElementById("pillarSalud").addEventListener("click", () => openTarget("salud", config.pillars.salud.url));
  document.getElementById("chipSnacks").addEventListener("click", (e) => { e.stopPropagation(); openTarget("snacks", config.pillars.salud.chipUrl); });
  document.getElementById("pillarAcademia").addEventListener("click", () => openTarget("academia", config.pillars.academia.url));
  document.getElementById("chipBiblioteca").addEventListener("click", (e) => { e.stopPropagation(); openTarget("biblioteca", config.pillars.academia.chipUrl); });
  document.getElementById("pillarHogar").addEventListener("click", () => openTarget("hogar", config.pillars.hogar.url));
  document.getElementById("chipAgua").addEventListener("click", (e) => { e.stopPropagation(); openTarget("agua", config.pillars.hogar.chipUrl); });

  document.getElementById("btnAddVenc").addEventListener("click", async () => {
    const titulo = document.getElementById("inpTitulo").value.trim();
    const fecha = document.getElementById("inpFecha").value;
    const categoria = document.getElementById("inpCat").value;
    if (!titulo || !fecha) return alert("Indica título y fecha");
    const r = await fetch(`${SUPABASE_URL}/rest/v1/hogar_vencimientos`, {
      method: "POST",
      headers: { ...HEADERS, Prefer: "return=minimal" },
      body: JSON.stringify({ titulo, fecha_vencimiento: fecha, categoria, completado: false })
    });
    if (r.ok) {
      document.getElementById("inpTitulo").value = "";
      if (native && native.refreshWidget) native.refreshWidget();
      loadAll();
    } else {
      alert("No se pudo guardar. Comprueba que hayas ejecutado supabase-brujula-schema.sql en Supabase.");
    }
  });

  loadAll();

  if (location.hash === "#hogar" || location.hash === "#agua") {
    setTimeout(() => document.getElementById("hogarSection").scrollIntoView({ behavior: "smooth" }), 300);
  }
})();
