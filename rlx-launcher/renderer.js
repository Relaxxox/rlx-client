const $ = (id) => document.getElementById(id);

let state = { selected: null, profiles: [] };
let lastResults = [];
let deleteArmed = false;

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

function packsStatus(text, isError) {
	const node = $("packs-status");
	node.textContent = text || "";
	node.classList.toggle("error", Boolean(isError));
}

async function call(promise) {
	const res = await promise;
	if (!res.ok) {
		packsStatus(res.error, true);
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

// ---------- Rendering ----------

function fillSelect(select) {
	select.textContent = "";
	for (const p of state.profiles) {
		const opt = el("option", "", p.name);
		opt.value = p.id;
		select.appendChild(opt);
	}
	select.value = state.selected;
}

function renderInstalled() {
	const list = $("installed");
	list.textContent = "";
	const profile = current();
	if (!profile || profile.mods.length === 0) {
		list.appendChild(el("p", "empty", "Noch keine Mods. Suche rechts nach einer Mod und klicke auf Hinzufügen."));
		return;
	}
	for (const mod of profile.mods) {
		const row = el("div", "item" + (mod.enabled ? "" : " off"));
		const info = el("div", "info");
		info.appendChild(el("div", "title", mod.title));
		if (mod.auto) info.appendChild(el("div", "desc", "Abhängigkeit"));
		row.appendChild(info);

		const toggle = el("button", "ghost", mod.enabled ? "An" : "Aus");
		toggle.addEventListener("click", async () => {
			applyState(await call(window.rlx.toggleMod(profile.id, mod.projectId)));
		});
		const remove = el("button", "ghost", "Entfernen");
		remove.addEventListener("click", async () => {
			applyState(await call(window.rlx.removeMod(profile.id, mod.projectId)));
		});
		row.appendChild(toggle);
		row.appendChild(remove);
		list.appendChild(row);
	}
}

function renderResults() {
	const list = $("results");
	list.textContent = "";
	const profile = current();
	if (lastResults.length === 0) return;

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
			packsStatus("Mod wird installiert …");
			const data = await call(window.rlx.addMod(profile.id, hit.projectId));
			if (data) packsStatus("Mod hinzugefügt.");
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

function render() {
	fillSelect($("profile-play"));
	fillSelect($("profile-packs"));
	renderInstalled();
	renderResults();
	deleteArmed = false;
	$("delete-pack").textContent = "Löschen";
}

async function refresh() {
	applyState(await call(window.rlx.listProfiles()));
}

// ---------- Navigation ----------

for (const btn of document.querySelectorAll(".nav")) {
	btn.addEventListener("click", () => {
		for (const b of document.querySelectorAll(".nav")) b.classList.toggle("active", b === btn);
		for (const v of document.querySelectorAll(".view")) {
			v.classList.toggle("active", v.id === "view-" + btn.dataset.view);
		}
	});
}

// ---------- Modpacks ----------

async function selectProfile(id) {
	applyState(await call(window.rlx.selectProfile(id)));
}

$("profile-play").addEventListener("change", (e) => selectProfile(e.target.value));
$("profile-packs").addEventListener("change", (e) => selectProfile(e.target.value));

$("create-pack").addEventListener("click", async () => {
	const input = $("new-name");
	const data = await call(window.rlx.createProfile(input.value));
	if (data) {
		input.value = "";
		packsStatus("Modpack erstellt.");
		applyState(data);
	}
});

$("new-name").addEventListener("keydown", (e) => {
	if (e.key === "Enter") $("create-pack").click();
});

$("delete-pack").addEventListener("click", async () => {
	if (!deleteArmed) {
		deleteArmed = true;
		$("delete-pack").textContent = "Sicher? Löscht auch Welten";
		return;
	}
	const profile = current();
	const data = await call(window.rlx.deleteProfile(profile.id));
	if (data) packsStatus("Modpack gelöscht.");
	applyState(data);
});

// ---------- Suche ----------

let searchTimer = null;

async function runSearch() {
	packsStatus("Suche …");
	const hits = await call(window.rlx.searchMods($("search").value, $("sort").value));
	if (hits) {
		lastResults = hits;
		packsStatus(hits.length ? "" : "Nichts gefunden.");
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

// ---------- Spielen ----------

const playBtn = $("play");
const bar = $("bar");
const fill = $("fill");

window.rlx.getSettings().then((res) => {
	if (res.ok && res.data && res.data.ramGb) $("ram").value = String(res.data.ramGb);
});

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
	if (profile) window.rlx.play(profile.id, Number($("ram").value));
});

$("folder").addEventListener("click", () => {
	const profile = current();
	window.rlx.openFolder(profile ? profile.id : null);
});
$("log").addEventListener("click", () => window.rlx.openLog());

refresh();
runSearch(); // beliebteste Mods direkt anzeigen
