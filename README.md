# Solar Clean

Ein 3D-Incremental-Spiel: einen riesigen Solarpark Panel für Panel sauber schrubben.

**Stand:** früher Prototyp. Spielbar sind Startmenü, Laufen, Putzen in der Großansicht, Ego-Ansicht,
Upgrade-Menü, Karte, Kettenreaktion, Putzdrohnen, Ton, Speichern und drei Weltgrößen. Fahrzeuge, Story, Finale und das
Balancing für 24 Stunden fehlen noch.

## Spielen (Windows)

1. `SolarClean-Windows.zip` unter
   [Releases](https://github.com/CoolderSchneids/solar-clean/releases/tag/prototyp) laden.
2. Ganz entpacken und `SolarClean.exe` im Ordner `SolarClean` starten.
3. Das Programm ist nicht signiert. Meldet Windows SmartScreen, hilft
   „Weitere Informationen“ → „Trotzdem ausführen“.

Blockiert der Virenscanner die exe: `SolarClean-ohne-exe.zip` aus demselben Release laden,
ganz entpacken und `SolarClean starten.bat` ausführen.

Ein installiertes Java ist nicht nötig. Der Spielstand liegt in `%APPDATA%\SolarClean`.

## Steuerung

| Taste | Wirkung |
| --- | --- |
| WASD | laufen |
| Linksklick auf ein Panel (oder E) | Panel im Großformat öffnen |
| linke Maustaste halten (Großansicht) | Dreck wegschrubben |
| Esc, E oder rechte Maustaste (Großansicht) | zurück |
| V | Ego-Ansicht an/aus |
| rechte Maustaste halten | Kamera drehen (Außenansicht) |
| Mausrad | Zoom |
| U oder Tab | Upgrade-Menü |
| M | Karte des ganzen Parks |
| Esc | Pause und Menü |
| F11 | Vollbild |

Wasser wird nur verbraucht, wenn wirklich Dreck abgeht. Nachtanken an den roten Hydranten
kostet 0,20 € je Liter; ohne Geld gibt es eine kostenlose Notfüllung bis 25 %.

**Nur zum Testen** (wird später entfernt): F8 verzehnfacht das Geld, F9 putzt 95 % des Parks.
Zum Abschalten `CHEATS = false` in `game/src/main/java/de/solarclean/game/Dev.java` setzen.

## Entwicklung

- Entwurf: `docs/design.md`
- Plan: `docs/plan-etappe-1.md`
- Tests: `./test.sh` (nur ein JDK 21 nötig)
- Gebaut und gepackt wird mit GitHub Actions (`.github/workflows/build.yml`).
