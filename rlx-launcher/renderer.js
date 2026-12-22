const $ = (id) => document.getElementById(id);

const DEFAULT_MC = "1.21.11";
const RLX_MC = "1.21.11";
const ACCENTS = ["#7c5cff", "#3b82f6", "#14b8a6", "#22c55e", "#f97316", "#ef4444", "#ec4899"];
const BGS = ["#0d0d14", "#000000", "#12101f", "#0f1a24", "#1a1015", "#101a14", "#1c1c1c"];
let sysInfo = { totalGb: 8, freeGb: 4 };

let state = { selected: null, profiles: [] };
let settings = { ramGb: 3, accent: "#7c5cff" };
let versions = [];
let lastResults = [];
let armedDelete = null;
let contentType = "mod";
let account = null;
let openPackId = null;
let updates = {};
let packTab = "content";
const TYPE_LABEL = { mod: "Mods", resourcepack: "Texture Packs", modpack: "Modpacks", shader: "Shaders" };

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

function fmtTime(sec) {
	const mins = Math.floor((sec || 0) / 60);
	const h = Math.floor(mins / 60);
	const mm = mins % 60;
	return h > 0 ? `${h} Std. ${mm} Min.` : `${mm} Min.`;
}

function fmtDate(ts) {
	if (!ts) return "noch nie";
	return new Date(ts).toLocaleString("de-DE", { dateStyle: "medium", timeStyle: "short" });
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

const XMAS_RED = "#e0343c";
const XMAS_BG = "#0b1a14";

function applyAccent(hex) {
	document.documentElement.style.setProperty("--accent", settings && settings.xmas ? XMAS_RED : hex);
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
		const row = el("div", "item card clickable" + (active ? " active" : ""));
		row.title = "Öffnen (Rechtsklick: Menü)";
		row.addEventListener("contextmenu", (e) => {
			e.preventDefault();
			showContext(e.clientX, e.clientY, p);
		});
		row.addEventListener("click", (e) => {
			if (e.target.closest("button")) return;
			openPack(p.id);
		});

		const info = el("div", "info");
		info.appendChild(el("div", "title", p.name));
		info.appendChild(el("div", "desc", `Minecraft ${p.mcVersion} · ${p.mods.length} Mods · ${fmtTime(p.playSeconds)}`));
		row.appendChild(info);

		const upd = updates[p.id] || [];
		if (upd.length) {
			const badge = el("span", "upd", `⟳ ${upd.length} Update${upd.length > 1 ? "s" : ""}`);
			badge.title = upd.map((u) => `${u.title} → ${u.newVersion}`).join("\n");
			row.appendChild(badge);
		}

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
	if (!profile || (profile.mods.length === 0 && (profile.extras || []).length === 0)) {
		list.appendChild(el("p", "empty", "Noch nichts in diesem Modpack."));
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
		const installed =
				hit.type !== "modpack" &&
				profile &&
				(profile.mods.some((m) => m.projectId === hit.projectId) ||
					(profile.extras || []).some((x) => x.projectId === hit.projectId));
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
		view.addEventListener("click", () => window.rlx.openMod(hit.slug, hit.type));
		row.appendChild(view);

		const label = hit.type === "modpack" ? "Als Modpack anlegen" : "Installieren";
			const add = el("button", "solid small", installed ? "Installiert" : label);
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

function fmtGb(n) {
	return (Math.round(n * 100) / 100).toString().replace(".", ",") + " GB";
}

// ---------- Modpack-Detail ----------

function openPack(id) {
	openPackId = id;
	packTab = "content";
	selectProfile(id).then(() => {
		showView("pack");
		renderPackDetail();
	});
}

function packProfile() {
	return state.profiles.find((p) => p.id === openPackId);
}

function renderPackDetail() {
	const p = packProfile();
	if (!p) return;
	$("pack-title").textContent = p.name;
	$("pack-version").textContent = p.mcVersion;
	$("pack-rlx").textContent = p.mcVersion === RLX_MC ? "automatisch aktiv" : "nur 1.21.11";
	$("pack-rename").value = p.name;
	for (const t of document.querySelectorAll(".tab")) t.classList.toggle("active", t.dataset.tab === packTab);
	$("tab-content").hidden = packTab !== "content";
	$("tab-psettings").hidden = packTab !== "psettings";

	const filter = $("pack-filter").value;
	const q = $("pack-search").value.trim().toLowerCase();
	const rows = [];
	if (p.mcVersion === RLX_MC && filter !== "resourcepack" && filter !== "shader") {
		rows.push({ title: "RLX Client", desc: "Eingebaut – ist in diesem Modpack automatisch dabei", locked: true });
	}
	if (filter !== "resourcepack" && filter !== "shader") {
		rows.push({ title: "Fabric API", desc: "Eingebaut – wird automatisch verwaltet", locked: true });
		for (const m of p.mods) rows.push({ title: m.title, desc: m.auto ? "Mod · Abhängigkeit" : "Mod", mod: m });
	}
	for (const x of p.extras || []) {
		if (filter === "all" || filter === x.type) {
			rows.push({ title: x.title, desc: x.type === "shader" ? "Shader" : "Texture Pack", extra: x });
		}
	}
	const shown = rows.filter((r) => !q || r.title.toLowerCase().includes(q));
	$("pack-time").textContent = fmtTime(p.playSeconds);
	$("pack-count").textContent = String(rows.filter((r) => !r.locked).length);

	const list = $("pack-content");
	list.textContent = "";
	if (shown.length === 0) {
		list.appendChild(el("p", "empty big", "No Content found. Nutze „Add Content“, um etwas hinzuzufügen."));
	}
	for (const r of shown) {
		const row = el("div", "item compact" + (r.mod && !r.mod.enabled ? " off" : ""));
		const info = el("div", "info");
		info.appendChild(el("div", "title", r.title));
		info.appendChild(el("div", "desc", r.desc));
		row.appendChild(info);
		if (r.locked) {
			row.appendChild(el("span", "pill", "Auto"));
		} else if (r.mod) {
			const up = (updates[p.id] || []).find((u) => u.filename === r.mod.filename);
			if (up) {
				const ub = el("button", "solid small", `⟳ Update ${up.newVersion}`);
				ub.addEventListener("click", async () => {
					ub.disabled = true;
					ub.textContent = "Lädt …";
					const data = await call(window.rlx.applyUpdates(p.id, r.mod.filename));
					if (data) {
						applyState(data);
						await checkUpdates(p.id);
					}
					renderPackDetail();
				});
				row.appendChild(ub);
			}
			const toggle = el("button", "ghost", r.mod.enabled ? "An" : "Aus");
			toggle.addEventListener("click", async () => {
				applyState(await call(window.rlx.toggleMod(p.id, r.mod.projectId)));
				renderPackDetail();
			});
			const del = el("button", "ghost", "×");
			del.addEventListener("click", async () => {
				applyState(await call(window.rlx.removeMod(p.id, r.mod.projectId)));
				renderPackDetail();
			});
			row.appendChild(toggle);
			row.appendChild(del);
		} else if (r.extra) {
			const del = el("button", "ghost", "×");
			del.addEventListener("click", async () => {
				applyState(await call(window.rlx.removeExtra(p.id, r.extra.projectId)));
				renderPackDetail();
			});
			row.appendChild(del);
		}
		list.appendChild(row);
	}
}

for (const t of document.querySelectorAll(".tab")) {
	t.addEventListener("click", () => {
		packTab = t.dataset.tab;
		renderPackDetail();
	});
}
$("pack-filter").addEventListener("change", renderPackDetail);
$("pack-search").addEventListener("input", renderPackDetail);
$("pack-back").addEventListener("click", () => showView("packs"));
$("pack-add").addEventListener("click", () => showView("mods"));
$("pack-folder").addEventListener("click", () => window.rlx.openFolder(openPackId));
$("pack-rename-btn").addEventListener("click", async () => {
	const data = await call(window.rlx.renameProfile(openPackId, $("pack-rename").value));
	if (data) {
		applyState(data);
		renderPackDetail();
	}
});
let packDeleteArmed = false;
$("pack-delete").addEventListener("click", async () => {
	if (!packDeleteArmed) {
		packDeleteArmed = true;
		$("pack-delete").textContent = "Sicher? Nochmal klicken";
		return;
	}
	packDeleteArmed = false;
	$("pack-delete").textContent = "Modpack löschen";
	const data = await call(window.rlx.deleteProfile(openPackId));
	if (data) {
		applyState(data);
		showView("packs");
	}
});
$("pack-launch").addEventListener("click", () => {
	const p = packProfile();
	if (!p) return;
	window.rlx.play(p.id, settings.ramGb);
	showView("play");
});

function renderSettings() {
	const slider = $("ram-slider");
	const maxGb = Math.max(1, Math.floor(sysInfo.totalGb * 4) / 4);
	slider.max = String(maxGb);
	slider.value = String(Math.min(settings.ramGb, maxGb));
	$("ram-val").textContent = fmtGb(Number(slider.value));
	$("ram-total").textContent = "~" + fmtGb(sysInfo.totalGb);
	$("ram-free").textContent = `Du hast ${fmtGb(sysInfo.freeGb)} frei.`;
	$("ram-max").textContent = fmtGb(maxGb);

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

	const bg = $("bg-swatches");
	bg.textContent = "";
	for (const color of BGS) {
		const dot = el("button", "swatch" + (!settings.bgImage && settings.bgColor.toLowerCase() === color ? " on" : ""));
		dot.style.background = color;
		dot.title = color;
		dot.addEventListener("click", () => setBackground({ bgColor: color, clearBgImage: true }));
		bg.appendChild(dot);
	}
	$("bg-custom").value = settings.bgColor;
}

async function applyBackground() {
	document.documentElement.style.setProperty("--bg", settings.xmas ? XMAS_BG : settings.bgColor);
	document.body.style.backgroundImage = "";
	if (settings.bgImage) {
		const res = await window.rlx.backgroundData();
		if (res.ok && res.data) {
			document.body.style.backgroundImage = `linear-gradient(rgba(10,10,16,0.55), rgba(10,10,16,0.55)), url("${res.data}")`;
			document.body.style.backgroundSize = "cover";
			document.body.style.backgroundPosition = "center";
		}
	}
}

async function setBackground(patch) {
	const res = await window.rlx.saveSettings(patch);
	if (res.ok) {
		settings = res.data;
		await applyBackground();
		renderSettings();
	}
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
	if (openPackId && $("view-pack").classList.contains("active")) renderPackDetail();
}

async function refresh() {
	applyState(await call(window.rlx.listProfiles()));
}

// ---------- Navigation ----------

function showView(name) {
	for (const b of document.querySelectorAll("[data-view]")) {
		b.classList.toggle("active", b.dataset.view === name || (name === "pack" && b.dataset.view === "packs"));
	}
	for (const v of document.querySelectorAll(".view")) {
		v.classList.toggle("active", v.id === "view-" + name);
	}
	if (name === "mods" && lastResults.length === 0) runSearch();
	if (name === "skin") skinOpen();
	if (name === "clips") clipsOpen();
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
		window.rlx.searchMods($("search").value, $("sort").value, profile ? profile.mcVersion : DEFAULT_MC, contentType)
	);
	if (hits) {
		lastResults = hits;
		note(hits.length ? "" : "Nichts gefunden.");
		renderResults();
	}
}

$("content-type").addEventListener("change", (e) => {
	contentType = e.target.value;
	$("results-title").textContent = `${TYPE_LABEL[contentType]} von Modrinth`;
	$("search").placeholder = `${TYPE_LABEL[contentType]} auf Modrinth suchen …`;
	lastResults = [];
	renderResults();
	runSearch();
});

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

$("ram-slider").addEventListener("input", (e) => {
	$("ram-val").textContent = fmtGb(Number(e.target.value));
});
$("ram-slider").addEventListener("change", async (e) => {
	const res = await window.rlx.saveSettings({ ramGb: Number(e.target.value) });
	if (res.ok) settings = res.data;
});
$("bg-custom").addEventListener("change", (e) => setBackground({ bgColor: e.target.value, clearBgImage: true }));
$("bg-clear").addEventListener("click", () => setBackground({ clearBgImage: true }));
$("bg-pick").addEventListener("click", async () => {
	const res = await window.rlx.pickBackground();
	if (res.ok) {
		settings = res.data;
		await applyBackground();
		renderSettings();
	}
});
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
	playBtn.disabled = s === "running";
	playBtn.dataset.cancel = s === "busy" ? "1" : "";
	playBtn.textContent = s === "running" ? "LÄUFT …" : s === "busy" ? "START ABBRECHEN" : "LAUNCH GAME";
	if (s === "idle") {
		refresh();
		bar.classList.remove("indeterminate");
		fill.style.width = "0%";
	}
});

