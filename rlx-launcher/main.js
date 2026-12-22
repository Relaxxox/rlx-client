const { app, BrowserWindow, ipcMain, shell, screen, dialog, safeStorage, nativeImage } = require("electron");
const os = require("os");
const crypto = require("crypto");
const path = require("path");
const fs = require("fs");
const { execFile, spawn } = require("child_process");
const { promisify } = require("util");
const { Client } = require("minecraft-launcher-core");
const DEFAULT_SKINS = require("./defaultskins.js");

const execFileAsync = promisify(execFile);

const DEFAULT_MC = "1.21.11";
const RLX_MC = "1.21.11"; // Nur fuer diese Version ist die RLX-Mod gebaut
const FABRIC_API_ID = "P7dR8mSH"; // Modrinth-Projekt-ID der Fabric API
const FALLBACK_VERSIONS = ["1.21.11", "1.21.8", "1.21.4", "1.20.6", "1.20.4", "1.20.1", "1.19.4", "1.18.2"];
const ROOT = path.join(app.getPath("appData"), ".rlxclient");
const PROFILES_FILE = path.join(ROOT, "profiles.json");
const SETTINGS_FILE = path.join(ROOT, "launcher.json");
const LOG_FILE = path.join(ROOT, "launcher.log");
const UA = { "User-Agent": "RLX-Launcher/0.4.0 (rlx-client)" };

let win = null;
let busy = false;
let cancelled = false;
let gameProc = null;
let mcAuth = null; // Minecraft-Login (msmc), nur im Speicher

const LINKS = {
	discord: "https://discord.gg/DgP92Rptg",
	skin: "https://www.minecraft.net/en-us/msaprofile/mygames/editskin",
	cape: "https://www.minecraft.net/en-us/msaprofile/mygames/editprofile",
};
const IRIS_ID = "YL57xq9U"; // Iris Shaders (holt Sodium als Abhaengigkeit)
const TYPE_DIRS = { resourcepack: "resourcepacks", shader: "shaderpacks" };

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

const DEFAULT_SETTINGS = { ramGb: 3, accent: "#7c5cff", bgColor: "#0d0d14", bgImage: "", xmas: false };

