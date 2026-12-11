# Taschenrechner-Mod (Fabric, Minecraft 26.2)

- Hotkey **K** öffnet/schließt den Rechner (änderbar unter Optionen → Steuerung → Taschenrechner)
- Rechner liegt in der Bildschirmmitte, der Hintergrund wird nicht abgedunkelt, das Spiel läuft weiter
- Bedienung per Maus oder Tastatur (Zahlen, + - * /, Komma, Enter, Backspace, Entf = C, ESC schließt)
- Große Zahlen mit Punkten: 1.000.000 / 50.000.000, dazu "50 Millionen" als Beschriftung

## Bauen über GitHub

1. Alle Dateien dieses Ordners in ein GitHub-Repo hochladen (der Ordner `.github` muss mit rein)
2. Tab **Actions** → Workflow **Build** läuft automatisch
3. Fertige `.jar` unter **Artifacts → taschenrechner-mod** herunterladen (die Datei ohne `-sources`)
4. `.jar` in den `mods`-Ordner legen, Fabric API wird gebraucht
