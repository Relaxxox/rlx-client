const { app, BrowserWindow, ipcMain, shell } = require("electron");
const path = require("path");
const fs = require("fs");
const { execFile } = require("child_process");
const { promisify } = require("util");
const { Client } = require("minecraft-launcher-core");

const execFileAsync = promisify(execFile);

const MC_VERSION = "1.21.11";
const FABRIC_API_ID = "P7dR8mSH"; // Modrinth-Projekt-ID der Fabric API
const ROOT = path.join(app.getPath("appData"), ".rlxclient");
const PROFILES_FILE = path.join(ROOT, "profiles.json");
const SETTINGS_FILE = path.join(ROOT, "launcher.json");
const LOG_FILE = path.join(ROOT, "launcher.log");
const UA = { "User-Agent": "RLX-Launcher/0.2.0 (rlx-client)" };

let win = null;
let busy = false;
let mcAuth = null; // Minecraft-Login (msmc), nur im Speicher

// ---------- Hilfsfunktionen ----------

function log(line) {
	try {
		fs.mkdirSync(ROOT, { recursive: true });
		fs.appendFileSync(LOG_FILE, `[${new Date().toISOString()}] ${line}\n`);
	} catch {
		/* Log ist optional */
	}
}

function send(channel, payload) {
	if (win && !win.isDestroyed()) {
		win.webContents.send(channel, payload);
	}
}

function status(text) {
	log(text);
	send("status", text);
}

function loadSettings() {
	try {
		return { ramGb: 3, ...JSON.parse(fs.readFileSync(SETTINGS_FILE, "utf8")) };
	} catch {
		return { ramGb: 3 };
	}
}

function saveSettings(settings) {
	fs.mkdirSync(ROOT, { recursive: true });
	fs.writeFileSync(SETTINGS_FILE, JSON.stringify(settings, null, 2));
}

async function download(url, dest, onProgress) {
	fs.mkdirSync(path.dirname(dest), { recursive: true });
	const res = await fetch(url, { headers: UA });
	if (!res.ok) {
		throw new Error(`Download fehlgeschlagen (${res.status}): ${url}`);
	}
	const total = Number(res.headers.get("content-length")) || 0;
	const tmp = dest + ".part";
	const out = fs.createWriteStream(tmp);
	const reader = res.body.getReader();
	let got = 0;
	for (;;) {
		const { done, value } = await reader.read();
		if (done) break;
		out.write(value);
		got += value.length;
		if (onProgress && total) onProgress(got / total);
	}
	await new Promise((resolve, reject) => {
		out.on("error", reject);
		out.end(resolve);
	});
	fs.renameSync(tmp, dest);
}

async function getJson(url) {
	const res = await fetch(url, { headers: UA });
	if (!res.ok) {
		throw new Error(`Anfrage fehlgeschlagen (${res.status}): ${url}`);
	}
	return res.json();
}

// ---------- Profile / Modpacks ----------

function loadProfiles() {
	let data = null;
	try {
		data = JSON.parse(fs.readFileSync(PROFILES_FILE, "utf8"));
	} catch {
		/* noch keine Datei */
	}
	if (!data || !Array.isArray(data.profiles) || data.profiles.length === 0) {
		data = {
			selected: "standard",
			profiles: [{ id: "standard", name: "Standard", mods: [] }],
		};
		saveProfiles(data);
	}
	if (!data.profiles.some((p) => p.id === data.selected)) {
		data.selected = data.profiles[0].id;
	}
	return data;
}

function saveProfiles(data) {
	fs.mkdirSync(ROOT, { recursive: true });
	fs.writeFileSync(PROFILES_FILE, JSON.stringify(data, null, 2));
}

function profileDir(id) {
	return path.join(ROOT, "profiles", id);
}

function profileModsDir(id) {
	return path.join(profileDir(id), "mods");
}

function findProfile(data, id) {
	const profile = data.profiles.find((p) => p.id === id);
	if (!profile) throw new Error("Modpack nicht gefunden.");
	return profile;
}

function slug(name) {
	const base = name
		.toLowerCase()
		.replace(/[^a-z0-9]+/g, "-")
		.replace(/^-+|-+$/g, "")
		.slice(0, 24);
	return `${base || "pack"}-${Date.now().toString(36)}`;
}

// ---------- Modrinth ----------

