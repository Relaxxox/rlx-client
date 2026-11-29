const $ = (id) => document.getElementById(id);

const DEFAULT_MC = "1.21.11";
const RLX_MC = "1.21.11";
const ACCENTS = ["#7c5cff", "#3b82f6", "#14b8a6", "#22c55e", "#f97316", "#ef4444", "#ec4899"];
const RAMS = [2, 3, 4, 5, 6, 8];

let state = { selected: null, profiles: [] };
let settings = { ramGb: 3, accent: "#7c5cff" };
let versions = [];
let lastResults = [];
let armedDelete = null;

// ---------- Hilfen ----------

function el(tag, className, text) {
	const node = document.createElement(tag);
	if (className) node.className = className;
	if (text !== undefined) node.textContent = text;
	return node;
}

function formatDownloads(n) {
	if (n >= 1e6) return (n / 1e6).toFixed(1).replace(".", ",") + " Mio.";
	if (n >= 1e3) return Math.round(n / 1e3) + " Tsd.";
	return String(n);
}

function current() {
	return state.profiles.find((p) => p.id === state.selected) || state.profiles[0];
}

function note(text, isError) {
	for (const id of ["packs-status", "mods-status"]) {
		const node = $(id);
		node.textContent = text || "";
		node.classList.toggle("error", Boolean(isError));
	}
}

async function call(promise) {
	const res = await promise;
	if (!res.ok) {
		note(res.error, true);
		return null;
	}
	return res.data;
}

function applyState(data) {
	if (data) {
		state = data;
		render();
	}
}

function applyAccent(hex) {
	document.documentElement.style.setProperty("--accent", hex);
}

// ---------- Rendering ----------

function fillProfileSelect(select) {
	select.textContent = "";
	for (const p of state.profiles) {
		const opt = el("option", "", `${p.name} (${p.mcVersion})`);
		opt.value = p.id;
		select.appendChild(opt);
	}
	select.value = state.selected;
}

function renderPlayInfo() {
	const p = current();
	if (!p) return;
	const rlx = p.mcVersion === RLX_MC ? "RLX-Mod aktiv" : "ohne RLX-Mod";
	$("play-sub").textContent = `Minecraft ${p.mcVersion} · ${p.mods.length} Mods · ${rlx}`;
}

function renderVersionSelect() {
	const select = $("new-version");
	select.textContent = "";
	for (const v of versions) {
		const opt = el("option", "", v);
		opt.value = v;
		select.appendChild(opt);
	}
	select.value = versions.includes(DEFAULT_MC) ? DEFAULT_MC : versions[0];
}

function renderPacks() {
	const list = $("pack-list");
	list.textContent = "";
	for (const p of state.profiles) {
		const active = p.id === state.selected;
		const row = el("div", "item card" + (active ? " active" : ""));

		const info = el("div", "info");
		info.appendChild(el("div", "title", p.name));
		info.appendChild(el("div", "desc", `Minecraft ${p.mcVersion} · ${p.mods.length} Mods`));
		row.appendChild(info);

		const select = el("button", active ? "solid small" : "ghost", active ? "Aktiv" : "Auswählen");
		select.disabled = active;
		select.addEventListener("click", () => selectProfile(p.id));
		row.appendChild(select);

		const addMods = el("button", "ghost", "Mods");
		addMods.addEventListener("click", async () => {
			await selectProfile(p.id);
			showView("mods");
		});
		row.appendChild(addMods);

		const folder = el("button", "ghost", "Ordner");
		folder.addEventListener("click", () => window.rlx.openFolder(p.id));
		row.appendChild(folder);

		const armed = armedDelete === p.id;
		const del = el("button", "ghost", armed ? "Sicher? Löscht auch Welten" : "Löschen");
		del.addEventListener("click", async () => {
			if (armedDelete !== p.id) {
				armedDelete = p.id;
				renderPacks();
				return;
			}
			armedDelete = null;
			const data = await call(window.rlx.deleteProfile(p.id));
			if (data) note("Modpack gelöscht.");
			applyState(data);
		});
		row.appendChild(del);

		list.appendChild(row);
	}
}

