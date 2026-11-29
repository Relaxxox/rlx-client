const { contextBridge, ipcRenderer } = require("electron");

contextBridge.exposeInMainWorld("rlx", {
	getSettings: () => ipcRenderer.invoke("settings"),
	saveSettings: (patch) => ipcRenderer.invoke("settings:save", patch),
	listVersions: () => ipcRenderer.invoke("versions:list"),
	listProfiles: () => ipcRenderer.invoke("profiles:list"),
	createProfile: (name, mcVersion) => ipcRenderer.invoke("profiles:create", name, mcVersion),
	selectProfile: (id) => ipcRenderer.invoke("profiles:select", id),
	deleteProfile: (id) => ipcRenderer.invoke("profiles:delete", id),
	searchMods: (query, sort, mcVersion) => ipcRenderer.invoke("mods:search", query, sort, mcVersion),
	openMod: (slug) => ipcRenderer.invoke("open-mod", slug),
	addMod: (profileId, projectId) => ipcRenderer.invoke("mods:add", profileId, projectId),
	toggleMod: (profileId, projectId) => ipcRenderer.invoke("mods:toggle", profileId, projectId),
	removeMod: (profileId, projectId) => ipcRenderer.invoke("mods:remove", profileId, projectId),
	play: (profileId, ramGb) => ipcRenderer.invoke("play", profileId, ramGb),
	openFolder: (profileId) => ipcRenderer.invoke("open-folder", profileId),
	openLog: () => ipcRenderer.invoke("open-log"),
	onStatus: (cb) => ipcRenderer.on("status", (_e, v) => cb(v)),
	onProgress: (cb) => ipcRenderer.on("progress", (_e, v) => cb(v)),
	onState: (cb) => ipcRenderer.on("state", (_e, v) => cb(v)),
	onAccount: (cb) => ipcRenderer.on("account", (_e, v) => cb(v)),
});
