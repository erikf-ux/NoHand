# NoHand

Eine kleine Fabric-Mod für Minecraft **1.21.11**:

- **Keine Abbau-Animation:** Beim Abbauen bleibt deine Hand ruhig. Beim Schlagen und Platzieren schwingt sie weiterhin.
- **Kleine Hand:** Beide Hände sind nur noch halb so groß (0,5), samt allem, was du hältst.

Beides ist nur bei dir zu sehen. Server und andere Spieler bekommen den Schwung wie gewohnt gemeldet.

## Installieren

1. [Fabric Loader](https://fabricmc.net/use/installer/) für Minecraft 1.21.11 installieren.
2. [`nohand-1.0.0-mc1.21.11.jar`](https://github.com/erikf-ux/NoHand/raw/ergebnisse/nohand-1.0.0-mc1.21.11.jar) herunterladen und in den Ordner `mods` legen.
   - Windows: `%appdata%\.minecraft\mods`
   - macOS: `~/Library/Application Support/minecraft/mods`
   - Linux: `~/.minecraft/mods`
3. Im Launcher das Fabric-Profil starten.

Die Fabric API ist nicht nötig, stört aber auch nicht.

## Einstellungen

Beim ersten Start legt die Mod im Ordner `config` die Datei `nohand.properties` an. Nach dem Ändern Minecraft neu starten.

| Einstellung | Standard | Bedeutung |
| --- | --- | --- |
| `abbau-animation` | `aus` | Mit `an` schwingt die Hand beim Abbauen wieder. |
| `handgroesse` | `0.5` | `1.0` ist die normale Größe, `0` macht die Hand unsichtbar, `2.0` ist das Maximum. |
| `risse` | `an` | Mit `aus` bekommt der Block beim Abbauen keine Risse mehr. |

## Selbst bauen

`./gradlew build` legt die fertige `.jar` in `build/libs`. GitHub baut sie außerdem nach jedem Push und testet sie im echten Minecraft. Die geprüfte `.jar` und Bilder aus dem Test liegen danach im Zweig [`ergebnisse`](https://github.com/erikf-ux/NoHand/tree/ergebnisse).