async function searchMods(query, sort) {
	const allowed = ["relevance", "downloads", "newest", "updated"];
	const index = allowed.includes(sort) ? sort : query ? "relevance" : "downloads";
	const params = new URLSearchParams({
		query: query || "",
		facets: JSON.stringify([
			["project_type:mod"],
			[`versions:${MC_VERSION}`],
			["categories:fabric"],
		]),
		index,
		limit: "30",
	});
	const result = await getJson(`https://api.modrinth.com/v2/search?${params}`);
	return result.hits
		.filter((h) => h.project_id !== FABRIC_API_ID) // Fabric API ist automatisch dabei
		.map((h) => ({
			projectId: h.project_id,
			slug: h.slug,
			title: h.title,
			author: h.author,
			description: h.description,
			icon: h.icon_url || "",
			downloads: h.downloads,
		}));
}

async function installMod(profile, projectId, auto, seen) {
	if (projectId === FABRIC_API_ID || seen.has(projectId)) return;
	seen.add(projectId);
	if (profile.mods.some((m) => m.projectId === projectId)) return;

	const params = new URLSearchParams({
		game_versions: JSON.stringify([MC_VERSION]),
		loaders: JSON.stringify(["fabric"]),
	});
	const versions = await getJson(`https://api.modrinth.com/v2/project/${projectId}/version?${params}`);
	const version = versions.find((v) => v.version_type === "release") || versions[0];
	if (!version) {
		throw new Error(`Keine Fabric-Version für ${MC_VERSION} gefunden.`);
	}

	// Pflicht-Abhängigkeiten zuerst
	for (const dep of version.dependencies || []) {
		if (dep.dependency_type === "required" && dep.project_id) {
			await installMod(profile, dep.project_id, true, seen);
		}
	}

	const file = version.files.find((f) => f.primary) || version.files[0];
	const info = await getJson(`https://api.modrinth.com/v2/project/${projectId}`);
	const filename = path.basename(file.filename);
	const modsDir = profileModsDir(profile.id);
	fs.mkdirSync(modsDir, { recursive: true });

	status(`${info.title} wird heruntergeladen …`);
	await download(file.url, path.join(modsDir, filename));

	profile.mods.push({
		projectId,
		title: info.title,
		filename,
		enabled: true,
		auto: Boolean(auto),
	});
}

function modPath(profile, mod) {
	const base = path.join(profileModsDir(profile.id), mod.filename);
	return mod.enabled ? base : base + ".disabled";
}

// ---------- Java 21 ----------

function findJava() {
	const runtime = path.join(ROOT, "runtime");
	if (!fs.existsSync(runtime)) return null;
	for (const entry of fs.readdirSync(runtime, { withFileTypes: true })) {
		if (!entry.isDirectory()) continue;
		const exe = path.join(runtime, entry.name, "bin", "javaw.exe");
		if (fs.existsSync(exe)) return exe;
	}
	return null;
}

async function ensureJava() {
	let java = findJava();
	if (java) return java;

	const runtime = path.join(ROOT, "runtime");
	const zip = path.join(runtime, "java21.zip");
	status("Java 21 wird heruntergeladen …");
	await download(
		"https://api.adoptium.net/v3/binary/latest/21/ga/windows/x64/jre/hotspot/normal/eclipse",
		zip,
		(p) => send("progress", p)
	);
	status("Java wird entpackt …");
	send("progress", null);
	await execFileAsync(
		"powershell",
		[
			"-NoProfile",
			"-Command",
			`Expand-Archive -LiteralPath '${zip}' -DestinationPath '${runtime}' -Force`,
		],
		{ windowsHide: true }
	);
	fs.unlinkSync(zip);

	java = findJava();
	if (!java) throw new Error("Java wurde heruntergeladen, aber nicht gefunden.");
	return java;
}

// ---------- Fabric + Kern-Mods ----------

async function ensureFabric() {
	status("Fabric wird vorbereitet …");
	const list = await getJson(`https://meta.fabricmc.net/v2/versions/loader/${MC_VERSION}`);
	const entry = list.find((e) => e.loader && e.loader.stable) || list[0];
	if (!entry) throw new Error(`Kein Fabric Loader für ${MC_VERSION} gefunden.`);

	const profile = await getJson(
		`https://meta.fabricmc.net/v2/versions/loader/${MC_VERSION}/${entry.loader.version}/profile/json`
	);
	const dir = path.join(ROOT, "versions", profile.id);
	fs.mkdirSync(dir, { recursive: true });
	fs.writeFileSync(path.join(dir, `${profile.id}.json`), JSON.stringify(profile, null, 2));
	return profile.id;
}