function applyAccount(info) {
	account = info || null;
	const name = account ? account.name : "Nicht angemeldet";
	$("acc-name").textContent = name;
	$("player-name").textContent = name;
	$("acc-dot").hidden = Boolean(account);
	for (const [img, empty] of [[$("skin"), $("skin-empty")], [$("acc-head"), null]]) {
		img.hidden = !account;
		if (empty) empty.hidden = Boolean(account);
	}
	if (account) {
		$("skin").src = `https://mc-heads.net/body/${account.uuid}/260`;
		$("acc-head").src = `https://mc-heads.net/avatar/${account.uuid}/48`;
	}
}

window.rlx.onAccount(applyAccount);

const menu = $("acc-menu");

async function doLogin(fn) {
	menu.hidden = true;
	$("status").textContent = "Microsoft-Anmeldung …";
	const res = await fn();
	if (res.ok) applyAccount(res.data);
	else $("status").textContent = "Fehler: " + res.error;
}

$("acc-chip").addEventListener("click", () => {
	if (!account) doLogin(() => window.rlx.login());
	else {
		menu.hidden = !menu.hidden;
		if (menu.hidden) closeFly();
	}
});

menu.addEventListener("click", (e) => {
	const act = e.target.dataset && e.target.dataset.act;
	if (act === "skin") {
		menu.hidden = true;
		showView("skin");
	} else if (act === "logout") {
		menu.hidden = true;
		window.rlx.logout();
	} else if (act === "switch") {
		const fly = $("acc-fly");
		fly.hidden = !fly.hidden;
		if (!fly.hidden) loadAccountList();
	}
});

