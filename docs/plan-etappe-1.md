# Etappe 1 (Prototyp) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: superpowers:executing-plans.

**Goal:** Die ersten 30 bis 60 Minuten spielbar.
**Architecture:** Modul `core` = reine Spiellogik ohne Abhängigkeiten (testbar ohne Grafik).
Modul `game` = libGDX-Darstellung, liest `core` und ruft es pro Frame auf.
**Tech Stack:** Java 21, Gradle, libGDX + gdx-gltf (nur `game`).
**Spec:** docs/design.md

## Global Constraints
- `core` hat keine externen Abhängigkeiten
- Panelzahlen: 20.000 / 80.000 / 200.000; Strang = 10 Panels
- Kein Dauerverlust: Ereignisse laufen ohne Strafe ab

## Review Focus
- Sehr große Zeitschritte (Ruckler): kein negativer Tank, keine übersprungenen Wellen
- Kaputter oder fremder Spielstand: saubere Fehlermeldung, kein Absturz
- Kettenreaktion über die ganze Welt: kein Stapelüberlauf, Bonus je Strang nur einmal
- Taube-Ereignis beim Speichern/Laden: Strang darf nicht doppelt Bonus geben
- Spieler am Parkrand: Abfragen außerhalb des Rasters liefern nichts

## Tasks
1. [x] `World.generate(WorldSize size, long seed)`: Panels als Arrays, Stränge, Dreckarten nach Entfernung
2. [x] `Game.spray(float x, float z, float dt)`, `Game.update(float dt)`: Reinigen, Wasser, Strom, Kettenwellen
3. [x] `Upgrade` + `Game.buy(Upgrade)`: Kosten = base * growth^level, Werkzeugstufen
4. [x] `Game` Tauben-Ereignis
5. [x] `SaveGame.write(Game, OutputStream)` / `SaveGame.read(InputStream)`
6. [x] `BalanceBot`: spielt 60 min, meldet Meilensteine
7. [ ] `game`: Welt darstellen (Instancing, Sichtweite), Figur, Kamera, Wasserstrahl (braucht Maven)
8. [ ] `game`: HUD, Upgrade-Menü, Sprachen, Windows-Paket über GitHub Actions (braucht Maven)

Jede Task: Test zuerst, fehlschlagen sehen, umsetzen, grün, Commit.