function renderInstalled() {
	const list = $("installed");
	list.textContent = "";
	const profile = current();
	if (!profile || profile.mods.length === 0) {
		list.appendChild(el("p", "empty", "Noch keine Mods in diesem Modpack."));
	} else {
		for (const mod of profile.mods) {
			const row = el("div", "item compact" + (mod.enabled ? "" : " off"));
			const info = el("div", "info");
			info.appendChild(el("div", "title", mod.title));
			if (mod.auto) info.appendChild(el("div", "desc", "Abhängigkeit"));
			row.appendChild(info);

			const toggle = el("button", "ghost", mod.enabled ? "An" : "Aus");
			toggle.addEventListener("click", async () => {
				applyState(await call(window.rlx.toggleMod(profile.id, mod.projectId)));
			});
			const remove = el("button", "ghost", "×");
			remove.title = "Entfernen";
			remove.addEventListener("click", async () => {
				applyState(await call(window.rlx.removeMod(profile.id, mod.projectId)));
			});
			row.appendChild(toggle);
			row.appendChild(remove);
			list.appendChild(row);
		}
	}
	$("core-hint").textContent =
		profile && profile.mcVersion === RLX_MC
			? "Fabric API und die RLX-Mod sind automatisch dabei."
			: "Fabric API ist automatisch dabei. Die RLX-Mod gibt es nur für " + RLX_MC + ".";
}

function renderResults() {
	const list = $("results");
	list.textContent = "";
	const profile = current();
	for (const hit of lastResults) {
		const installed = profile && profile.mods.some((m) => m.projectId === hit.projectId);
		const row = el("div", "item");
		if (hit.icon) {
			const img = el("img", "icon");
			img.src = hit.icon;
			img.alt = "";
			row.appendChild(img);
		} else {
			row.appendChild(el("div", "icon"));
		}

		const info = el("div", "info");
		info.appendChild(el("div", "title", hit.title));
		info.appendChild(el("div", "desc", hit.description));
		info.appendChild(el("div", "meta", `von ${hit.author} · ${formatDownloads(hit.downloads)} Downloads`));
		row.appendChild(info);

		const view = el("button", "ghost", "Ansehen");
		view.addEventListener("click", () => window.rlx.openMod(hit.slug));
		row.appendChild(view);

		const add = el("button", "solid small", installed ? "Installiert" : "Installieren");
		add.disabled = Boolean(installed);
		add.addEventListener("click", async () => {
			add.disabled = true;
			add.textContent = "Lädt …";
			note("Mod wird installiert …");
			const data = await call(window.rlx.addMod(profile.id, hit.projectId));
			if (data) note("Mod hinzugefügt.");
			applyState(data);
			if (!data) {
				add.disabled = false;
				add.textContent = "Installieren";
			}
		});
		row.appendChild(add);
		list.appendChild(row);
	}
}

function renderSettings() {
	const ram = $("ram-chips");
	ram.textContent = "";
	for (const gb of RAMS) {
		const chip = el("button", "chip" + (settings.ramGb === gb ? " on" : ""), `${gb} GB`);
		chip.addEventListener("click", async () => {
			const res = await window.rlx.saveSettings({ ramGb: gb });
			if (res.ok) {
				settings = res.data;
				renderSettings();
			}
		});
		ram.appendChild(chip);
	}

	const sw = $("swatches");
	sw.textContent = "";
	for (const color of ACCENTS) {
		const dot = el("button", "swatch" + (settings.accent.toLowerCase() === color ? " on" : ""));
		dot.style.background = color;
		dot.title = color;
		dot.addEventListener("click", () => setAccent(color));
		sw.appendChild(dot);
	}
	$("accent-custom").value = settings.accent;
}

async function setAccent(color) {
	applyAccent(color);
	const res = await window.rlx.saveSettings({ accent: color });
	if (res.ok) {
		settings = res.data;
		renderSettings();
	}
}