function closeFly() {
	$("acc-fly").hidden = true;
}

async function loadAccountList() {
	const res = await window.rlx.accountsList();
	if (res.ok) renderAccountList(res.data);
}

function renderAccountList(info) {
	$("fly-head").textContent = `ACCOUNTS (${info.list.length})`;
	const box = $("fly-list");
	box.textContent = "";
	for (const a of info.list) {
		const row = document.createElement("div");
		const active = a.uuid === info.active;
		row.className = "fly-row" + (active ? " active" : "");
		const img = document.createElement("img");
		img.alt = "";
		if (a.uuid !== "legacy") img.src = `https://mc-heads.net/avatar/${a.uuid}/32`;
		const txt = document.createElement("div");
		txt.className = "fly-txt";
		const nm = document.createElement("span");
		nm.className = "fly-name" + (a.expired ? " bad" : "");
		nm.textContent = a.name;
		txt.appendChild(nm);
		if (a.expired) {
			const st = document.createElement("span");
			st.className = "fly-sub bad";
			st.textContent = "Neu anmelden";
			txt.appendChild(st);
		}
		row.append(img, txt);
		if (a.expired) {
			const warn = document.createElement("span");
			warn.className = "fly-warn";
			warn.textContent = "!";
			row.appendChild(warn);
		}
		if (active) {
			const dot = document.createElement("span");
			dot.className = "fly-dot";
			row.appendChild(dot);
		} else {
			const del = document.createElement("button");
			del.className = "fly-del";
			del.title = "Account entfernen";
			del.textContent = "\u2715";
			del.addEventListener("click", async (e) => {
				e.stopPropagation();
				if (!confirm(`Account "${a.name}" aus dem Launcher entfernen?`)) return;
				const r = await window.rlx.accountsRemove(a.uuid);
				if (r.ok) renderAccountList(r.data);
			});
			row.appendChild(del);
		}
		row.addEventListener("click", async () => {
			if (active) return;
			closeFly();
			menu.hidden = true;
			const r = await window.rlx.accountsUse(a.uuid);
			if (!r.ok) $("status").textContent = "Fehler: " + r.error;
		});
		box.appendChild(row);
	}
}

