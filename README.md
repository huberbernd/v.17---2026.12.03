# Währungsrechner (Android)

Werbefreier Währungsrechner nach dem Vorbild des Screenshots – Kotlin + Jetpack Compose.

## Funktionen
- Beliebig viele Währungen in einer Liste (Standard: EUR, BYN, RUB, USD), über 150 Währungen mit Flaggen
- Zeile antippen → Betrag in dieser Währung eingeben, alle anderen rechnen live um
- Währungscode antippen → Währung wechseln; **+** oben → Währung hinzufügen
- Zeile lange drücken → nach oben/unten verschieben, ändern, entfernen
- Rechnermodus (+ − × ÷, Punkt vor Strich), „=“ übernimmt das Ergebnis
- Aktualisieren-Taste, Tastatur ausblenden, Löschtaste (lange drücken = alles löschen)
- Kursverlauf-Diagramm: 7/30/90 Tage, 1/3/5/10 Jahre und Max (ab 2000) mit beschrifteten Achsen (Kurswerte und Datum) und Hoch/Tief/Schnitt – Quellen: fawazahmed0, EZB (Frankfurter), Nationalbank Belarus
- Kursquellen:
  - **Marktkurs** (Mittelkurs) – fawazahmed0 currency-api, Fallback open.er-api.com
  - **Nationalbank Belarus (NBRB)** – offizielle Tageskurse für BYN
- Offline-Modus mit zuletzt gespeicherten Kursen, Nachkommastellen einstellbar (0/2/4/6)
- 4 runde Schnellwahl-Buttons oben (z. B. 10/25/50/100): Antippen übernimmt den Wert in die aktive Währung, lange drücken = Wert ändern
- Aussehen einstellbar: 8 Akzentfarben, 6 Hintergrundfarben, 7 Landschaftsbilder, einfarbig oder eigenes Foto
- Tastenfeld mit je 5 % Abstand links und rechts
- Liste herunterziehen = Kurse aktualisieren
- Eigene Hex-Farben für Akzent, Hintergrund, Zeilen und Tastenfeld (Textfarbe passt sich automatisch an)
- Deckkraft des Hintergrundbilds per Regler (0–100 %)
- App-Sprache wählbar: 31 Sprachen (Deutsch, English, Русский, Беларуская, Українська, Polski, Lietuvių, Latviešu, Eesti, Français, Español, Italiano, Português, Nederlands, Türkçe, Čeština, Magyar, Română, Български, Ελληνικά, Svenska, Suomi, Қазақша, ქართული, 中文, 日本語, 한국어, العربية, עברית, हिन्दी, Tiếng Việt) – Währungsnamen erscheinen automatisch in der gewählten Sprache
- Immer 5 Währungen gleichzeitig sichtbar
- Freiwillige Bitcoin-Spende mit QR-Code, Kopieren und „In Wallet öffnen“ (nur GitHub-Version)
- Rechtliches in den Einstellungen: Datenquellen mit Namensnennung, Haftungsausschluss, Datenschutz, Open-Source-Lizenzen
- Keine Werbung, kein Tracking, keine Google-Dienste

## Zwei Varianten
| Variante | Spendenbereich | Gedacht für |
|---|---|---|
| `github` | ja | direkte APK (GitHub, eigene Webseite) |
| `play` | nein | Google Play (Zahlungsrichtlinie) |

Der GitHub-Workflow baut beide: Artefakt **Waehrungsrechner-APK-mit-Spende** und **Waehrungsrechner-PlayStore-Version** (APK + AAB).
Datenschutzerklärung: siehe `PRIVACY.md` (vor Veröffentlichung Name/Anschrift/E-Mail eintragen).

## APK bauen

### Variante A – ohne PC, über GitHub (kostenlos)
1. Neues Repository auf github.com anlegen und den Inhalt dieses Ordners hochladen
   (inkl. des versteckten Ordners `.github`).
2. Reiter **Actions** → Workflow „APK bauen“ läuft automatisch (ca. 5 Min.).
3. Im fertigen Lauf unter **Artifacts** „Waehrungsrechner-APK“ herunterladen, entpacken,
   `app-github-release.apk` auf dem Handy installieren („Unbekannte Apps installieren“ erlauben).

### Variante B – Android Studio
1. Ordner in Android Studio öffnen (File → Open), Gradle-Sync abwarten.
2. Build → Build App Bundle(s)/APK(s) → Build APK(s), oder direkt per ▶ aufs Handy.

Kommandozeile: `./gradlew assembleGithubRelease` → `app/build/outputs/apk/github/release/app-github-release.apk`
