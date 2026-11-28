const { contextBridge, ipcRenderer } = require("electron");

contextBridge.exposeInMainWorld("rlx", {
	getSettings: () => ipcRenderer.invoke("settings"),
	listProfiles: () => ipcRenderer.invoke("profiles:list"),
	createProfile: (name) => ipcRenderer.invoke("profiles:create", name),
	selectProfile: (id) => ipcRenderer.invoke("profiles:select", id),
	deleteProfile: (id) => ipcRenderer.invoke("profiles:delete", id),
	searchMods: (query, sort) => ipcRenderer.invoke("mods:search", query, sort),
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