$("fly-add").addEventListener("click", () => {
	closeFly();
	doLogin(() => window.rlx.switchAccount());
});

document.addEventListener("click", (e) => {
	if (!e.target.closest(".acc-wrap")) {
		menu.hidden = true;
		closeFly();
	}
});

$("discord").addEventListener("click", () => window.rlx.openLink("discord"));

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
	window.rlxI18n.set(settings.lang === "en" ? "en" : "de");
	renderLangChips();
	const si = await window.rlx.systemInfo();
	if (si.ok) sysInfo = si.data;
	await applyBackground();
	applyXmas();
	renderSettings();

	const v = await window.rlx.listVersions();
	versions = v.ok && v.data ? v.data : [DEFAULT_MC];
	renderVersionSelect();

	await refresh();

	const a = await window.rlx.getAccount();
	applyAccount(a.ok ? a.data : null);

	const back = sessionStorage.getItem("rlx-view");
	if (back) {
		sessionStorage.removeItem("rlx-view");
		showView(back);
	}
}

function renderLangChips() {
	const en = settings && settings.lang === "en";
	$("lang-en").classList.toggle("on", en);
	$("lang-de").classList.toggle("on", !en);
}

$("lang-en").addEventListener("click", async () => {
	const res = await call(window.rlx.saveSettings({ lang: "en" }));
	if (res) settings = res;
	window.rlxI18n.set("en");
	renderLangChips();
});

$("lang-de").addEventListener("click", async () => {
	const res = await call(window.rlx.saveSettings({ lang: "de" }));
	if (res) settings = res;
	sessionStorage.setItem("rlx-view", "settings");
	location.reload();
});

init();

// ---------- Absturz-Anzeige ----------

let lastCrash = null;

window.rlx.onCrash((c) => {
	lastCrash = c;
	$("crash-title").textContent = c.title;
	$("crash-reason").textContent = c.reason || "Kein einzelner Fehler erkannt.";
	$("crash-hint").textContent = c.hint;
	$("crash-details").textContent = c.details;
	$("crash-report").hidden = !c.report;
	$("crash").hidden = false;
	showView("play");
});

