// Sprachumschaltung Deutsch <-> Englisch. Der Launcher ist auf Deutsch geschrieben,
// im englischen Modus werden Texte beim Anzeigen uebersetzt (ohne den restlichen Code zu aendern).
(function () {
	const MAP = {
		"🎄 Weihnachten": "🎄 Christmas",
		"Ordner öffnen": "Open folder",
		"Abspielen": "Play",
		"Löschen": "Delete",
		"Erneut versuchen": "Try again",
		"Wird aufgenommen …": "Recording …",
		"Wartet …": "Waiting …",
		"Wird umgewandelt …": "Converting …",
		"Fertig": "Done",
		"Diesen Clip löschen?": "Delete this clip?",
		"Das Videoprogramm fehlt. Die Bilder liegen im Clip-Ordner.": "The video tool is missing. The frames are in the clip folder.",
		"Noch keine Clips. Starte im Spiel mit deiner Clip-Taste eine Aufnahme und drücke sie zum Beenden noch einmal.": "No clips yet. Start a recording in the game with your clip key and press it again to stop.",
		"Abmelden": "Sign out",
		"Account hinzufügen": "Add account",
		"Account wechseln": "Switch account",
		"Account entfernen": "Remove account",
		"Neu anmelden": "Sign in again",
		"Aktualisiert": "Updated",
		"Arbeitsspeicher": "Memory",
		"Sprache": "Language",
		"Auf Standard zurücksetzen": "Reset to default",
		"Beliebt": "Popular",
		"Bereit": "Ready",
		"Bild entfernen": "Remove image",
		"Bild wählen …": "Choose image …",
		"Classic hat breitere Arme, Slim hat schmalere Arme.": "Classic has wider arms, Slim has thinner arms.",
		"CurseForge (bald)": "CurseForge (soon)",
		"Datei wählen …": "Choose file …",
		"Dateien": "Files",
		"Details kopieren": "Copy details",
		"Eigene Farbe": "Custom color",
		"Einstellungen": "Settings",
		"Erstellen": "Create",
		"Fabric API ist in jedem Modpack automatisch dabei.": "Fabric API is included in every modpack automatically.",
		"Farbe": "Color",
		"Gefahrenzone": "Danger zone",
		"Hintergrund": "Background",
		"Hinzufügen zu": "Add to",
		"Inhalt": "Content",
		"Installiert": "Installed",
		"Launcher-Ordner öffnen": "Open launcher folder",
		"Log öffnen": "Open log",
		"Löscht auch Welten und Einstellungen dieses Modpacks.": "Also deletes worlds and settings of this modpack.",
		"Modelltyp": "Model type",
		"Modpack wird geladen …": "Loading modpack …",
		"Modpack löschen": "Delete modpack",
		"Mods von Modrinth": "Mods from Modrinth",
		"Neueste": "Newest",
		"Nicht angemeldet": "Not signed in",
		"Noch kein Skin gewählt": "No skin selected yet",
		"Ordner": "Folder",
		"Relevanz": "Relevance",
		"Rückseite zeigen": "Show back",
		"Vorderseite zeigen": "Show front",
		"Schließen": "Close",
		"Skin anwenden": "Apply skin",
		"Speichern": "Save",
		"Spielen": "Play",
		"Spielzeit": "Playtime",
		"Standard-Skins": "Default skins",
		"Suchen": "Search",
		"Wähle einen der Standard-Skins von Minecraft.": "Choose one of the default Minecraft skins.",
		"aktiv": "active",
		"Quelle": "Source",
		"Discord beitreten": "Join Discord",
		"Name des neuen Modpacks, z. B. PvP": "Name of the new modpack, e.g. PvP",
		"Minecraft-Version": "Minecraft version",
		"Zurück zu Modpacks": "Back to modpacks",
		"Ordner öffnen": "Open folder",
		"Was suchst du?": "What are you looking for?",
		"Auf Modrinth suchen …": "Search on Modrinth …",
		"Spielername, zum Beispiel Relaxxox": "Player name, e.g. Relaxxox",
		"noch nie": "never",
		"RLX-Mod aktiv": "RLX mod active",
		"ohne RLX-Mod": "without RLX mod",
		"Öffnen (Rechtsklick: Menü)": "Open (right click: menu)",
		"Aktiv": "Active",
		"Auswählen": "Select",
		"Löschen": "Delete",
		"Sicher? Löscht auch Welten": "Sure? Also deletes worlds",
		"Sicher? Nochmal klicken": "Sure? Click again",
		"Modpack gelöscht.": "Modpack deleted.",
		"Modpack erstellt.": "Modpack created.",
		"Noch nichts in diesem Modpack.": "Nothing in this modpack yet.",
		"Abhängigkeit": "Dependency",
		"An": "On",
		"Aus": "Off",
		"Fabric API und die RLX-Mod sind automatisch dabei.": "Fabric API and the RLX mod are included automatically.",
		"Als Modpack anlegen": "Create as modpack",
		"Installieren": "Install",
		"Lädt …": "Loading …",
		"Mod wird installiert …": "Installing mod …",
		"Mod hinzugefügt.": "Mod added.",
		"automatisch aktiv": "automatically active",
		"Eingebaut – ist in diesem Modpack automatisch dabei": "Built in – included in this modpack automatically",
		"Eingebaut – wird automatisch verwaltet": "Built in – managed automatically",
		"No Content found. Nutze „Add Content“, um etwas hinzuzufügen.": "No content found. Use “Add Content” to add something.",
		"Suche …": "Searching …",
		"Nichts gefunden.": "Nothing found.",
		"LÄUFT …": "RUNNING …",
		"START ABBRECHEN": "CANCEL LAUNCH",
		"Kein einzelner Fehler erkannt.": "No single error detected.",
		"Kopiert!": "Copied!",
		"Kopieren fehlgeschlagen": "Copy failed",
		"Umbenennen": "Rename",
		"Öffnen": "Open",
		"Modpack umbenennen": "Rename modpack",
		"Zuletzt gespielt": "Last played",
		"Mods werden aktualisiert …": "Updating mods …",
		"Alle Mods sind aktuell.": "All mods are up to date.",
		"Mods aktualisieren": "Update mods",
		"Bitte einen Spielernamen eingeben.": "Please enter a player name.",
		"Skin wird hochgeladen …": "Uploading skin …",
		"Skin wird zurückgesetzt …": "Resetting skin …",
		"Skin wurde auf den Standard zurückgesetzt.": "Skin was reset to the default.",
		"Skin geändert! Im Spiel siehst du ihn beim nächsten Beitritt zu einer Welt oder einem Server.": "Skin changed! In the game you will see it the next time you join a world or server.",
		"Skin auf den Standard-Skin zurücksetzen?": "Reset skin to the default skin?",
		"Das Bild konnte nicht gelesen werden.": "The image could not be read.",
		"Iris (Shader-Unterstützung) wird installiert …": "Installing Iris (shader support) …",
		"Modpack wird entpackt …": "Extracting modpack …",
		"Java wird entpackt …": "Extracting Java …",
		"Fabric wird vorbereitet …": "Preparing Fabric …",
		"Fabric API wird geprüft …": "Checking Fabric API …",
		"Fabric API wird heruntergeladen …": "Downloading Fabric API …",
		"Account wird wiederhergestellt …": "Restoring account …",
		"Account wird gewechselt …": "Switching account …",
		"Bitte neu anmelden.": "Please sign in again.",
		"Microsoft-Anmeldung …": "Microsoft sign-in …",
		"Modpack nicht gefunden.": "Modpack not found.",
		"Keine passende Version gefunden.": "No matching version found.",
		"Keine Fabric-Version dieses Modpacks gefunden.": "No Fabric version found for this modpack.",
		"Modpack hat keine Minecraft-Version.": "Modpack has no Minecraft version.",
		"Dieses Modpack braucht Forge/NeoForge/Quilt. Der Launcher kann nur Fabric-Modpacks.": "This modpack needs Forge/NeoForge/Quilt. The launcher only supports Fabric modpacks.",
		"RLX-Mod nicht im Launcher gefunden (rlx-mod.jar fehlt).": "RLX mod not found in the launcher (rlx-mod.jar is missing).",
		"msmc konnte nicht geladen werden.": "msmc could not be loaded.",
		"Minecraft konnte nicht gestartet werden. Siehe Log.": "Minecraft could not be started. See the log.",
		"Bild ist zu groß (max. 12 MB).": "Image is too large (max. 12 MB).",
		"Bitte einen Namen eingeben.": "Please enter a name.",
		"Ungültige Minecraft-Version.": "Invalid Minecraft version.",
		"Das letzte Modpack kann nicht gelöscht werden.": "The last modpack cannot be deleted.",
		"Das ist keine PNG-Datei.": "This is not a PNG file.",
		"Die Datei ist zu groß (max. 2 MB).": "The file is too large (max. 2 MB).",
		"Zu viele Anfragen. Bitte warte einen Moment und versuche es noch einmal.": "Too many requests. Please wait a moment and try again.",
		"Bitte einen gültigen Spielernamen eingeben (3-16 Zeichen, nur Buchstaben, Zahlen und _).": "Please enter a valid player name (3-16 characters, letters, numbers and _ only).",
		"Unerwartete Skin-Adresse.": "Unexpected skin address.",
		"Bitte melde dich zuerst mit deinem Microsoft-Konto an.": "Please sign in with your Microsoft account first.",
		"Account nicht gefunden.": "Account not found.",
		"Die Anmeldung ist abgelaufen. Klicke noch einmal auf „Account hinzufügen“ und melde dich neu an.": "The sign-in has expired. Click “Add account” again and sign in once more.",
		"Deine Anmeldung ist abgelaufen. Bitte melde dich im Account-Menü neu an.": "Your sign-in has expired. Please sign in again in the account menu.",
		"Zu viele Skin-Änderungen. Bitte warte ein paar Minuten.": "Too many skin changes. Please wait a few minutes.",
		"Eintrag nicht gefunden.": "Entry not found.",
		"Mod nicht gefunden.": "Mod not found.",
		"Mojang hat den Skin abgelehnt": "Mojang rejected the skin",
		"Minecraft ist abgestürzt": "Minecraft crashed",
		"Mod-Konflikt oder fehlende Abhängigkeit": "Mod conflict or missing dependency",
		"Zu wenig Arbeitsspeicher": "Not enough memory",
		"Falsche Java-Version": "Wrong Java version",
		"Grafik-Fehler": "Graphics error",
		"Absturz durch eine Mod": "Crash caused by a mod",
		"Öffne den Log oder kopiere die Details und schicke sie, dann kann man den Fehler genau finden.": "Open the log or copy the details and send them, so the error can be found.",
		"Eine Mod passt nicht zu Minecraft oder braucht eine andere Mod. Entferne die zuletzt hinzugefügte Mod im Modpack.": "A mod does not fit this Minecraft version or needs another mod. Remove the mod you added last.",
		"Stelle in den Einstellungen mehr RAM ein (bei 8 GB PC höchstens 4 bis 5 GB) und schließe andere Programme.": "Give the game more RAM in the settings (at most 4 to 5 GB on an 8 GB PC) and close other programs.",
		"Eine Mod braucht eine neuere Java-Version als der Launcher nutzt.": "A mod needs a newer Java version than the launcher uses.",
		"Aktualisiere deinen Grafiktreiber (NVIDIA, AMD oder Intel) und starte neu.": "Update your graphics driver (NVIDIA, AMD or Intel) and restart.",
	};

	const RULES = [
		[/^Fehler: ([\s\S]+)$/, (m) => "Error: " + lookup(m[1])],
		[/^Java (\d+) wird heruntergeladen …$/, "Downloading Java $1 …"],
		[/^(.+) wird heruntergeladen …$/, "Downloading $1 …"],
		[/^(.+) wird aktualisiert …$/, "Updating $1 …"],
		[/^Modpack-Datei (\d+\/\d+) …$/, "Modpack file $1 …"],
		[/^Minecraft (\S+) wird gestartet \((.+)\) …$/, "Starting Minecraft $1 ($2) …"],
		[/^Lade (.+) …$/, "Loading $1 …"],
		[/^(\d+) Mods$/, "$1 mods"],
		[/^(\d+) Std\. (\d+) Min\.$/, "$1 h $2 min"],
		[/^(\d+) Min\.$/, "$1 min"],
		[/^⟳ Mods aktualisieren \((\d+)\)$/, "⟳ Update mods ($1)"],
		[/^(.+) von Modrinth$/, "$1 from Modrinth"],
		[/^(.+) auf Modrinth suchen …$/, "Search $1 on Modrinth …"],
		[/^Fabric API ist automatisch dabei\. Die RLX-Mod gibt es nur für (.+)\.$/, "Fabric API is included automatically. The RLX mod only exists for $1."],
		[/^Minecraft ist abgestürzt \(Code (.+)\)$/, "Minecraft crashed (code $1)"],
		[/^Verdächtige Mod: (.+)\. Schalte sie im Modpack aus oder entferne sie\.$/, "Suspected mod: $1. Turn it off in the modpack or remove it."],
		[/^Skin von (.+) geladen\. Mit „Skin anwenden“ übernimmst du ihn\.$/, "Loaded $1’s skin. Click “Apply skin” to use it."],
		[/^Datei geladen\. Mit „Skin anwenden“ übernimmst du sie\.$/, "File loaded. Click “Apply skin” to use it."],
		[/^Spieler "(.+)" wurde nicht gefunden\.$/, 'Player "$1" was not found.'],
		[/^(.+) hat keinen eigenen Skin\.$/, "$1 has no custom skin."],
		[/^Ein Skin muss 64x64 \(oder 64x32\) Pixel groß sein, die Datei hat (.+)\.$/, "A skin must be 64x64 (or 64x32) pixels, the file is $1."],
		[/^Der Skin konnte nicht geladen werden \((.+)\)\.$/, "The skin could not be loaded ($1)."],
		[/^Mojang antwortet nicht \((.+)\)\.$/, "Mojang is not responding ($1)."],
		[/^Mojang hat den Skin abgelehnt \((\d+)\)\. ?([\s\S]*)$/, "Mojang rejected the skin ($1). $2"],
		[/^Account "(.+)" aus dem Launcher entfernen\?$/, 'Remove account "$1" from the launcher?'],
		[/^Download fehlgeschlagen \((.+)\): (.+)$/, "Download failed ($1): $2"],
		[/^Anfrage fehlgeschlagen \((.+)\)(.*)$/, "Request failed ($1)$2"],
		[/^Keine Fabric-Version für (.+) gefunden\.$/, "No Fabric version found for $1."],
		[/^Kein Fabric Loader für (.+) gefunden\.$/, "No Fabric Loader found for $1."],
		[/^Keine Fabric API für (.+) gefunden\.$/, "No Fabric API found for $1."],
		[/^Java (\d+) wurde heruntergeladen, aber nicht gefunden\.$/, "Java $1 was downloaded but could not be found."],
	];

	function lookup(core) {
		if (Object.prototype.hasOwnProperty.call(MAP, core)) return MAP[core];
		if (core.includes(" · ")) {
			const parts = core.split(" · ");
			const out = parts.map(lookup);
			if (out.some((x, i) => x !== parts[i])) return out.join(" · ");
		}
		for (const [re, rep] of RULES) {
			const m = core.match(re);
			if (m) return typeof rep === "function" ? rep(m) : core.replace(re, rep);
		}
		return core;
	}

	function tr(text) {
		if (!text) return text;
		const m = text.match(/^(\s*)([\s\S]*?)(\s*)$/);
		if (!m[2]) return text;
		const out = lookup(m[2]);
		return out === m[2] ? text : m[1] + out + m[3];
	}

	let on = false;
	let observer = null;
	const SKIP = /^(SCRIPT|STYLE|PRE|TEXTAREA|CANVAS)$/;

	function fixAttrs(el) {
		for (const a of ["placeholder", "title"]) {
			const v = el.getAttribute && el.getAttribute(a);
			if (v) {
				const t = tr(v);
				if (t !== v) el.setAttribute(a, t);
			}
		}
	}

	function walk(root) {
		if (root.nodeType === 3) {
			if (root.parentNode && SKIP.test(root.parentNode.nodeName)) return;
			const t = tr(root.nodeValue);
			if (t !== root.nodeValue) root.nodeValue = t;
			return;
		}
		if (root.nodeType !== 1) return;
		if (SKIP.test(root.nodeName)) return;
		fixAttrs(root);
		const tw = document.createTreeWalker(root, NodeFilter.SHOW_ELEMENT | NodeFilter.SHOW_TEXT);
		let n = tw.nextNode();
		while (n) {
			if (n.nodeType === 3) {
				if (!(n.parentNode && SKIP.test(n.parentNode.nodeName))) {
					const t = tr(n.nodeValue);
					if (t !== n.nodeValue) n.nodeValue = t;
				}
			} else if (!SKIP.test(n.nodeName)) {
				fixAttrs(n);
			}
			n = tw.nextNode();
		}
	}

	function start() {
		if (observer) return;
		observer = new MutationObserver((muts) => {
			for (const mu of muts) {
				if (mu.type === "characterData") walk(mu.target);
				else if (mu.type === "attributes") fixAttrs(mu.target);
				else for (const node of mu.addedNodes) walk(node);
			}
		});
		observer.observe(document.body, { subtree: true, childList: true, characterData: true, attributes: true, attributeFilter: ["placeholder", "title"] });
	}

	const nativeConfirm = window.confirm.bind(window);
	window.confirm = (msg) => nativeConfirm(on ? tr(String(msg)) : msg);

	window.rlxI18n = {
		set(lang) {
			on = lang === "en";
			document.documentElement.lang = on ? "en" : "de";
			if (on) {
				walk(document.body);
				start();
			}
		},
		tr,
	};
})();
