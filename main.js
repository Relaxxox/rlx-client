const { app, BrowserWindow, ipcMain, shell, screen } = require("electron");
const path = require("path");
const fs = require("fs");
const { execFile } = require("child_process");
const { promisify } = require("util");
const { Client } = require("minecraft-launcher-core");

const execFileAsync = promisify(execFile);

const DEFAULT_MC = "1.21.11";
const RLX_MC = "1.21.11"; // Nur fuer diese Version ist die RLX-Mod gebaut
const FABRIC_API_ID = "P7dR8mSH"; // Modrinth-Projekt-ID der Fabric API
const FALLBACK_VERSIONS = ["1.21.11", "1.21.8", "1.21.4", "1.20.6", "1.20.4", "1.20.1", "1.19.4", "1.18.2"];
const ROOT = path.join(app.getPath("appData"), ".rlxclient");
const PROFILES_FILE = path.join(ROOT, "profiles.json");
const SETTINGS_FILE = path.join(ROOT, "launcher.json");
const LOG_FILE = path.join(ROOT, "launcher.log");
const UA = { "User-Agent": "RLX-Launcher/0.3.0 (rlx-client)" };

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
		return { ramGb: 3, accent: "#7c5cff", ...JSON.parse(fs.readFileSync(SETTINGS_FILE, "utf8")) };
	} catch {
		return { ramGb: 3, accent: "#7c5cff" };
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

// ---------- Minecraft-Versionen ----------

function minorOf(v) {
	return Number(v.split(".")[1]);
}

function patchOf(v) {
	return Number(v.split(".")[2] || 0);
}

/** Welche Java-Version braucht diese Minecraft-Version? */
function javaMajorFor(v) {
	const m = minorOf(v);
	const p = patchOf(v);
	if (m > 20 || (m === 20 && p >= 5)) return 21;
	return 17;
}

async function listVersions() {
	try {
		const all = await getJson("https://meta.fabricmc.net/v2/versions/game");
		const list = all
			.filter((v) => v.stable && /^1\.\d+(\.\d+)?$/.test(v.version))
			.map((v) => v.version)
			.filter((v) => minorOf(v) >= 18);
		if (list.length > 0) return list.slice(0, 40);
	} catch (err) {
		log(`Versionsliste konnte nicht geladen werden: ${err}`);
	}
	return FALLBACK_VERSIONS;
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
			profiles: [{ id: "standard", name: "Standard", mcVersion: DEFAULT_MC, mods: [] }],
		};
		saveProfiles(data);
	}
	for (const p of data.profiles) {
		if (!p.mcVersion) p.mcVersion = DEFAULT_MC;
		if (!Array.isArray(p.mods)) p.mods = [];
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

async function searchMods(query, sort, mcVersion) {
	const version = /^1\.\d+(\.\d+)?$/.test(mcVersion) ? mcVersion : DEFAULT_MC;
	const allowed = ["relevance", "downloads", "newest", "updated"];
	const index = allowed.includes(sort) ? sort : query ? "relevance" : "downloads";
	const params = new URLSearchParams({
		query: query || "",
		facets: JSON.stringify([
			["project_type:mod"],
			[`versions:${version}`],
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
		game_versions: JSON.stringify([profile.mcVersion]),
		loaders: JSON.stringify(["fabric"]),
	});
	const versions = await getJson(`https://api.modrinth.com/v2/project/${projectId}/version?${params}`);
	const version = versions.find((v) => v.version_type === "release") || versions[0];
	if (!version) {
		throw new Error(`Keine Fabric-Version für ${profile.mcVersion} gefunden.`);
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

// ---------- Java ----------

function findJava(major) {
	const dir = path.join(ROOT, "runtime", `java${major}`);
	if (!fs.existsSync(dir)) return null;
	for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
		if (!entry.isDirectory()) continue;
		const exe = path.join(dir, entry.name, "bin", "javaw.exe");
		if (fs.existsSync(exe)) return exe;
	}
	return null;
}

async function ensureJava(major) {
	let java = findJava(major);
	if (java) return java;

	const runtime = path.join(ROOT, "runtime");
	const dest = path.join(runtime, `java${major}`);
	const zip = path.join(runtime, `java${major}.zip`);
	status(`Java ${major} wird heruntergeladen …`);
	await download(
		`https://api.adoptium.net/v3/binary/latest/${major}/ga/windows/x64/jre/hotspot/normal/eclipse`,
		zip,
		(p) => send("progress", p)
	);
	status("Java wird entpackt …");
	send("progress", null);
	fs.mkdirSync(dest, { recursive: true });
	await execFileAsync(
		"powershell",
		[
			"-NoProfile",
			"-Command",
			`Expand-Archive -LiteralPath '${zip}' -DestinationPath '${dest}' -Force`,
		],
		{ windowsHide: true }
	);
	fs.unlinkSync(zip);

	java = findJava(major);
	if (!java) throw new Error(`Java ${major} wurde heruntergeladen, aber nicht gefunden.`);
	return java;
}

// ---------- Fabric + Kern-Mods ----------

async function ensureFabric(mcVersion) {
	status("Fabric wird vorbereitet …");
	const list = await getJson(`https://meta.fabricmc.net/v2/versions/loader/${mcVersion}`);
	const entry = list.find((e) => e.loader && e.loader.stable) || list[0];
	if (!entry) throw new Error(`Kein Fabric Loader für ${mcVersion} gefunden.`);

	const profile = await getJson(
		`https://meta.fabricmc.net/v2/versions/loader/${mcVersion}/${entry.loader.version}/profile/json`
	);
	const dir = path.join(ROOT, "versions", profile.id);
	fs.mkdirSync(dir, { recursive: true });
	fs.writeFileSync(path.join(dir, `${profile.id}.json`), JSON.stringify(profile, null, 2));
	return profile.id;
}

async function ensureFabricApi(profile) {
	status("Fabric API wird geprüft …");
	const q = new URLSearchParams({
		game_versions: JSON.stringify([profile.mcVersion]),
		loaders: JSON.stringify(["fabric"]),
	});
	const versions = await getJson(`https://api.modrinth.com/v2/project/fabric-api/version?${q}`);
	const version = versions.find((v) => v.version_type === "release") || versions[0];
	if (!version) throw new Error(`Keine Fabric API für ${profile.mcVersion} gefunden.`);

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
	const modsDir = profileModsDir(profile.id);
	fs.mkdirSync(modsDir, { recursive: true });
	const target = path.join(modsDir, "rlx-client.jar");

	if (profile.mcVersion !== RLX_MC) {
		// Die RLX-Mod passt nur zu einer Version, sonst wuerde das Spiel nicht starten.
		if (fs.existsSync(target)) fs.unlinkSync(target);
		return;
	}

	const source = app.isPackaged
		? path.join(process.resourcesPath, "rlx-mod.jar")
		: path.join(__dirname, "mod", "rlx-mod.jar");
	if (!fs.existsSync(source)) {
		throw new Error("RLX-Mod nicht im Launcher gefunden (rlx-mod.jar fehlt).");
	}
	fs.copyFileSync(source, target);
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

		const auth = await login();
		const java = await ensureJava(javaMajorFor(profile.mcVersion));
		const fabricId = await ensureFabric(profile.mcVersion);
		await ensureFabricApi(profile);
		installRlxMod(profile);

		status(`Minecraft ${profile.mcVersion} wird gestartet (${profile.name}) …`);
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
			version: { number: profile.mcVersion, type: "release", custom: fabricId },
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
	// Fenstergroesse passend zum Bildschirm (auch bei Windows-Skalierung)
	const area = screen.getPrimaryDisplay().workAreaSize;
	const width = Math.min(1000, area.width - 40);
	const height = Math.min(640, area.height - 40);

	win = new BrowserWindow({
		width,
		height,
		minWidth: Math.min(720, width),
		minHeight: Math.min(480, height),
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

handle("settings:save", (patch) => {
	const next = loadSettings();
	if (patch && patch.ramGb) next.ramGb = Math.min(16, Math.max(1, Number(patch.ramGb) || 3));
	if (patch && typeof patch.accent === "string" && /^#[0-9a-fA-F]{6}$/.test(patch.accent)) {
		next.accent = patch.accent;
	}
	saveSettings(next);
	return next;
});

handle("versions:list", () => listVersions());
handle("profiles:list", () => loadProfiles());

handle("profiles:create", (name, mcVersion) => {
	const clean = String(name || "").trim().slice(0, 40);
	if (!clean) throw new Error("Bitte einen Namen eingeben.");
	const version = String(mcVersion || DEFAULT_MC);
	if (!/^1\.\d+(\.\d+)?$/.test(version)) throw new Error("Ungültige Minecraft-Version.");
	const data = loadProfiles();
	const id = slug(clean);
	data.profiles.push({ id, name: clean, mcVersion: version, mods: [] });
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

handle("mods:search", (query, sort, mcVersion) =>
	searchMods(String(query || ""), String(sort || ""), String(mcVersion || ""))
);

ipcMain.handle("open-mod", (_e, slugValue) => {
	const clean = String(slugValue || "").replace(/[^a-zA-Z0-9_-]/g, "");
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