$("crash-close").addEventListener("click", () => {
	$("crash").hidden = true;
});
$("crash-log").addEventListener("click", () => window.rlx.openLog());
$("crash-report").addEventListener("click", () => {
	if (lastCrash && lastCrash.report) window.rlx.openCrash(lastCrash.report);
});
$("crash-copy").addEventListener("click", async () => {
	if (!lastCrash) return;
	const text = `${lastCrash.title}\n${lastCrash.reason}\n\n${lastCrash.details}`;
	try {
		await navigator.clipboard.writeText(text);
		$("crash-copy").textContent = "Kopiert!";
	} catch {
		$("crash-copy").textContent = "Kopieren fehlgeschlagen";
	}
	setTimeout(() => ($("crash-copy").textContent = "Details kopieren"), 1800);
});

playBtn.addEventListener("click", () => {
	if (playBtn.dataset.cancel === "1") {
		window.rlx.cancelLaunch();
		return;
	}
	$("crash").hidden = true;
});

// ---------- Kontextmenue (Rechtsklick auf Modpack) ----------

const ctx = $("ctx");
const modal = $("modal");

function showContext(x, y, p) {
	ctx.textContent = "";
	const items = [
		["Spielzeit", () => showPlaytime(p)],
		...((updates[p.id] || []).length
			? [[`⟳ Mods aktualisieren (${updates[p.id].length})`, () => updatePack(p.id)]]
			: []),
		["Umbenennen", () => renamePack(p)],
		["Öffnen", () => openPack(p.id)],
		["Ordner öffnen", () => window.rlx.openFolder(p.id)],
	];
	for (const [label, fn] of items) {
		const b = el("button", "", label);
		b.addEventListener("click", () => {
			ctx.hidden = true;
			fn();
		});
		ctx.appendChild(b);
	}
	ctx.style.left = Math.min(x, window.innerWidth - 190) + "px";
	ctx.style.top = Math.min(y, window.innerHeight - 170) + "px";
	ctx.hidden = false;
}

function renamePack(p) {
	modal.textContent = "";
	const card = el("div", "modal-card");
	card.appendChild(el("h2", "", "Modpack umbenennen"));
	const input = document.createElement("input");
	input.type = "text";
	input.maxLength = 40;
	input.value = p.name;
	card.appendChild(input);
	const save = el("button", "solid", "Speichern");
	save.addEventListener("click", async () => {
		const data = await call(window.rlx.renameProfile(p.id, input.value));
		if (data) {
			modal.hidden = true;
			applyState(data);
		}
	});
	input.addEventListener("keydown", (e) => {
		if (e.key === "Enter") save.click();
	});
	card.appendChild(save);
	modal.appendChild(card);
	modal.hidden = false;
	input.focus();
	input.select();
}

function showPlaytime(p) {
	modal.textContent = "";
	const card = el("div", "modal-card");
	card.appendChild(el("h2", "", p.name));
	for (const [k, v] of [
		["Spielzeit", fmtTime(p.playSeconds)],
		["Zuletzt gespielt", fmtDate(p.lastPlayed)],
		["Sessions", String(p.sessions || 0)],
	]) {
		const row = el("div", "kv big");
		row.appendChild(el("span", "", k));
		row.appendChild(el("span", "pill", v));
		card.appendChild(row);
	}
	const close = el("button", "solid", "Schließen");
	close.addEventListener("click", () => (modal.hidden = true));
	card.appendChild(close);
	modal.appendChild(card);
	modal.hidden = false;
}

modal.addEventListener("click", (e) => {
	if (e.target === modal) modal.hidden = true;
});
document.addEventListener("click", () => (ctx.hidden = true));
document.addEventListener("contextmenu", (e) => {
	if (!e.target.closest(".item.card")) ctx.hidden = true;
});

// ---------- Mod-Updates ----------

async function checkUpdates(id) {
	const res = await window.rlx.checkUpdates(id);
	updates[id] = res.ok && res.data ? res.data : [];
	renderPacks();
	if ($("view-pack").classList.contains("active")) renderPackDetail();
}

async function checkAllUpdates() {
	for (const p of state.profiles) {
		if (p.mods.length) await checkUpdates(p.id);
	}
}

async function updatePack(id) {
	note("Mods werden aktualisiert …");
	const data = await call(window.rlx.applyUpdates(id, null));
	if (data) {
		applyState(data);
		note("Alle Mods sind aktuell.");
		await checkUpdates(id);
	}
}

for (const b of document.querySelectorAll('[data-view="packs"]')) {
	b.addEventListener("click", () => checkAllUpdates());
}
setTimeout(checkAllUpdates, 1500);

// ---------- Weihnachten ----------

const snowCanvas = $("snow");
let snowFlakes = [];
let snowRaf = 0;

