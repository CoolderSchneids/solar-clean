# Solar Clean: Entwurf

3D-Incremental-Spiel für den PC: einen riesigen Solarpark mit Wasser sauber machen.
Sehr langsamer Start, sehr schnelles Ende, fließender Übergang.

## Festlegungen
- 3D, eher realistisch, performant (OpenGL 3.3), Grafikstufen Niedrig bis Ultra
- Figur mit WASD, Wasserstrahl mit der Maus, Kamera hinter der Figur (zoombar)
- 24 h reine aktive Spielzeit in "Groß"; kein Fortschritt bei geschlossenem Spiel
- Welten zufällig erzeugt: Klein (20.000 Panels, ca. 4 h), Mittel (80.000, ca. 12 h), Groß (200.000, ca. 24 h)
- Dreck kommt nur als kurzes Bonus-Ereignis zurück (Taube), nie als Strafe
- Durchgehender Spielstand mit Finale, danach endlos; kleine humorvolle Story
- Java 21, libGDX + gdx-gltf, nur lokal, Deutsch (Standard) und Englisch
- Fremdes Material nur CC0, mit Quellenliste
- Verteilung als Windows-Paket über GitHub Releases

## Kernschleife
Sprühen, Panel wird sauber, Strom, Geld, bessere Ausrüstung.
**Strang-Kettenreaktion:** Ist ein Strang komplett sauber, leuchtet er, gibt Bonus und
schickt eine Reinigungswelle zu den Nachbarsträngen.
**Wasser:** Tank wird am Brunnen gefüllt, später mit Pumpen und Leitungen.

## Etappen
1. Prototyp: erste 30 bis 60 Minuten
2. Fahrzeuge und Roboter
3. Endspiel, Weltgrößen, Balancing für 24 h
4. Story, Sound, Einstellungen, Sprachen
