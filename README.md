# Solar Clean

Ein 3D-Incremental-Spiel: einen riesigen Solarpark sauber sprühen.

**Stand:** früher Prototyp. Spielbar sind Laufen, Spritzen, Upgrades, Kettenreaktion,
Putzdrohnen, Ton, Speichern und drei Weltgrößen. Fahrzeuge, Story, Finale und das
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

WASD laufen, linke Maustaste spritzen, rechte Maustaste drehen, Mausrad zoomen,
Tasten 1–8 Upgrades, Esc Menü, F11 Vollbild. Wasser gibt es an den Hydranten.

## Entwicklung

- Entwurf: `docs/design.md`
- Plan: `docs/plan-etappe-1.md`
- Tests: `./test.sh` (nur ein JDK 21 nötig)
- Gebaut und gepackt wird mit GitHub Actions (`.github/workflows/build.yml`).