function snowFrame() {
	const ctx = snowCanvas.getContext("2d");
	ctx.clearRect(0, 0, snowCanvas.width, snowCanvas.height);
	ctx.fillStyle = "rgba(255,255,255,0.85)";
	for (const f of snowFlakes) {
		f.y += f.v;
		f.x += Math.sin((f.y + f.p) / 40) * 0.4;
		if (f.y > snowCanvas.height + 4) {
			f.y = -4;
			f.x = Math.random() * snowCanvas.width;
		}
		ctx.beginPath();
		ctx.arc(f.x, f.y, f.r, 0, Math.PI * 2);
		ctx.fill();
	}
	snowRaf = requestAnimationFrame(snowFrame);
}

function setSnow(on) {
	cancelAnimationFrame(snowRaf);
	snowCanvas.hidden = !on;
	if (!on) return;
	snowCanvas.width = window.innerWidth;
	snowCanvas.height = window.innerHeight;
	snowFlakes = Array.from({ length: 110 }, () => ({
		x: Math.random() * snowCanvas.width,
		y: Math.random() * snowCanvas.height,
		r: 1 + Math.random() * 2.2,
		v: 0.5 + Math.random() * 1.2,
		p: Math.random() * 100,
	}));
	snowFrame();
}

function applyXmas() {
	const on = Boolean(settings.xmas);
	document.body.classList.toggle("xmas", on);
	$("lights").hidden = !on;
	$("xmas-tree").hidden = !on;
	$("xmas-toggle").classList.toggle("on", on);
	setSnow(on);
}

window.addEventListener("resize", () => {
	if (settings.xmas) setSnow(true);
});

$("xmas-toggle").addEventListener("click", async () => {
	const res = await window.rlx.saveSettings({ xmas: !settings.xmas });
	if (res.ok) {
		settings = res.data;
		applyAccent(settings.accent);
		await applyBackground();
		applyXmas();
		renderSettings();
	}
});

// ---------- Skin Changer ----------

const skinCanvas = $("skin-canvas");
let skinSel = null; // { name, model, data, defaultId }
let skinImg = null;
let skinSide = "front";
let skinDefaultsReady = false;
let skinOwnTried = false;
let skinBusy = false;
const skinCards = [];

function skinMsg(text, kind) {
	const node = $("skin-msg");
	node.textContent = text || "";
	node.classList.toggle("error", kind === "error");
	node.classList.toggle("ok", kind === "ok");
}

function loadSkinImage(b64) {
	return new Promise((resolve, reject) => {
		const img = new Image();
		img.onload = () => resolve(img);
		img.onerror = () => reject(new Error("Das Bild konnte nicht gelesen werden."));
		img.src = "data:image/png;base64," + b64;
	});
}

/** Teile des Skins: [Quelle x, y, b, h, Ziel x, y, gespiegelt]. Zuerst die Grundschicht, dann die Overlays. */
function skinParts(side, slim, legacy) {
	const aw = slim ? 3 : 4;
	const p = [];
	const add = (sx, sy, sw, sh, dx, dy, flip) => p.push([sx, sy, sw, sh, dx, dy, Boolean(flip)]);
	if (side === "front") {
		add(8, 8, 8, 8, 4, 0);
		add(20, 20, 8, 12, 4, 8);
		add(44, 20, aw, 12, 4 - aw, 8);
		if (legacy) add(44, 20, aw, 12, 12, 8, true);
		else add(36, 52, aw, 12, 12, 8);
		add(4, 20, 4, 12, 4, 20);
		if (legacy) add(4, 20, 4, 12, 8, 20, true);
		else add(20, 52, 4, 12, 8, 20);
		add(40, 8, 8, 8, 4, 0);
		if (!legacy) {
			add(20, 36, 8, 12, 4, 8);
			add(44, 36, aw, 12, 4 - aw, 8);
			add(52, 52, aw, 12, 12, 8);
			add(4, 36, 4, 12, 4, 20);
			add(4, 52, 4, 12, 8, 20);
		}
	} else {
		add(24, 8, 8, 8, 4, 0);
		add(32, 20, 8, 12, 4, 8);
		if (legacy) add(48 + aw, 20, aw, 12, 4 - aw, 8, true);
		else add(40 + aw, 52, aw, 12, 4 - aw, 8);
		add(48 + aw, 20, aw, 12, 12, 8);
		if (legacy) add(12, 20, 4, 12, 4, 20, true);
		else add(28, 52, 4, 12, 4, 20);
		add(12, 20, 4, 12, 8, 20);
		add(56, 8, 8, 8, 4, 0);
		if (!legacy) {
			add(32, 36, 8, 12, 4, 8);
			add(56 + aw, 52, aw, 12, 4 - aw, 8);
			add(48 + aw, 36, aw, 12, 12, 8);
			add(12, 52, 4, 12, 4, 20);
			add(12, 36, 4, 12, 8, 20);
		}
	}
	return p;
}

