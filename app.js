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
  let syncTimer = null;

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

  function nowTimeLabel() {
    return new Intl.DateTimeFormat("es-ES", { hour: "2-digit", minute: "2-digit" }).format(new Date());
  }

  function escapeHtml(s) {
    return String(s || "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  }

  // ---- Navegación Home <-> Hogar 360 ----
  function showView(name) {
    const isHogar = name === "hogar" || name === "agua";
    document.getElementById("viewHome").classList.toggle("active", !isHogar);
    document.getElementById("viewHogar").classList.toggle("active", isHogar);
    window.scrollTo(0, 0);
    if (isHogar) {
      loadHogarList();
    }
  }

  function handleHash() {
    const h = (location.hash || "").replace("#", "");
    if (h === "hogar" || h === "agua") {
      showView("hogar");
    } else {
      showView("home");
    }
  }

  // ---- Tema y Agenda ----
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
    document.getElementById("btnTheme").textContent = label;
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
    document.getElementById("btnAgendaMode").textContent = week ? "7 días" : "Hoy";
    document.getElementById("agendaLabel").textContent = week ? "Agenda · Próximos 7 días" : "Agenda unificada de hoy";
  }

  function toggleAgendaMode() {
    const next = getAgendaMode() === "week" ? "today" : "week";
    if (native && native.setAgendaMode) native.setAgendaMode(next);
    else localStorage.setItem("brujula_agenda_mode", next);
    updateAgendaLabels();
    triggerSync();
  }

  // ---- Spinner visual de Sync ----
  function setSyncing(active) {
    const btn = document.getElementById("btnSync");
    const txt = document.getElementById("syncText");
    btn.classList.toggle("syncing", active);
    btn.disabled = active;
    txt.textContent = active ? "Sincronizando..." : "Sync";
    if (!active) {
      document.getElementById("syncStatus").textContent = "Act. " + nowTimeLabel();
    }
  }

  async function triggerSync() {
    setSyncing(true);
    clearTimeout(syncTimer);
    if (native && native.refreshWidget) {
      native.refreshWidget();
      // Fallback por si el callback nativo tarda
      syncTimer = setTimeout(() => {
        loadAll().finally(() => setSyncing(false));
      }, 2200);
    } else {
      await loadAll();
      setTimeout(() => setSyncing(false), 350);
    }
  }

  // ---- Abrir destinos ----
  function openTarget(target, fallbackUrl, itemTitle) {
    // Si es un aviso de Hogar / suscripción (o Google One / vencimiento) -> abrir vista Hogar 360
    const lowTitle = String(itemTitle || "").toLowerCase();
    const isHogarItem =
      target === "hogar" ||
      target === "agua" ||
      lowTitle.includes("google one") ||
      lowTitle.includes("vencimiento") ||
      lowTitle.includes("suscripci") ||
      lowTitle.includes("renovar") ||
      lowTitle.includes("caduca");

    if (isHogarItem) {
      location.hash = "#hogar";
      showView("hogar");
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
    const list = await sbGet("/rest/v1/hogar_vencimientos?completado=eq.false&order=fecha_vencimiento.asc&limit=30");
    const box = document.getElementById("hogarList");
    const lbl = document.getElementById("hogarCountLabel");
    lbl.textContent = list.length ? `${list.length} pendiente(s)` : "Al día";

    if (!list.length) {
      box.innerHTML = '<div class="muted-note">Sin vencimientos pendientes. Añade abajo tu primera suscripción o recordatorio.</div>';
      return list;
    }
    box.innerHTML = "";
    list.forEach((v) => {
      const row = document.createElement("div");
      row.className = "hogar-item";
      row.innerHTML = `
        <div>
          <div style="font-weight:700;font-size:15.5px;">${escapeHtml(v.titulo)}</div>
          <div class="muted-note">${escapeHtml(v.fecha_vencimiento)} · ${escapeHtml(v.categoria || "Hogar")}</div>
        </div>
        <button class="pill" data-id="${v.id}" aria-label="Completar">✓</button>
      `;
      row.querySelector("button").addEventListener("click", async () => {
        await fetch(`${SUPABASE_URL}/rest/v1/hogar_vencimientos?id=eq.${v.id}`, {
          method: "PATCH",
          headers: HEADERS,
          body: JSON.stringify({ completado: true })
        });
        if (native && native.refreshWidget) native.refreshWidget();
        loadHogarList();
        loadAll();
      });
      box.appendChild(row);
    });
    return list;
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

    if (native && native.getSnapshotJson) {
      try {
        const snap = JSON.parse(native.getSnapshotJson());
        renderSnapshot(snap);
      } catch {}
    } else {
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
        agenda
      });
    }
  }

  function renderSnapshot(snap) {
    if (!snap) return;
    document.getElementById("subSalud").textContent = snap.saludSubtitle || "Garmin · Nutrición · 5 Pilares";
    document.getElementById("subAcademia").textContent = snap.academiaSubtitle || "UNED AEF · MB-820";
    document.getElementById("subHogar").textContent = snap.hogarSubtitle || "Finanzas · Vencimientos";
    if (snap.syncTime) {
      document.getElementById("syncStatus").textContent = "Act. " + snap.syncTime;
    }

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
      row.addEventListener("click", () => openTarget(item.target, null, item.title));
      container.appendChild(row);
    });
  }

  window.onBrujulaNativeUpdated = function () {
    clearTimeout(syncTimer);
    loadAll().finally(() => setSyncing(false));
  };

  // ---- Modal Configuración ----
  const modal = document.getElementById("settingsModal");
  document.getElementById("btnSettings").addEventListener("click", () => modal.classList.add("open"));
  document.getElementById("btnCloseSettings").addEventListener("click", () => modal.classList.remove("open"));
  modal.addEventListener("click", (e) => {
    if (e.target === modal) modal.classList.remove("open");
  });

  // ---- Eventos UI ----
  document.getElementById("inpFecha").value = todayIso(0);
  document.getElementById("btnSync").addEventListener("click", triggerSync);
  document.getElementById("btnTheme").addEventListener("click", cycleTheme);
  document.getElementById("btnAgendaMode").addEventListener("click", toggleAgendaMode);
  document.getElementById("btnCalendars").addEventListener("click", () => {
    modal.classList.remove("open");
    if (native && native.openCalendarPicker) native.openCalendarPicker();
    else alert("El filtro de calendarios funciona dentro de la app Android Brújula.");
  });
  document.getElementById("btnGrantCal").addEventListener("click", () => {
    if (native && native.requestCalendarPermission) native.requestCalendarPermission();
  });

  document.getElementById("btnBackHome").addEventListener("click", () => {
    location.hash = "";
    showView("home");
  });

  document.getElementById("pillarSalud").addEventListener("click", () => openTarget("salud", config.pillars.salud.url));
  document.getElementById("chipSnacks").addEventListener("click", (e) => { e.stopPropagation(); openTarget("snacks", config.pillars.salud.chipUrl); });
  document.getElementById("pillarAcademia").addEventListener("click", () => openTarget("academia", config.pillars.academia.url));
  document.getElementById("chipBiblioteca").addEventListener("click", (e) => { e.stopPropagation(); openTarget("biblioteca", config.pillars.academia.chipUrl); });
  document.getElementById("pillarHogar").addEventListener("click", () => { location.hash = "#hogar"; showView("hogar"); });
  document.getElementById("chipAgua").addEventListener("click", (e) => { e.stopPropagation(); location.hash = "#agua"; showView("hogar"); });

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
      loadHogarList();
      loadAll();
    } else {
      alert("No se pudo guardar. Ejecuta supabase-brujula-schema.sql en Supabase.");
    }
  });

  window.addEventListener("hashchange", handleHash);

  handleHash();
  loadAll();
})();