function render() {
	fillProfileSelect($("profile-play"));
	fillProfileSelect($("profile-mods"));
	renderPlayInfo();
	renderPacks();
	renderInstalled();
	renderResults();
}

async function refresh() {
	applyState(await call(window.rlx.listProfiles()));
}

// ---------- Navigation ----------

function showView(name) {
	for (const b of document.querySelectorAll("[data-view]")) {
		b.classList.toggle("active", b.dataset.view === name);
	}
	for (const v of document.querySelectorAll(".view")) {
		v.classList.toggle("active", v.id === "view-" + name);
	}
	if (name === "mods" && lastResults.length === 0) runSearch();
}

for (const btn of document.querySelectorAll("[data-view]")) {
	btn.addEventListener("click", () => showView(btn.dataset.view));
}

// ---------- Modpacks ----------

async function selectProfile(id) {
	armedDelete = null;
	applyState(await call(window.rlx.selectProfile(id)));
	if ($("view-mods").classList.contains("active")) runSearch();
	else lastResults = [];
}

$("profile-play").addEventListener("change", (e) => selectProfile(e.target.value));
$("profile-mods").addEventListener("change", (e) => selectProfile(e.target.value));

$("create-pack").addEventListener("click", async () => {
	const input = $("new-name");
	const data = await call(window.rlx.createProfile(input.value, $("new-version").value));
	if (data) {
		input.value = "";
		note("Modpack erstellt.");
		lastResults = [];
		applyState(data);
	}
});

$("new-name").addEventListener("keydown", (e) => {
	if (e.key === "Enter") $("create-pack").click();
});

// ---------- Suche ----------

let searchTimer = null;

async function runSearch() {
	const profile = current();
	note("Suche …");
	const hits = await call(
		window.rlx.searchMods($("search").value, $("sort").value, profile ? profile.mcVersion : DEFAULT_MC)
	);
	if (hits) {
		lastResults = hits;
		note(hits.length ? "" : "Nichts gefunden.");
		renderResults();
	}
}

$("search-btn").addEventListener("click", runSearch);
$("sort").addEventListener("change", runSearch);
$("search").addEventListener("keydown", (e) => {
	if (e.key === "Enter") runSearch();
});
$("search").addEventListener("input", () => {
	clearTimeout(searchTimer);
	searchTimer = setTimeout(runSearch, 450);
});

// ---------- Einstellungen ----------

$("accent-custom").addEventListener("change", (e) => setAccent(e.target.value));
$("open-root").addEventListener("click", () => window.rlx.openFolder(null));
$("open-log").addEventListener("click", () => window.rlx.openLog());

// ---------- Spielen ----------

const playBtn = $("play");
const bar = $("bar");
const fill = $("fill");

window.rlx.onStatus((text) => {
	$("status").textContent = text;
});

window.rlx.onProgress((p) => {
	if (p === null || p === undefined) {
		bar.classList.add("indeterminate");
		fill.style.width = "";
	} else {
		bar.classList.remove("indeterminate");
		fill.style.width = Math.max(0, Math.min(1, p)) * 100 + "%";
	}
});

window.rlx.onState((s) => {
	const busy = s === "busy" || s === "running";
	playBtn.disabled = busy;
	playBtn.textContent = s === "running" ? "Läuft …" : s === "busy" ? "Bitte warten …" : "Spielen";
	if (s === "idle") {
		bar.classList.remove("indeterminate");
		fill.style.width = "0%";
	}
});

window.rlx.onAccount((name) => {
	$("account").textContent = name;
	$("account").classList.add("on");
});

playBtn.addEventListener("click", () => {
	const profile = current();
	if (profile) window.rlx.play(profile.id, settings.ramGb);
});

// ---------- Start ----------

async function init() {
	const s = await window.rlx.getSettings();
	if (s.ok && s.data) {
		settings = s.data;
		applyAccent(settings.accent);
	}
	renderSettings();

	const v = await window.rlx.listVersions();
	versions = v.ok && v.data ? v.data : [DEFAULT_MC];
	renderVersionSelect();

	await refresh();
}

init();