function drawSkin(canvas, img, slim, side) {
	canvas.width = 16;
	canvas.height = 32;
	const ctx = canvas.getContext("2d");
	ctx.imageSmoothingEnabled = false;
	ctx.clearRect(0, 0, 16, 32);
	const legacy = img.height === 32;
	for (const [sx, sy, sw, sh, dx, dy, flip] of skinParts(side, slim, legacy)) {
		if (flip) {
			ctx.save();
			ctx.translate(dx + sw, dy);
			ctx.scale(-1, 1);
			ctx.drawImage(img, sx, sy, sw, sh, 0, 0, sw, sh);
			ctx.restore();
		} else {
			ctx.drawImage(img, sx, sy, sw, sh, dx, dy, sw, sh);
		}
	}
}

function refreshSkinPreview() {
	if (!skinSel || !skinImg) return;
	drawSkin(skinCanvas, skinImg, skinSel.model === "slim", skinSide);
	$("skin-cap").textContent = `${skinSel.name} · ${skinSel.model === "slim" ? "Slim" : "Classic"}`;
	$("skin-apply").disabled = skinBusy;
	for (const b of document.querySelectorAll("#skin-model button")) {
		b.classList.toggle("active", b.dataset.model === skinSel.model);
	}
	for (const c of skinCards) {
		c.node.classList.toggle("active", Boolean(skinSel.defaultId) && skinSel.defaultId === c.id);
	}
}

async function setSkin(sel) {
	try {
		skinImg = await loadSkinImage(sel.data);
	} catch (err) {
		skinMsg(err.message, "error");
		return false;
	}
	skinSel = sel;
	refreshSkinPreview();
	return true;
}

async function skinOpen() {
	if (!skinDefaultsReady) {
		skinDefaultsReady = true;
		const res = await window.rlx.skinDefaults();
		if (res.ok) {
			const grid = $("skin-grid");
			for (const d of res.data) {
				const card = document.createElement("button");
				card.className = "skin-card";
				const cv = document.createElement("canvas");
				const n = document.createElement("span");
				n.className = "n";
				n.textContent = d.name;
				const m = document.createElement("span");
				m.className = "m";
				m.textContent = d.model === "slim" ? "Slim" : "Classic";
				card.append(cv, n, m);
				grid.appendChild(card);
				skinCards.push({ id: d.id, node: card });
				loadSkinImage(d.data).then((img) => drawSkin(cv, img, d.model === "slim", "front")).catch(() => {});
				card.addEventListener("click", () => {
					skinMsg("");
					setSkin({ name: d.name, model: d.model, data: d.data, defaultId: d.id });
				});
			}
		}
	}
	if (account && !skinOwnTried) {
		skinOwnTried = true;
		$("skin-name").value = account.name;
		const res = await window.rlx.skinLookup(account.name);
		if (res.ok && !skinSel) setSkin({ name: res.data.name, model: res.data.model, data: res.data.data });
	}
}

async function skinSearch() {
	const name = $("skin-name").value.trim();
	if (!name) {
		skinMsg("Bitte einen Spielernamen eingeben.", "error");
		return;
	}
	skinMsg("Suche …");
	const res = await window.rlx.skinLookup(name);
	if (!res.ok) {
		skinMsg(res.error, "error");
		return;
	}
	if (await setSkin({ name: res.data.name, model: res.data.model, data: res.data.data })) {
		skinMsg(`Skin von ${res.data.name} geladen. Mit „Skin anwenden“ übernimmst du ihn.`, "ok");
	}
}

$("skin-search").addEventListener("click", skinSearch);
$("skin-name").addEventListener("keydown", (e) => {
	if (e.key === "Enter") skinSearch();
});

$("skin-file").addEventListener("click", async () => {
	const res = await window.rlx.skinPick();
	if (!res.ok) {
		skinMsg(res.error, "error");
		return;
	}
	if (res.data && (await setSkin(res.data))) skinMsg("Datei geladen. Mit „Skin anwenden“ übernimmst du sie.", "ok");
});

for (const b of document.querySelectorAll("#skin-model button")) {
	b.addEventListener("click", () => {
		if (!skinSel) {
			for (const x of document.querySelectorAll("#skin-model button")) x.classList.toggle("active", x === b);
			return;
		}
		skinSel.model = b.dataset.model;
		refreshSkinPreview();
	});
}

$("skin-flip").addEventListener("click", () => {
	skinSide = skinSide === "front" ? "back" : "front";
	$("skin-flip").textContent = skinSide === "front" ? "Rückseite zeigen" : "Vorderseite zeigen";
	refreshSkinPreview();
});

function bumpAccountImages() {
	if (!account) return;
	const t = Date.now();
	$("skin").src = `https://mc-heads.net/body/${account.uuid}/260?t=${t}`;
	$("acc-head").src = `https://mc-heads.net/avatar/${account.uuid}/48?t=${t}`;
}