async function ensureFabricApi(profile) {
	status("Fabric API wird geprüft …");
	const q = new URLSearchParams({
		game_versions: JSON.stringify([MC_VERSION]),
		loaders: JSON.stringify(["fabric"]),
	});
	const versions = await getJson(`https://api.modrinth.com/v2/project/fabric-api/version?${q}`);
	const version = versions.find((v) => v.version_type === "release") || versions[0];
	if (!version) throw new Error(`Keine Fabric API für ${MC_VERSION} gefunden.`);

	const file = version.files.find((f) => f.primary) || version.files[0];
	const modsDir = profileModsDir(profile.id);
	fs.mkdirSync(modsDir, { recursive: true });

	const tracked = new Set(profile.mods.flatMap((m) => [m.filename, m.filename + ".disabled"]));
	for (const name of fs.readdirSync(modsDir)) {
		if (name.toLowerCase().startsWith("fabric-api") && name !== file.filename && !tracked.has(name)) {
			fs.unlinkSync(path.join(modsDir, name));
		}
	}

	const dest = path.join(modsDir, file.filename);
	if (!fs.existsSync(dest)) {
		status("Fabric API wird heruntergeladen …");
		await download(file.url, dest, (p) => send("progress", p));
	}
}

function installRlxMod(profile) {
	const source = app.isPackaged
		? path.join(process.resourcesPath, "rlx-mod.jar")
		: path.join(__dirname, "mod", "rlx-mod.jar");
	if (!fs.existsSync(source)) {
		throw new Error("RLX-Mod nicht im Launcher gefunden (rlx-mod.jar fehlt).");
	}
	const modsDir = profileModsDir(profile.id);
	fs.mkdirSync(modsDir, { recursive: true });
	fs.copyFileSync(source, path.join(modsDir, "rlx-client.jar"));
}

// ---------- Microsoft-Login ----------

async function login() {
	if (mcAuth) return mcAuth;
	status("Microsoft-Anmeldung …");
	const msmc = await import("msmc");
	const Auth = msmc.Auth || (msmc.default && msmc.default.Auth);
	if (!Auth) throw new Error("msmc konnte nicht geladen werden.");

	const authManager = new Auth("select_account");
	const xbox = await authManager.launch("electron", { width: 520, height: 700 });
	const minecraft = await xbox.getMinecraft();
	mcAuth = minecraft;
	send("account", minecraft.profile ? minecraft.profile.name : "Angemeldet");
	return mcAuth;
}

// ---------- Spiel starten ----------

async function play(profileId, ramGb) {
	if (busy) return;
	busy = true;
	send("state", "busy");
	try {
		const data = loadProfiles();
		const profile = findProfile(data, profileId);
		data.selected = profile.id;
		saveProfiles(data);
		saveSettings({ ramGb });

		const auth = await login();
		const java = await ensureJava();
		const fabricId = await ensureFabric();
		await ensureFabricApi(profile);
		installRlxMod(profile);

		status(`Minecraft wird gestartet (${profile.name}) …`);
		send("progress", null);

		const launcher = new Client();
		launcher.on("progress", (e) => {
			if (e && e.total) send("progress", e.task / e.total);
			status(`Lade ${e && e.type ? e.type : "Dateien"} …`);
		});
		launcher.on("debug", (e) => log(`[debug] ${e}`));
		launcher.on("data", (e) => {
			log(`[game] ${e}`);
			send("state", "running");
			send("status", "Minecraft läuft");
			send("progress", 0);
		});
		launcher.on("close", (code) => {
			log(`Spiel beendet (Code ${code})`);
			busy = false;
			send("state", "idle");
			send("status", code === 0 ? "Bereit" : `Spiel beendet (Code ${code}). Siehe Log.`);
			send("progress", 0);
		});

		fs.mkdirSync(profileDir(profile.id), { recursive: true });
		const proc = await launcher.launch({
			authorization: auth.mclc(),
			root: ROOT,
			javaPath: java,
			version: { number: MC_VERSION, type: "release", custom: fabricId },
			memory: { max: `${ramGb}G`, min: "1G" },
			overrides: {
				gameDirectory: profileDir(profile.id),
				detached: false,
			},
		});
		if (!proc) throw new Error("Minecraft konnte nicht gestartet werden. Siehe Log.");
	} catch (err) {
		log(`FEHLER: ${err && err.stack ? err.stack : err}`);
		busy = false;
		send("state", "idle");
		send("progress", 0);
		send("status", `Fehler: ${err && err.message ? err.message : err}`);
	}
}

