# RLX Client

Ein cleaner Minecraft-Client (Fabric-Mod) für **Minecraft 1.21.11** mit minimalistischem HUD und aufgeräumtem Menü. Läuft in Lunar Client (Fabric-Add-on) und im normalen Fabric-Setup.

## Was drin ist

- HUD-Panel mit Akzentleiste: FPS, CPS (links | rechts), Ping, Koordinaten
- Einstellungsmenü (Standard-Taste: **Rechts-Shift**, änderbar unter Optionen → Steuerung)
- Einstellungen werden in `config/rlxclient.json` gespeichert

## Voraussetzungen

- JDK **21**
- Fabric Loader und Fabric API (für die Entwicklungsumgebung automatisch über Gradle)

## Gradle-Wrapper

Dieses Paket enthält keinen `gradlew`/`gradle-wrapper.jar`. Am einfachsten:

1. Aus dem offiziellen Beispiel-Mod (`FabricMC/fabric-example-mod`, Branch `1.21.11`) die Ordner/Dateien `gradle/`, `gradlew` und `gradlew.bat` in dieses Verzeichnis kopieren, **oder**
2. mit einem installierten Gradle `gradle wrapper` ausführen.

## Starten und bauen

```
./gradlew runClient     # Entwicklungs-Client starten
./gradlew build         # Jar nach build/libs/ bauen
```

## In Lunar Client einbinden

1. `./gradlew build` ausführen, die Jar **ohne** `-sources` aus `build/libs/` nehmen
2. Lunar Launcher → Version **1.21.11** wählen → unten rechts Einstellungen → **Mods**
3. Jar per Drag & Drop ins Fenster ziehen, **Enabled** prüfen, Spiel starten

Lunar bringt Fabric API über das Fabric-Add-on selbst mit.

## Projektstruktur

```
src/client/java/dev/rlx/client/
  RlxClient.java            Einstiegspunkt, Taste, Tick-Handler
  RlxConfig.java            JSON-Konfiguration
  hud/RlxHud.java           HUD-Rendering
  screen/RlxMenuScreen.java Einstellungsmenü
src/main/resources/
  fabric.mod.json
  assets/rlxclient/lang/    Übersetzungen (en_us, de_de)
```

## Nächste Schritte

- Weitere Module (Zoom, Armor-HUD, Keystrokes, Fullbright)
- HUD per Drag-and-drop im Menü verschiebbar machen
- Eigener Launcher (Profile, Account-Login, Auto-Update)

## Hinweis

Dieses Projekt ist nicht von Mojang oder Microsoft. Es enthält bewusst keine Cheat-Funktionen.