async function skinBusyRun(label, fn) {
	if (skinBusy) return;
	skinBusy = true;
	$("skin-apply").disabled = true;
	$("skin-reset").disabled = true;
	skinMsg(label);
	try {
		await fn();
	} finally {
		skinBusy = false;
		$("skin-reset").disabled = false;
		$("skin-apply").disabled = !skinSel;
	}
}

$("skin-apply").addEventListener("click", () => {
	if (!skinSel) return;
	skinBusyRun("Skin wird hochgeladen …", async () => {
		const res = await window.rlx.skinApply(skinSel.data, skinSel.model);
		if (!res.ok) {
			skinMsg(res.error, "error");
			return;
		}
		skinMsg("Skin geändert! Im Spiel siehst du ihn beim nächsten Beitritt zu einer Welt oder einem Server.", "ok");
		bumpAccountImages();
	});
});

$("skin-reset").addEventListener("click", () => {
	if (!confirm("Skin auf den Standard-Skin zurücksetzen?")) return;
	skinBusyRun("Skin wird zurückgesetzt …", async () => {
		const res = await window.rlx.skinReset();
		if (!res.ok) {
			skinMsg(res.error, "error");
			return;
		}
		skinMsg("Skin wurde auf den Standard zurückgesetzt.", "ok");
		bumpAccountImages();
	});
});

// ---------- Clips ----------

let clipsTimer = null;
let clipsSig = "";

function clipTime(s) {
	const m = Math.floor(s / 60);
	return m + ":" + String(Math.round(s % 60)).padStart(2, "0");
}

function clipSize(b) {
	return b >= 1048576 ? (b / 1048576).toFixed(1) + " MB" : Math.max(1, Math.round(b / 1024)) + " KB";
}

async function clipsRefresh(force) {
	let list = [];
	try { list = await window.rlx.clipsList(); } catch { return; }
	const sig = list.map((c) => [c.id, c.state, c.size, c.error].join(":")).join("|");
	if (!force && sig === clipsSig) return;
	clipsSig = sig;
	const box = $("clip-list");
	box.innerHTML = "";
	$("clip-empty").hidden = list.length > 0;
	const labels = { recording: "Wird aufgenommen …", queued: "Wartet …", encoding: "Wird umgewandelt …", error: "Fehler", ready: "Fertig" };
	for (const c of list) {
		const row = document.createElement("div");
		row.className = "item card clip";
		const thumb = document.createElement(c.thumb ? "img" : "div");
		thumb.className = "clip-thumb";
		if (c.thumb) thumb.src = c.thumb;
		const info = document.createElement("div");
		info.className = "info";
		const title = document.createElement("div");
		title.className = "title";
		title.textContent = new Date(c.created).toLocaleString();
		const meta = document.createElement("div");
		meta.className = "meta";
		meta.textContent = clipTime(c.seconds) + (c.size ? " · " + clipSize(c.size) : "");
		const state = document.createElement("div");
		state.className = "clip-state " + c.state;
		state.textContent = labels[c.state] || c.state;
		info.append(title, meta, state);
		if (c.state === "error") {
			const err = document.createElement("div");
			err.className = "desc";
			err.textContent = c.error === "ffmpeg"
				? "Das Videoprogramm fehlt. Die Bilder liegen im Clip-Ordner."
				: c.error;
			info.append(err);
		}
		const actions = document.createElement("div");
		actions.className = "clip-actions";
		if (c.state === "ready") {
			const play = document.createElement("button");
			play.className = "solid small";
			play.textContent = "Abspielen";
			play.addEventListener("click", () => window.rlx.clipsPlay(c.id));
			actions.append(play);
		}
		if (c.state === "error") {
			const retry = document.createElement("button");
			retry.className = "ghost";
			retry.textContent = "Erneut versuchen";
			retry.addEventListener("click", async () => { await window.rlx.clipsRetry(c.id); clipsRefresh(true); });
			actions.append(retry);
		}
		if (c.state !== "recording" && c.state !== "encoding") {
			const del = document.createElement("button");
			del.className = "ghost";
			del.textContent = "Löschen";
			del.addEventListener("click", async () => {
				if (!confirm("Diesen Clip löschen?")) return;
				await window.rlx.clipsDelete(c.id);
				clipsRefresh(true);
			});
			actions.append(del);
		}
		row.append(thumb, info, actions);
		box.append(row);
	}
}

async function clipsOpen() {
	await clipsRefresh(true);
	if (clipsTimer) clearInterval(clipsTimer);
	clipsTimer = setInterval(() => {
		const view = $("view-clips");
		if (!view || !view.classList.contains("active")) {
			clearInterval(clipsTimer);
			clipsTimer = null;
			return;
		}
		clipsRefresh(false);
	}, 3000);
}

$("clips-folder").addEventListener("click", () => window.rlx.clipsFolder());