// ---------- Fenster + IPC ----------

function createWindow() {
	win = new BrowserWindow({
		width: 1000,
		height: 640,
		minWidth: 860,
		minHeight: 560,
		backgroundColor: "#0d0d14",
		autoHideMenuBar: true,
		title: "RLX Launcher",
		webPreferences: {
			preload: path.join(__dirname, "preload.js"),
			contextIsolation: true,
			nodeIntegration: false,
		},
	});
	win.loadFile(path.join(__dirname, "index.html"));
}

function handle(channel, fn) {
	ipcMain.handle(channel, async (_e, ...args) => {
		try {
			return { ok: true, data: await fn(...args) };
		} catch (err) {
			log(`FEHLER (${channel}): ${err && err.stack ? err.stack : err}`);
			return { ok: false, error: err && err.message ? err.message : String(err) };
		}
	});
}

handle("settings", () => loadSettings());
handle("profiles:list", () => loadProfiles());

handle("profiles:create", (name) => {
	const clean = String(name || "").trim().slice(0, 40);
	if (!clean) throw new Error("Bitte einen Namen eingeben.");
	const data = loadProfiles();
	const id = slug(clean);
	data.profiles.push({ id, name: clean, mods: [] });
	data.selected = id;
	saveProfiles(data);
	fs.mkdirSync(profileModsDir(id), { recursive: true });
	return data;
});

handle("profiles:select", (id) => {
	const data = loadProfiles();
	findProfile(data, id);
	data.selected = id;
	saveProfiles(data);
	return data;
});

handle("profiles:delete", (id) => {
	const data = loadProfiles();
	if (data.profiles.length <= 1) throw new Error("Das letzte Modpack kann nicht gelöscht werden.");
	findProfile(data, id);
	data.profiles = data.profiles.filter((p) => p.id !== id);
	if (data.selected === id) data.selected = data.profiles[0].id;
	saveProfiles(data);
	fs.rmSync(profileDir(id), { recursive: true, force: true });
	return data;
});

handle("mods:search", (query, sort) => searchMods(String(query || ""), String(sort || "")));

ipcMain.handle("open-mod", (_e, slug) => {
	const clean = String(slug || "").replace(/[^a-zA-Z0-9_-]/g, "");
	if (!clean) return "";
	return shell.openExternal(`https://modrinth.com/mod/${clean}`);
});

handle("mods:add", async (profileId, projectId) => {
	const data = loadProfiles();
	const profile = findProfile(data, profileId);
	await installMod(profile, String(projectId), false, new Set());
	saveProfiles(data);
	status("Bereit");
	return data;
});

handle("mods:toggle", (profileId, projectId) => {
	const data = loadProfiles();
	const profile = findProfile(data, profileId);
	const mod = profile.mods.find((m) => m.projectId === projectId);
	if (!mod) throw new Error("Mod nicht gefunden.");
	const from = modPath(profile, mod);
	mod.enabled = !mod.enabled;
	const to = modPath(profile, mod);
	if (fs.existsSync(from)) fs.renameSync(from, to);
	saveProfiles(data);
	return data;
});

handle("mods:remove", (profileId, projectId) => {
	const data = loadProfiles();
	const profile = findProfile(data, profileId);
	const mod = profile.mods.find((m) => m.projectId === projectId);
	if (!mod) throw new Error("Mod nicht gefunden.");
	const file = modPath(profile, mod);
	if (fs.existsSync(file)) fs.unlinkSync(file);
	profile.mods = profile.mods.filter((m) => m.projectId !== projectId);
	saveProfiles(data);
	return data;
});

ipcMain.handle("play", (_e, profileId, ramGb) => play(String(profileId), Number(ramGb) || 3));

ipcMain.handle("open-folder", (_e, profileId) => {
	const dir = profileId ? profileDir(String(profileId)) : ROOT;
	fs.mkdirSync(dir, { recursive: true });
	return shell.openPath(dir);
});

ipcMain.handle("open-log", () => {
	if (fs.existsSync(LOG_FILE)) return shell.openPath(LOG_FILE);
	return "";
});

app.whenReady().then(createWindow);
app.on("window-all-closed", () => app.quit());
