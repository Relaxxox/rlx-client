package dev.rlx.client;

import java.util.HashMap;
import java.util.Map;

/** Einfache Uebersetzung: Englische Texte werden bei Bedarf durch deutsche ersetzt. */
public final class Lang {
	private static final Map<String, String> DE = new HashMap<>();

	static {
		String[][] pairs = {
				{"Enabled", "Aktiviert"}, {"Styles", "Styles"}, {"Tridents", "Dreizacke"}, {"Particles", "Partikel"}, {"Clips", "Clips"}, {"Right click: key", "Rechtsklick: Taste"}, {"Clip key", "Clip-Taste"}, {"Press once to start a clip, press again to stop it.", "Einmal drücken startet den Clip, nochmal drücken beendet ihn."}, {"Find your clips in the launcher under Clips. No sound.", "Deine Clips findest du im Launcher unter Clips. Ohne Ton."}, {"Clip recording started", "Clip-Aufnahme gestartet"}, {"Clip saved", "Clip gespeichert"}, {"Clip failed", "Clip-Fehler"}, {"Clips are not supported in this version", "Clips gehen in dieser Version nicht"}, {"Clip ended automatically (5 minutes)", "Clip nach 5 Minuten automatisch beendet"}, {"Right click: particles", "Rechtsklick: Partikel"}, {"Search particles ...", "Partikel suchen ..."}, {"On = shown, off = hidden", "An = sichtbar, aus = versteckt"}, {"Module ON", "Modul AN"}, {"Module OFF", "Modul AUS"}, {"All on", "Alle an"}, {"All off", "Alle aus"}, {"No particles found", "Keine Partikel gefunden"}, {"Hidden", "Versteckt"}, {"Wind Charges", "Windkugeln"}, {"Stone", "Stein"}, {"Item Counter", "Item-Zähler"}, {"Click an item to add or remove it", "Klicke ein Item zum Hinzufügen oder Entfernen"}, {"Always show (not only in inventory)", "Immer anzeigen (nicht nur im Inventar)"}, {"Choose items ...", "Items wählen ..."}, {"Shows how many of these items you carry, left of your inventory.", "Zeigt, wie viele dieser Items du dabei hast, links neben dem Inventar."}, {"Low Fire", "Weniger Feuer"}, {"Small Totem", "Kleines Totem"}, {"Back", "Zurück"}, {"Crystals", "Kristalle"}, {"Respawn Anchor", "Wiedergeburtsanker"}, {"Golden Apples", "Goldene Äpfel"}, {"Cobwebs", "Spinnennetze"}, {"Pearls", "Perlen"}, {"Totems", "Totems"}, {"Cobweb", "Spinnennetz"}, {"Scroll for more styles", "Scrollen für mehr Styles"}, {"Drop Protection", "Drop-Schutz"}, {"Item Scale", "Item-Größe"}, {"Right click: items", "Rechtsklick: Items"}, {"Hotbar (Q key)", "Hotbar (Q-Taste)"}, {"Inventory", "Inventar"}, {"Size (1-10)", "Größe (1-10)"}, {"Click an item to set it up", "Klicke ein Item zum Einstellen"}, {"Search items ...", "Items suchen ..."}, {"No items found", "Keine Items gefunden"}, {"Hotbar blocks Q in the game. Inventory blocks dropping in menus.", "Hotbar sperrt Q im Spiel. Inventar sperrt das Droppen in Menüs."}, {"How big the item looks when it lies on the ground.", "Wie groß das Item auf dem Boden aussieht."}, {"Design", "Design"}, {"Clean", "Schlicht"}, {"Sakura", "Kirschblüte"}, {"Snow", "Schnee"}, {"Stars", "Sterne"}, {"Arrange HUD", "HUD anordnen"}, {"Mod enabled", "Mod aktiv"}, {"Santa Hat", "Weihnachtsmütze"}, {"Totem", "Totem"}, {"Armor", "Rüstung"}, {"Red", "Rot"}, {"Orange", "Orange"}, {"Green", "Grün"}, {"Cyan", "Cyan"}, {"Blue", "Blau"}, {"Purple", "Lila"}, {"Pink", "Pink"}, {"Dark", "Dunkel"}, {"Light", "Hell"}, {"Default", "Standard"}, {"Active", "Aktiv"}, {"Crystal", "Kristall"}, {"Pearl", "Perle"}, {"Anchor", "Anker"}, {"Glint", "Glanz"}, {"Click a style to use it", "Klicke einen Style zum Aktivieren"}, {"Size", "Größe"}, {"Durability", "Haltbarkeit"},
				{"Reset position & size", "Position & Größe zurücksetzen"}, {"Keybind", "Taste"},
				{"Hold key to look", "Zum Umsehen halten"}, {"Smooth zoom", "Weicher Zoom"},
				{"Smoothness", "Weichheit"}, {"Zoom FOV", "Zoom-FOV"}, {"Hold key to zoom", "Zum Zoomen halten"},
				{"Pixel crosshair", "Pixel-Fadenkreuz"}, {"Open crosshair editor", "Fadenkreuz-Editor öffnen"},
				{"Color", "Farbe"}, {"Gap", "Abstand"}, {"Outline", "Rand"}, {"Settings", "Einstellungen"},
				{"Borderless fullscreen", "Rahmenloser Vollbildmodus"}, {"Menu opacity", "Menü-Transparenz"},
				{"Menu color", "Menüfarbe"}, {"Christmas", "Weihnachten"}, {"Language", "Sprache"}, {"Mouse buttons", "Maustasten"},
				{"Space bar", "Leertaste"}, {"Pressed color", "Farbe bei Tastendruck"},
				{"Duration (ms)", "Dauer (ms)"}, {"Done", "Fertig"}, {"Level", "Stufe"},
				{"Press a key ...", "Taste drücken ..."}, {"Press a key  (ESC = remove)", "Taste drücken  (ESC = entfernen)"},
				{"none", "keine"}, {"HUD element", "HUD-Element"}, {"Armor Durability", "Rüstungs-Haltbarkeit"},
				{"Points left", "Punkte übrig"}, {"Crosshair", "Fadenkreuz"}, {"Purple overlay", "Eigenes Overlay"},
				{"Coming soon", "Bald"}, {"Soon", "Bald"}, {"Hit Color", "Treffer-Farbe"}, {"Tint on hit", "Färbt Getroffene"},
				{"Flash on hit", "Blitz bei Treffer"}, {"Combo Counter", "Combo-Zähler"},
				{"Keystrokes", "Tasten-Anzeige"}, {"Coordinates", "Koordinaten"}, {"Armor HUD", "Rüstungs-HUD"},
				{"Toggle key", "Umschalt-Taste"}, {"Hold key", "Halte-Taste"}, {"Motion Blur", "Bewegungsunschärfe"},
				{"Hitboxes", "Hitboxen"}, {"Video settings", "Videoeinstellungen"},
				{"ESC > Options > Video", "ESC > Optionen > Video"}, {"Master switch", "Hauptschalter"},
				{"Reset HUD", "HUD zurücksetzen"}, {"Positions & sizes", "Positionen & Größen"},
				{"Opens this menu", "Öffnet dieses Menü"}, {"RLX Menu", "RLX-Menü"},
				{"Search modules ...", "Module suchen ..."}, {"Key: ", "Taste: "}, {"Open", "Öffnen"},
				{"Brightness", "Helligkeit"}, {"Saturation", "Sättigung"}, {"Contrast", "Kontrast"},
				{"HUD Editor", "HUD-Editor"}, {"Drag elements to move them", "Elemente zum Verschieben ziehen"},
				{"Turn on HUD elements in RLX Config", "HUD-Elemente in RLX Config einschalten"},
				{"Reset", "Zurücksetzen"}, {"No element", "Kein Element"}, {"Crosshair Editor", "Fadenkreuz-Editor"},
				{"Preview", "Vorschau"}, {"Clear", "Leeren"}, {"Dot", "Punkt"}, {"Circle", "Kreis"},
				{"Pixel crosshair: ON", "Pixel-Fadenkreuz: AN"}, {"Pixel crosshair: OFF", "Pixel-Fadenkreuz: AUS"},
				{"Pressed", "Gedrückt"}, {"Potion Timer", "Trank-Timer"}, {"Inventory HUD", "Inventar-HUD"}, {"Show hotbar", "Hotbar anzeigen"}, {"Contrast level", "Kontraststufe"},
				{"Effect not active yet (needs a shader)", "Effekt noch nicht aktiv (braucht einen Shader)"}
		};
		for (String[] p : pairs) {
			DE.put(p[0], p[1]);
		}
	}

	private Lang() {
	}

	public static String t(String english) {
		if (!RlxConfig.german) {
			return english;
		}
		return DE.getOrDefault(english, english);
	}
}