function loadSettings() {
	try {
		return { ...DEFAULT_SETTINGS, ...JSON.parse(fs.readFileSync(SETTINGS_FILE, "utf8")) };
	} catch {
		return { ...DEFAULT_SETTINGS };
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
		if (!Array.isArray(p.extras)) p.extras = [];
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

async function searchMods(query, sort, mcVersion, type) {
	const version = /^1\.\d+(\.\d+)?$/.test(mcVersion) ? mcVersion : DEFAULT_MC;
	const allowed = ["relevance", "downloads", "newest", "updated"];
	const index = allowed.includes(sort) ? sort : query ? "relevance" : "downloads";
	const kind = ["mod", "resourcepack", "shader", "modpack"].includes(type) ? type : "mod";
	const facets = [[`project_type:${kind}`], [`versions:${version}`]];
	if (kind === "mod" || kind === "modpack") facets.push(["categories:fabric"]);
	const params = new URLSearchParams({
		query: query || "",
		facets: JSON.stringify(facets),
		index,
		limit: "30",
	});
	const result = await getJson(`https://api.modrinth.com/v2/search?${params}`);
	return result.hits
		.filter((h) => h.project_id !== FABRIC_API_ID) // Fabric API ist automatisch dabei
		.map((h) => ({
			projectId: h.project_id,
			slug: h.slug,
			type: kind,
			title: h.title,
			author: h.author,
			description: h.description,
			icon: h.icon_url || "",
			downloads: h.downloads,
		}));
}

/** Resourcepack oder Shader in den passenden Ordner laden. */
async function installExtra(profile, projectId, type) {
	profile.extras = profile.extras || [];
	if (profile.extras.some((x) => x.projectId === projectId)) return;
	const withVersion = new URLSearchParams({ game_versions: JSON.stringify([profile.mcVersion]) });
	let versions = await getJson(`https://api.modrinth.com/v2/project/${projectId}/version?${withVersion}`);
	if (!versions.length) versions = await getJson(`https://api.modrinth.com/v2/project/${projectId}/version`);
	const version = versions.find((v) => v.version_type === "release") || versions[0];
	if (!version) throw new Error("Keine passende Version gefunden.");
	const file = version.files.find((f) => f.primary) || version.files[0];
	const info = await getJson(`https://api.modrinth.com/v2/project/${projectId}`);
	const filename = path.basename(file.filename);
	if (type === "shader") {
		status("Iris (Shader-Unterstützung) wird installiert …");
		await installMod(profile, IRIS_ID, true, new Set());
	}
	const dir = path.join(profileDir(profile.id), TYPE_DIRS[type]);
	status(`${info.title} wird heruntergeladen …`);
	await download(file.url, path.join(dir, filename));
	profile.extras.push({ projectId, title: info.title, filename, type });
}

/** Modrinth-Modpack (.mrpack) als neues Modpack im Launcher anlegen. */
async function installModpack(data, projectId) {
	const q = new URLSearchParams({ loaders: JSON.stringify(["fabric"]) });
	const versions = await getJson(`https://api.modrinth.com/v2/project/${projectId}/version?${q}`);
	const version = versions.find((v) => v.version_type === "release") || versions[0];
	if (!version) throw new Error("Keine Fabric-Version dieses Modpacks gefunden.");
	const file = version.files.find((f) => f.primary) || version.files[0];
	const info = await getJson(`https://api.modrinth.com/v2/project/${projectId}`);

	const tmp = fs.mkdtempSync(path.join(os.tmpdir(), "rlx-pack-"));
	const zip = path.join(tmp, "pack.zip");
	const out = path.join(tmp, "out");
	status(`${info.title} wird heruntergeladen …`);
	await download(file.url, zip, (p) => send("progress", p));
	status("Modpack wird entpackt …");
	send("progress", null);
	await execFileAsync(
		"powershell",
		["-NoProfile", "-Command", `Expand-Archive -LiteralPath '${zip}' -DestinationPath '${out}' -Force`],
		{ windowsHide: true }
	);

	const index = JSON.parse(fs.readFileSync(path.join(out, "modrinth.index.json"), "utf8"));
	const deps = index.dependencies || {};
	if (!deps.minecraft) throw new Error("Modpack hat keine Minecraft-Version.");
	if (!deps["fabric-loader"]) throw new Error("Dieses Modpack braucht Forge/NeoForge/Quilt. Der Launcher kann nur Fabric-Modpacks.");

	const id = slug(info.title);
	const root = profileDir(id);
	const profile = { id, name: String(info.title).slice(0, 40), mcVersion: deps.minecraft, mods: [], extras: [] };

	const files = (index.files || []).filter((f) => !(f.env && f.env.client === "unsupported"));
	let n = 0;
	for (const f of files) {
		n += 1;
		const dest = path.resolve(root, f.path);
		if (!dest.startsWith(path.resolve(root) + path.sep)) continue; // kein Ausbruch aus dem Ordner
		status(`Modpack-Datei ${n}/${files.length} …`);
		send("progress", n / files.length);
		await download(f.downloads[0], dest);
		if (/^mods[\\/]/.test(f.path) && /\.jar$/i.test(f.path)) {
			const filename = path.basename(f.path);
			profile.mods.push({ projectId: "file:" + filename, title: filename.replace(/\.jar$/i, ""), filename, enabled: true, auto: true });
		}
	}
	for (const sub of ["overrides", "client-overrides"]) {
		const src = path.join(out, sub);
		if (fs.existsSync(src)) fs.cpSync(src, root, { recursive: true });
	}
	fs.rmSync(tmp, { recursive: true, force: true });

	data.profiles.push(profile);
	data.selected = id;
	saveProfiles(data);
	return profile;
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
		const cfg = path.join(dir, entry.name, "lib", "jvm.cfg");
		if (fs.existsSync(exe) && fs.existsSync(cfg)) return exe; // nur komplette Java-Installationen
	}
	return null;
}

async function ensureJava(major) {
	let java = findJava(major);
	if (java) return java;
	// Kaputte oder unvollstaendige Installation entfernen und neu laden
	fs.rmSync(path.join(ROOT, "runtime", `java${major}`), { recursive: true, force: true });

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

function accountInfo() {
	if (!mcAuth || !mcAuth.profile) return null;
	return { name: mcAuth.profile.name, uuid: mcAuth.profile.id };
}

const TOKEN_FILE = path.join(ROOT, "account.dat");
let xboxAuth = null;

async function getAuthClass() {
	const msmc = await import("msmc");
	const Auth = msmc.Auth || (msmc.default && msmc.default.Auth);
	if (!Auth) throw new Error("msmc konnte nicht geladen werden.");
	return Auth;
}

const ACCOUNTS_FILE = path.join(ROOT, "accounts.dat");

/** Alle gespeicherten Accounts (verschluesselt, an dein Windows-Konto gebunden). */
function loadAccounts() {
	const empty = { active: "", list: [] };
	try {
		if (!safeStorage.isEncryptionAvailable()) return empty;
		if (fs.existsSync(ACCOUNTS_FILE)) {
			const data = JSON.parse(safeStorage.decryptString(fs.readFileSync(ACCOUNTS_FILE)));
			return { active: String(data.active || ""), list: Array.isArray(data.list) ? data.list : [] };
		}
		if (fs.existsSync(TOKEN_FILE)) {
			// alte Version: ein einzelner Account
			const token = safeStorage.decryptString(fs.readFileSync(TOKEN_FILE));
			return { active: "legacy", list: [{ uuid: "legacy", name: "Account", token, expired: false }] };
		}
	} catch (err) {
		log(`Accounts konnten nicht gelesen werden: ${err}`);
	}
	return empty;
}

function saveAccounts(data) {
	try {
		if (!safeStorage.isEncryptionAvailable()) return;
		fs.mkdirSync(ROOT, { recursive: true });
		fs.writeFileSync(ACCOUNTS_FILE, safeStorage.encryptString(JSON.stringify(data)));
	} catch (err) {
		log(`Accounts konnten nicht gespeichert werden: ${err}`);
	}
}

function readToken() {
	const data = loadAccounts();
	const entry = data.list.find((x) => x.uuid === data.active);
	return entry && entry.token ? entry.token : null;
}

/** Entfernt den aktiven Account aus der Liste (Abmelden). */
function forgetToken() {
	const data = loadAccounts();
	data.list = data.list.filter((x) => x.uuid !== data.active);
	data.active = "";
	saveAccounts(data);
	try {
		fs.unlinkSync(TOKEN_FILE);
	} catch {
		/* war nicht da */
	}
}

function rememberLogin(xbox) {
	if (!xbox || typeof xbox.save !== "function" || !mcAuth || !mcAuth.profile) return;
	const data = loadAccounts();
	data.list = data.list.filter((x) => x.uuid !== "legacy");
	const id = mcAuth.profile.id;
	const rec = { uuid: id, name: mcAuth.profile.name, token: xbox.save(), expired: false };
	const old = data.list.find((x) => x.uuid === id);
	if (old) Object.assign(old, rec);
	else data.list.push(rec);
	data.active = id;
	saveAccounts(data);
}

function markExpired() {
	const data = loadAccounts();
	const entry = data.list.find((x) => x.uuid === data.active);
	if (entry) {
		entry.expired = true;
		saveAccounts(data);
	}
}

function accountList() {
	const data = loadAccounts();
	return {
		active: mcAuth && mcAuth.profile ? mcAuth.profile.id : "",
		list: data.list.map((x) => ({ uuid: x.uuid, name: x.name, expired: Boolean(x.expired) })),
	};
}

/** Beim Start: gespeicherten Account automatisch wiederherstellen. */
async function restoreLogin() {
	const token = readToken();
	if (!token) return;
	try {
		status("Account wird wiederhergestellt …");
		const Auth = await getAuthClass();
		const xbox = await new Auth("select_account").refresh(token);
		const minecraft = await xbox.getMinecraft();
		xboxAuth = xbox;
		mcAuth = minecraft;
		rememberLogin(xbox);
		send("account", accountInfo());
		status("Bereit");
	} catch (err) {
		log(`Auto-Anmeldung fehlgeschlagen: ${err && err.message ? err.message : err}`);
		markExpired();
		status("Bitte neu anmelden.");
	}
}

async function login(force) {
	if (mcAuth && !force) {
		// Sitzung noch gueltig? Sonst still erneuern.
		try {
			if (typeof mcAuth.validate === "function" && !(await mcAuth.validate())) {
				const token = readToken();
				if (token) {
					const Auth = await getAuthClass();
					xboxAuth = await new Auth("select_account").refresh(token);
					mcAuth = await xboxAuth.getMinecraft();
					rememberLogin(xboxAuth);
				}
			}
		} catch (err) {
			log(`Sitzung konnte nicht erneuert werden: ${err}`);
			mcAuth = null;
		}
		if (mcAuth) return mcAuth;
	}
	status("Microsoft-Anmeldung …");
	const Auth = await getAuthClass();
	const xbox = await new Auth("select_account").launch("electron", { width: 520, height: 700 });
	const minecraft = await xbox.getMinecraft();
	xboxAuth = xbox;
	mcAuth = minecraft;
	rememberLogin(xbox);
	send("account", accountInfo());
	status("Bereit");
	return mcAuth;
}

// ---------- Mod-Updates (ueber Datei-Hashes bei Modrinth) ----------

async function postJson(url, body) {
	const res = await fetch(url, {
		method: "POST",
		headers: { ...UA, "Content-Type": "application/json" },
		body: JSON.stringify(body),
	});
	if (!res.ok) throw new Error(`Anfrage fehlgeschlagen (${res.status})`);
	return res.json();
}

function sha1Of(file) {
	return crypto.createHash("sha1").update(fs.readFileSync(file)).digest("hex");
}

/** Liefert [{ filename, title, newVersion }] fuer Mods, zu denen es eine neuere Version gibt. */
async function findUpdates(profile) {
	const byHash = new Map();
	for (const mod of profile.mods) {
		const file = modPath(profile, mod);
		if (!fs.existsSync(file)) continue;
		try {
			byHash.set(sha1Of(file), mod);
		} catch {
			/* Datei nicht lesbar */
		}
	}
	if (byHash.size === 0) return [];
	const result = await postJson("https://api.modrinth.com/v2/version_files/update", {
		hashes: [...byHash.keys()],
		algorithm: "sha1",
		loaders: ["fabric"],
		game_versions: [profile.mcVersion],
	});
	const out = [];
	for (const [hash, mod] of byHash) {
		const ver = result[hash];
		if (!ver) continue;
		const same = (ver.files || []).some((f) => f.hashes && f.hashes.sha1 === hash);
		if (!same) out.push({ filename: mod.filename, title: mod.title, newVersion: ver.version_number, _ver: ver });
	}
	return out;
}

async function applyUpdate(profile, filename) {
	const list = await findUpdates(profile);
	const hit = list.find((u) => u.filename === filename);
	if (!hit) return false;
	const mod = profile.mods.find((x) => x.filename === filename);
	const file = hit._ver.files.find((f) => f.primary) || hit._ver.files[0];
	const modsDir = profileModsDir(profile.id);
	const newName = path.basename(file.filename);
	status(`${mod.title} wird aktualisiert …`);
	await download(file.url, path.join(modsDir, newName));
	const old = modPath(profile, mod);
	if (newName !== mod.filename && fs.existsSync(old)) fs.unlinkSync(old);
	mod.filename = newName;
	if (!mod.enabled) fs.renameSync(path.join(modsDir, newName), path.join(modsDir, newName + ".disabled"));
	return true;
}

// ---------- Absturz-Analyse ----------

function latestCrashReport(profileId, since) {
	try {
		const dir = path.join(profileDir(profileId), "crash-reports");
		const files = fs
			.readdirSync(dir)
			.filter((f) => f.endsWith(".txt"))
			.map((f) => ({ f, t: fs.statSync(path.join(dir, f)).mtimeMs }))
			.filter((x) => x.t >= since - 5000)
			.sort((a, b) => b.t - a.t);
		return files.length ? path.join(dir, files[0].f) : null;
	} catch {
		return null;
	}
}

function analyzeCrash(lines, profileId, since, code) {
	const report = latestCrashReport(profileId, since);
	let reportText = "";
	if (report) {
		try {
			reportText = fs.readFileSync(report, "utf8").slice(0, 8000);
		} catch {
			/* egal */
		}
	}
	const text = lines.join("\n") + "\n" + reportText;
	const pick = (re) => {
		const hit = text.split("\n").find((l) => re.test(l));
		return hit ? hit.trim() : "";
	};

	let title = `Minecraft ist abgestürzt (Code ${code})`;
	let reason = "";
	let hint = "Öffne den Log oder kopiere die Details und schicke sie, dann kann man den Fehler genau finden.";

	if (/Incompatible mods found|requires .* of mod|depends on|Could not find required mod|Mod resolution/i.test(text)) {
		title = "Mod-Konflikt oder fehlende Abhängigkeit";
		reason = pick(/requires|depends on|Could not find required|Incompatible/i);
		hint = "Eine Mod passt nicht zu Minecraft oder braucht eine andere Mod. Entferne die zuletzt hinzugefügte Mod im Modpack.";
	} else if (/OutOfMemoryError|Could not reserve enough space|There is insufficient memory/i.test(text)) {
		title = "Zu wenig Arbeitsspeicher";
		reason = pick(/OutOfMemoryError|Could not reserve|insufficient memory/i);
		hint = "Stelle in den Einstellungen mehr RAM ein (bei 8 GB PC höchstens 4 bis 5 GB) und schließe andere Programme.";
	} else if (/UnsupportedClassVersionError|class file version/i.test(text)) {
		title = "Falsche Java-Version";
		reason = pick(/UnsupportedClassVersionError|class file version/i);
		hint = "Eine Mod braucht eine neuere Java-Version als der Launcher nutzt.";
	} else if (/GLFW error|Pixel format not accepted|OpenGL|GL_INVALID|WGL/i.test(text)) {
		title = "Grafik-Fehler";
		reason = pick(/GLFW error|Pixel format|OpenGL|GL_INVALID|WGL/i);
		hint = "Aktualisiere deinen Grafiktreiber (NVIDIA, AMD oder Intel) und starte neu.";
	} else {
		const suspects = reportText.match(/Suspected Mods?:\s*\n([\s\S]*?)\n\n/i);
		const desc = pick(/^Description:/i) || pick(/Exception|Error/);
		reason = desc;
		if (suspects) {
			const mod = suspects[1].trim().split("\n")[0].trim();
			if (mod && !/^none/i.test(mod)) {
				title = "Absturz durch eine Mod";
				hint = `Verdächtige Mod: ${mod}. Schalte sie im Modpack aus oder entferne sie.`;
			}
		}
		const cause = pick(/^Caused by:/i);
		if (cause) reason = reason ? `${reason} · ${cause}` : cause;
	}

	const details = (reportText ? reportText.split("\n").slice(0, 40).join("\n") : lines.slice(-40).join("\n")).slice(0, 4000);
	return { title, reason: reason.slice(0, 300), hint, details, report };
}

// ---------- Spiel starten ----------



async function play(profileId, ramGb) {
	if (busy) return;
	busy = true;
	cancelled = false;
	gameProc = null;
	send("state", "busy");
	const checkCancel = () => {
		if (cancelled) throw new Error("__cancelled");
	};
	try {
		const data = loadProfiles();
		const profile = findProfile(data, profileId);
		data.selected = profile.id;
		saveProfiles(data);

		const auth = await login(false);
		checkCancel();
		const java = await ensureJava(javaMajorFor(profile.mcVersion));
		checkCancel();
		const fabricId = await ensureFabric(profile.mcVersion);
		checkCancel();
		await ensureFabricApi(profile);
		checkCancel();
		installRlxMod(profile);

		status(`Minecraft ${profile.mcVersion} wird gestartet (${profile.name}) …`);
		send("progress", null);

		const gameLines = [];
		const startedAt = Date.now();
		let track = null;
		const flush = () => {
			if (!track) return;
			const now = Date.now();
			const delta = Math.round((now - track.last) / 1000);
			track.last = now;
			if (delta <= 0) return;
			const d = loadProfiles();
			const p = d.profiles.find((x) => x.id === profile.id);
			if (p) {
				p.playSeconds = (p.playSeconds || 0) + delta;
				saveProfiles(d);
			}
		};
		const startTrack = () => {
			if (track) return;
			const d = loadProfiles();
			const p = d.profiles.find((x) => x.id === profile.id);
			if (p) {
				p.sessions = (p.sessions || 0) + 1;
				p.lastPlayed = Date.now();
				saveProfiles(d);
			}
			track = { last: Date.now(), timer: setInterval(flush, 30000) };
		};
		const stopTrack = () => {
			if (!track) return;
			flush();
			clearInterval(track.timer);
			track = null;
		};
		const launcher = new Client();
		launcher.on("progress", (e) => {
			if (e && e.total) send("progress", e.task / e.total);
			status(`Lade ${e && e.type ? e.type : "Dateien"} …`);
		});
		launcher.on("debug", (e) => log(`[debug] ${e}`));
		launcher.on("data", (e) => {
			if (cancelled) return;
			log(`[game] ${e}`);
			startTrack();
			gameLines.push(String(e).trimEnd());
			if (gameLines.length > 500) gameLines.shift();
			send("state", "running");
			send("status", "Minecraft läuft");
			send("progress", 0);
		});
		launcher.on("close", (code) => {
			stopTrack();
			log(`Spiel beendet (Code ${code})`);
			busy = false;
			send("state", "idle");
			send("status", code === 0 ? "Bereit" : `Spiel beendet (Code ${code}). Siehe Log.`);
			send("progress", 0);
			gameProc = null;
			if (cancelled) {
				send("status", "Start abgebrochen");
				return;
			}
			if (code !== 0 && code !== null && code !== undefined) {
				send("crash", analyzeCrash(gameLines, profile.id, startedAt, code));
			}
		});

		fs.mkdirSync(profileDir(profile.id), { recursive: true });
		const proc = await launcher.launch({
			authorization: auth.mclc(),
			root: ROOT,
			javaPath: java,
			version: { number: profile.mcVersion, type: "release", custom: fabricId },
			memory: { max: `${Math.round(ramGb * 1024)}M`, min: `${Math.min(1024, Math.round(ramGb * 1024))}M` },
			customArgs: [`-Drlx.clips=${CLIPS_DIR}`],
			overrides: {
				gameDirectory: profileDir(profile.id),
				detached: false,
			},
		});
		if (!proc) throw new Error("Minecraft konnte nicht gestartet werden. Siehe Log.");
		gameProc = proc;
		if (cancelled) {
			try { proc.kill(); } catch {}
		}
	} catch (err) {
		if (err && err.message === "__cancelled") {
			log("Start abgebrochen");
			busy = false;
			send("state", "idle");
			send("progress", 0);
			send("status", "Start abgebrochen");
			return;
		}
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
		icon: path.join(__dirname, "icon.png"),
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
	if (patch && patch.ramGb) {
		const maxGb = Math.max(1, Math.floor((os.totalmem() / 1073741824) * 4) / 4);
		next.ramGb = Math.min(maxGb, Math.max(0.5, Math.round((Number(patch.ramGb) || 3) * 4) / 4));
	}
	if (patch && typeof patch.bgColor === "string" && /^#[0-9a-fA-F]{6}$/.test(patch.bgColor)) {
		next.bgColor = patch.bgColor;
	}
	if (patch && typeof patch.xmas === "boolean") next.xmas = patch.xmas;
	if (patch && (patch.lang === "de" || patch.lang === "en")) next.lang = patch.lang;
	if (patch && patch.clearBgImage) {
		if (next.bgImage && fs.existsSync(next.bgImage)) fs.unlinkSync(next.bgImage);
		next.bgImage = "";
	}
	if (patch && typeof patch.accent === "string" && /^#[0-9a-fA-F]{6}$/.test(patch.accent)) {
		next.accent = patch.accent;
	}
	saveSettings(next);
	return next;
});

handle("system:info", () => ({
	totalGb: os.totalmem() / 1073741824,
	freeGb: os.freemem() / 1073741824,
}));

handle("bg:pick", async () => {
	const res = await dialog.showOpenDialog(win, {
		title: "Hintergrundbild wählen",
		properties: ["openFile"],
		filters: [{ name: "Bilder", extensions: ["png", "jpg", "jpeg", "webp", "gif"] }],
	});
	const settings = loadSettings();
	if (res.canceled || !res.filePaths[0]) return settings;
	const src = res.filePaths[0];
	if (fs.statSync(src).size > 12 * 1024 * 1024) throw new Error("Bild ist zu groß (max. 12 MB).");
	fs.mkdirSync(ROOT, { recursive: true });
	const dest = path.join(ROOT, "background" + path.extname(src).toLowerCase());
	fs.copyFileSync(src, dest);
	settings.bgImage = dest;
	saveSettings(settings);
	return settings;
});

handle("bg:data", () => {
	const s = loadSettings();
	if (!s.bgImage || !fs.existsSync(s.bgImage)) return "";
	const ext = path.extname(s.bgImage).slice(1).toLowerCase().replace("jpg", "jpeg");
	return `data:image/${ext};base64,` + fs.readFileSync(s.bgImage).toString("base64");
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

handle("profiles:rename", (id, name) => {
	const clean = String(name || "").trim().slice(0, 40);
	if (!clean) throw new Error("Bitte einen Namen eingeben.");
	const data = loadProfiles();
	findProfile(data, id).name = clean;
	saveProfiles(data);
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

handle("mods:search", (query, sort, mcVersion, type) =>
	searchMods(String(query || ""), String(sort || ""), String(mcVersion || ""), String(type || "mod"))
);

handle("account:get", () => accountInfo());
handle("account:login", async () => {
	await login(false);
	return accountInfo();
});
handle("updates:check", async (profileId) => {
	const data = loadProfiles();
	const list = await findUpdates(findProfile(data, profileId));
	return list.map((u) => ({ filename: u.filename, title: u.title, newVersion: u.newVersion }));
});

handle("updates:apply", async (profileId, filename) => {
	const data = loadProfiles();
	const profile = findProfile(data, profileId);
	if (filename) {
		await applyUpdate(profile, String(filename));
	} else {
		const list = await findUpdates(profile);
		for (const u of list) await applyUpdate(profile, u.filename);
	}
	saveProfiles(data);
	status("Bereit");
	return data;
});

// ---------- Clips ----------

const CLIPS_DIR = path.join(ROOT, "clips");
const clipJobs = new Map(); // id -> { state: "queued" | "encoding" | "error", error }

function ffmpegBin() {
	try {
		let p = require("ffmpeg-static");
		if (!p) return null;
		p = p.replace(/app\.asar(?!\.unpacked)/, "app.asar.unpacked");
		return fs.existsSync(p) ? p : null;
	} catch {
		return null;
	}
}

function clipFrames(dir) {
	try {
		return fs.readdirSync(dir).filter((n) => /^frame_\d+\.jpg$/.test(n)).sort();
	} catch {
		return [];
	}
}

function runNextClip() {
	for (const j of clipJobs.values()) if (j.state === "encoding") return;
	for (const [id, j] of clipJobs) {
		if (j.state === "queued") {
			encodeClip(id);
			return;
		}
	}
}

function enqueueClip(id) {
	clipJobs.set(id, { state: "queued" });
	runNextClip();
}

function encodeClip(id) {
	const dir = path.join(CLIPS_DIR, id);
	const bin = ffmpegBin();
	if (!bin) {
		clipJobs.set(id, { state: "error", error: "ffmpeg" });
		runNextClip();
		return;
	}
	const hasList = fs.existsSync(path.join(dir, "list.txt"));
	const input = hasList ? ["-f", "concat", "-safe", "0", "-i", "list.txt"] : ["-framerate", "30", "-i", "frame_%06d.jpg"];
	const args = ["-y", "-hide_banner", "-loglevel", "error", ...input,
		"-vf", "scale=trunc(iw/2)*2:trunc(ih/2)*2,fps=30",
		"-c:v", "libx264", "-preset", "veryfast", "-crf", "23", "-pix_fmt", "yuv420p", "-movflags", "+faststart", "clip.tmp.mp4"];
	clipJobs.set(id, { state: "encoding" });
	let err = "";
	let proc;
	try {
		proc = spawn(bin, args, { cwd: dir, windowsHide: true });
	} catch (e) {
		clipJobs.set(id, { state: "error", error: String(e && e.message || e) });
		runNextClip();
		return;
	}
	proc.stderr.on("data", (d) => { err = (err + d).slice(-500); });
	proc.on("error", (e) => {
		clipJobs.set(id, { state: "error", error: String(e && e.message || e) });
		runNextClip();
	});
	proc.on("close", (code) => {
		const tmp = path.join(dir, "clip.tmp.mp4");
		if (code === 0 && fs.existsSync(tmp)) {
			try {
				const frames = clipFrames(dir);
				if (frames.length) fs.copyFileSync(path.join(dir, frames[Math.floor(frames.length / 2)]), path.join(dir, "thumb.jpg"));
				for (const f of frames) { try { fs.unlinkSync(path.join(dir, f)); } catch {} }
				try { fs.unlinkSync(path.join(dir, "list.txt")); } catch {}
				fs.renameSync(tmp, path.join(dir, "clip.mp4"));
				clipJobs.delete(id);
			} catch (e) {
				clipJobs.set(id, { state: "error", error: String(e && e.message || e) });
			}
		} else {
			try { fs.unlinkSync(tmp); } catch {}
			clipJobs.set(id, { state: "error", error: err.trim() || `Code ${code}` });
		}
		runNextClip();
	});
}

function clipId(id) {
	const s = String(id || "");
	return /^[\w\-]+$/.test(s) ? s : null;
}

ipcMain.handle("clips:list", () => {
	fs.mkdirSync(CLIPS_DIR, { recursive: true });
	const out = [];
	for (const ent of fs.readdirSync(CLIPS_DIR, { withFileTypes: true })) {
		if (!ent.isDirectory() || !clipId(ent.name)) continue;
		const id = ent.name;
		const dir = path.join(CLIPS_DIR, id);
		let st;
		try { st = fs.statSync(dir); } catch { continue; }
		let meta = null;
		try { meta = JSON.parse(fs.readFileSync(path.join(dir, "clip.json"), "utf8")); } catch {}
		const mp4 = path.join(dir, "clip.mp4");
		const hasMp4 = fs.existsSync(mp4);
		const recording = fs.existsSync(path.join(dir, ".recording")) && Date.now() - st.mtimeMs < 60000;
		const frames = clipFrames(dir);
		let state;
		let error = "";
		if (hasMp4) {
			state = "ready";
		} else if (recording) {
			state = "recording";
		} else if (frames.length === 0) {
			continue; // leer oder kaputt
		} else {
			if (!clipJobs.has(id)) enqueueClip(id);
			const job = clipJobs.get(id);
			state = job ? job.state : "queued";
			error = job && job.error ? job.error : "";
		}
		let thumb = null;
		try {
			const tp = path.join(dir, "thumb.jpg");
			const src = fs.existsSync(tp) ? tp : (frames.length ? path.join(dir, frames[Math.floor(frames.length / 2)]) : null);
			if (src && state !== "recording") thumb = nativeImage.createFromPath(src).resize({ width: 320 }).toDataURL();
		} catch {}
		let size = null;
		try { if (hasMp4) size = fs.statSync(mp4).size; } catch {}
		out.push({
			id,
			created: (meta && meta.created) || st.birthtimeMs || st.mtimeMs,
			seconds: meta && meta.seconds ? meta.seconds : frames.length / 30,
			state,
			error,
			size,
			thumb,
		});
	}
	out.sort((a, b) => b.created - a.created);
	return out;
});

ipcMain.handle("clips:play", (_e, id) => {
	const cid = clipId(id);
	if (!cid) return "";
	const mp4 = path.join(CLIPS_DIR, cid, "clip.mp4");
	return fs.existsSync(mp4) ? shell.openPath(mp4) : "";
});

ipcMain.handle("clips:delete", (_e, id) => {
	const cid = clipId(id);
	if (!cid) return false;
	const job = clipJobs.get(cid);
	if (job && job.state === "encoding") return false;
	clipJobs.delete(cid);
	try { fs.rmSync(path.join(CLIPS_DIR, cid), { recursive: true, force: true }); } catch { return false; }
	return true;
});

ipcMain.handle("clips:retry", (_e, id) => {
	const cid = clipId(id);
	if (!cid) return false;
	clipJobs.delete(cid);
	enqueueClip(cid);
	return true;
});

ipcMain.handle("clips:folder", () => {
	fs.mkdirSync(CLIPS_DIR, { recursive: true });
	return shell.openPath(CLIPS_DIR);
});

// ---------- Skin Changer ----------

function pngInfo(buf) {
	if (!Buffer.isBuffer(buf) || buf.length < 33 || buf.readUInt32BE(0) !== 0x89504e47) {
		throw new Error("Das ist keine PNG-Datei.");
	}
	if (buf.length > 2 * 1024 * 1024) throw new Error("Die Datei ist zu groß (max. 2 MB).");
	const w = buf.readUInt32BE(16);
	const h = buf.readUInt32BE(20);
	if (w !== 64 || (h !== 64 && h !== 32)) throw new Error(`Ein Skin muss 64x64 (oder 64x32) Pixel groß sein, die Datei hat ${w}x${h}.`);
	return { w, h };
}

async function mojangJson(url) {
	const res = await fetch(url, { headers: UA });
	if (res.status === 204 || res.status === 404) return null;
	if (res.status === 429) throw new Error("Zu viele Anfragen. Bitte warte einen Moment und versuche es noch einmal.");
	if (!res.ok) throw new Error(`Mojang antwortet nicht (${res.status}).`);
	return res.json();
}

handle("skin:defaults", () => DEFAULT_SKINS);

handle("skin:lookup", async (rawName) => {
	const name = String(rawName || "").trim();
	if (!/^[A-Za-z0-9_]{1,16}$/.test(name)) throw new Error("Bitte einen gültigen Spielernamen eingeben (3-16 Zeichen, nur Buchstaben, Zahlen und _).");
	const who = await mojangJson(`https://api.mojang.com/users/profiles/minecraft/${encodeURIComponent(name)}`);
	if (!who || !who.id) throw new Error(`Spieler "${name}" wurde nicht gefunden.`);
	const profile = await mojangJson(`https://sessionserver.mojang.com/session/minecraft/profile/${who.id}`);
	const prop = profile && Array.isArray(profile.properties) ? profile.properties.find((p) => p.name === "textures") : null;
	if (!prop) throw new Error(`${who.name} hat keinen eigenen Skin.`);
	const tex = JSON.parse(Buffer.from(prop.value, "base64").toString("utf8"));
	const skin = tex && tex.textures && tex.textures.SKIN;
	if (!skin || !skin.url) throw new Error(`${who.name} hat keinen eigenen Skin.`);
	const url = String(skin.url).replace(/^http:/, "https:");
	if (!/^https:\/\/textures\.minecraft\.net\//.test(url)) throw new Error("Unerwartete Skin-Adresse.");
	const res = await fetch(url, { headers: UA });
	if (!res.ok) throw new Error(`Der Skin konnte nicht geladen werden (${res.status}).`);
	const buf = Buffer.from(await res.arrayBuffer());
	pngInfo(buf);
	const model = skin.metadata && skin.metadata.model === "slim" ? "slim" : "classic";
	return { name: who.name, model, data: buf.toString("base64") };
});

handle("skin:pick", async () => {
	const res = await dialog.showOpenDialog(win, {
		title: "Skin wählen",
		properties: ["openFile"],
		filters: [{ name: "Skin (PNG)", extensions: ["png"] }],
	});
	if (res.canceled || !res.filePaths[0]) return null;
	const buf = fs.readFileSync(res.filePaths[0]);
	pngInfo(buf);
	return { name: path.basename(res.filePaths[0]), model: "classic", data: buf.toString("base64") };
});

async function skinToken() {
	const auth = await login(false);
	const token = auth && typeof auth.mclc === "function" ? auth.mclc().access_token : null;
	if (!token) throw new Error("Bitte melde dich zuerst mit deinem Microsoft-Konto an.");
	return token;
}

function skinError(res, text) {
	if (res.status === 401) return "Deine Anmeldung ist abgelaufen. Bitte melde dich im Account-Menü neu an.";
	if (res.status === 429) return "Zu viele Skin-Änderungen. Bitte warte ein paar Minuten.";
	return `Mojang hat den Skin abgelehnt (${res.status}). ${String(text || "").slice(0, 160)}`;
}

handle("skin:apply", async (data, model) => {
	const buf = Buffer.from(String(data || ""), "base64");
	pngInfo(buf);
	const variant = model === "slim" ? "slim" : "classic";
	const token = await skinToken();
	const form = new FormData();
	form.append("variant", variant);
	form.append("file", new Blob([buf], { type: "image/png" }), "skin.png");
	const res = await fetch("https://api.minecraftservices.com/minecraft/profile/skins", {
		method: "POST",
		headers: { ...UA, Authorization: `Bearer ${token}` },
		body: form,
	});
	if (!res.ok) throw new Error(skinError(res, await res.text().catch(() => "")));
	log("Skin geändert.");
	return true;
});

handle("skin:reset", async () => {
	const token = await skinToken();
	const res = await fetch("https://api.minecraftservices.com/minecraft/profile/skins/active", {
		method: "DELETE",
		headers: { ...UA, Authorization: `Bearer ${token}` },
	});
	if (!res.ok) throw new Error(skinError(res, await res.text().catch(() => "")));
	log("Skin zurückgesetzt.");
	return true;
});

handle("accounts:list", () => accountList());

handle("accounts:use", async (uuid) => {
	const data = loadAccounts();
	const entry = data.list.find((x) => x.uuid === String(uuid));
	if (!entry) throw new Error("Account nicht gefunden.");
	if (mcAuth && mcAuth.profile && mcAuth.profile.id === entry.uuid) return accountList();
	try {
		if (!entry.token) throw new Error("kein Token");
		status("Account wird gewechselt …");
		const Auth = await getAuthClass();
		const xbox = await new Auth("select_account").refresh(entry.token);
		const minecraft = await xbox.getMinecraft();
		xboxAuth = xbox;
		mcAuth = minecraft;
		rememberLogin(xbox);
		send("account", accountInfo());
		status("Bereit");
	} catch (err) {
		log(`Account-Wechsel fehlgeschlagen: ${err && err.message ? err.message : err}`);
		const d = loadAccounts();
		const e = d.list.find((x) => x.uuid === entry.uuid);
		if (e) {
			e.expired = true;
			saveAccounts(d);
		}
		status("Bitte neu anmelden.");
		throw new Error("Die Anmeldung ist abgelaufen. Klicke noch einmal auf „Account hinzufügen“ und melde dich neu an.");
	}
	return accountList();
});

handle("accounts:remove", (uuid) => {
	const data = loadAccounts();
	data.list = data.list.filter((x) => x.uuid !== String(uuid));
	if (data.active === String(uuid)) data.active = "";
	saveAccounts(data);
	if (mcAuth && mcAuth.profile && mcAuth.profile.id === String(uuid)) {
		mcAuth = null;
		xboxAuth = null;
		send("account", null);
	}
	return accountList();
});

handle("account:logout", () => {
	forgetToken();
	mcAuth = null;
	xboxAuth = null;
	send("account", null);
	return null;
});
handle("account:switch", async () => {
	await login(true);
	return accountInfo();
});

ipcMain.handle("link", (_e, key) => {
	if (LINKS[key]) return shell.openExternal(LINKS[key]);
	return "";
});

handle("extras:remove", (profileId, projectId) => {
	const data = loadProfiles();
	const profile = findProfile(data, profileId);
	const extra = profile.extras.find((x) => x.projectId === projectId);
	if (!extra) throw new Error("Eintrag nicht gefunden.");
	const file = path.join(profileDir(profile.id), TYPE_DIRS[extra.type], extra.filename);
	if (fs.existsSync(file)) fs.unlinkSync(file);
	profile.extras = profile.extras.filter((x) => x.projectId !== projectId);
	saveProfiles(data);
	return data;
});

ipcMain.handle("open-mod", (_e, slugValue, type) => {
	const clean = String(slugValue || "").replace(/[^a-zA-Z0-9_-]/g, "");
	if (!clean) return "";
	const kind = ["mod", "resourcepack", "shader", "modpack"].includes(type) ? type : "mod";
	return shell.openExternal(`https://modrinth.com/${kind}/${clean}`);
});

handle("mods:add", async (profileId, projectId, type) => {
	const data = loadProfiles();
	if (type === "modpack") {
		await installModpack(data, String(projectId));
		status("Bereit");
		send("progress", 0);
		return data;
	}
	const profile = findProfile(data, profileId);
	if (type === "resourcepack" || type === "shader") {
		await installExtra(profile, String(projectId), type);
	} else {
		await installMod(profile, String(projectId), false, new Set());
	}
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

ipcMain.handle("launch:cancel", () => {
	if (!busy) return false;
	cancelled = true;
	send("status", "Start wird abgebrochen …");
	if (gameProc) {
		try { gameProc.kill(); } catch {}
	}
	return true;
});

ipcMain.handle("play", (_e, profileId, ramGb) => play(String(profileId), Number(ramGb) || 3));

ipcMain.handle("open-folder", (_e, profileId) => {
	const dir = profileId ? profileDir(String(profileId)) : ROOT;
	fs.mkdirSync(dir, { recursive: true });
	return shell.openPath(dir);
});

ipcMain.handle("open-crash", (_e, p) => {
	const target = path.resolve(String(p || ""));
	if (target.startsWith(path.resolve(ROOT) + path.sep) && fs.existsSync(target)) return shell.openPath(target);
	return "";
});

ipcMain.handle("open-log", () => {
	if (fs.existsSync(LOG_FILE)) return shell.openPath(LOG_FILE);
	return "";
});

app.whenReady().then(() => {
	createWindow();
	restoreLogin();
});
app.on("window-all-closed", () => app.quit());
