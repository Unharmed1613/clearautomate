# clearautomate – Entwurf

Stand: 19.12.2026 · Status: freigegeben von Timo am 19.12.2026

**[Timo]** = vom Inhaber gesagt oder ausgewählt. **[Vorschlag]** = von Claude ergänzt, gilt mit der Freigabe dieses Dokuments. Abschnitte ohne Kennzeichnung sind Vorschlag.

## Worum es geht

clearautomate ist eine Android-App für Makros und Automationen: Wenn etwas passiert, erledigt das Handy etwas. Am Ende soll sie von den Funktionen her so viel können wie MacroDroid. [Timo]

Der Grund für eine eigene App ist das Aussehen: MacroDroid sieht schlecht aus, die clear-Apps sind schön, „quasi Apple für Android“. [Timo] Gestaltung und Verständlichkeit sind deshalb der Kern des Projekts und kein letzter Schliff.

Der erste Nutzer ist Timo. Maßstab für die erste Version sind seine Makros in `../Meine MacroDroid-Makros.md`.

## Ziele

1. Freier Baukasten: Auslöser, Bedingungen und Aktionen selbst kombinieren. [Timo]
2. Ein Makro versteht man auf einen Blick, weil es als Satz dasteht. [Timo]
3. Timos Makros laufen in clearautomate zuverlässiger als heute in MacroDroid.
4. Neue Bausteine lassen sich einzeln ergänzen, ohne Editor oder Ablaufsteuerung umzubauen.

## Nicht-Ziele

- Makros aus MacroDroid importieren.
- Makros für PC oder iPhone.
- Konto, Cloud-Abgleich, Makros mit anderen teilen. Vielleicht später.
- Root-Funktionen.
- Website, Store-Eintrag und Marketing: eigene Vorhaben nach der App.

## Anti-Ziele (Fehlschlag, auch wenn es technisch läuft)

- Die App sieht aus wie ein Werkzeug für Bastler: überladen, technisch, voller Fachwörter. [Timo, sinngemäß]
- Ein Makro läuft nicht, und niemand erfährt, warum.
- Das Uhr-Widget zeigt wegen clearautomate falsche Wecker.
- Eine Dauermeldung steht da, obwohl kein eingeschaltetes Makro sie braucht.
- Werbung, Tracking oder ein Konto.

## Ansätze

### Form der App

| Weg | Abwägung |
| --- | --- |
| Fertige Routinen | Einfacher und gut testbar, jede neue Idee braucht aber ein Update. |
| **Freier Baukasten (gewählt von Timo)** | Flexibel und mit Platz nach oben bis zum Umfang von MacroDroid. Deutlich mehr Arbeit. |

### Editor

| Weg | Abwägung |
| --- | --- |
| A: Satz | Am schönsten, wird bei langen Makros unübersichtlich. |
| **B: Ablauf mit Karten, darüber der Satz aus A (gewählt von Timo)** | Klare Reihenfolge, Verzweigungen lassen sich einrücken. Braucht mehr Platz. |
| C: Gruppierte Liste | Kompakt, Verzweigungen passen schlecht hinein. |

### Wie die App Ereignisse bemerkt

| Weg | Abwägung |
| --- | --- |
| 1: Android weckt die App | Keine Dauermeldung, wenig Akku. Manche Auslöser gehen so nicht. |
| 2: Die App läuft immer mit | Fast alle Auslöser, dafür Dauermeldung und mehr Akkuverbrauch. |
| **3: Mischung (gewählt von Timo)** | Wie 1. Ein Dienst läuft nur, solange ein eingeschaltetes Makro ihn braucht. Laut Technikprobe braucht nur WLAN einen Dienst: Android 17 löscht die WLAN-Anmeldung, sobald der Prozess der App endet. Bluetooth, Kalender, Alarme und „Nicht stören“ wecken die App ohne Dienst. |

## Aufbau der App

Entwurf zum Ansehen: [clearautomate-entwurf.html](clearautomate-entwurf.html). Er legt Aufbau und Stil fest, nicht jeden Abstand.

```
┌──────────────────────┐  ┌──────────────────────┐  ┌──────────────────────┐
│ Makros               │  │ ✕                (●) │  │ Aktion hinzufügen    │
│ 3 von 4 eingeschaltet│  │ Musik im Auto        │  │ [ Suchen           ] │
│ ┌──────────────────┐ │  │ Wenn sich [Autoradio]│  │ ┌────────┐┌────────┐ │
│ │ Ruhe im Termin   │ │  │ verbindet, [Spotify] │  │ │Ton,Ruhe││ Medien │ │
│ │ 15 Minuten … (●) │ │  │ öffnen und …         │  │ └────────┘└────────┘ │
│ └──────────────────┘ │  │ ┌──────────────────┐ │  │ ┌────────┐┌────────┐ │
│ ┌──────────────────┐ │  │ │ Bluetooth        │ │  │ │ Apps   ││Meldung │ │
│ │ Musik im Auto(●) │ │  │ └┬─ nur wenn ──────┘ │  │ └────────┘└────────┘ │
│ └──────────────────┘ │  │ ┌┴─────────────────┐ │  │ ┌────────┐┌────────┐ │
│                  [+] │  │ │ Keine Musik      │ │  │ │Nachr.  ││ Ablauf │ │
│ Makros Vorlagen Verl.│  │ [Testen] [Speichern] │  │ Zuletzt benutzt      │
└──────────────────────┘  └──────────────────────┘  └──────────────────────┘
```

- **Makros:** Karten mit Name, Satz und Schalter. Eingeschaltet hellblau, ausgeschaltet grau, wie die Wecker in clearclock. Fehlt einem Makro eine Berechtigung, steht das auf der Karte, mit Knopf zum Beheben.
- **Vorlagen:** fertige Makros zum Übernehmen und freien Ändern.
- **Verlauf:** was wann lief und was warum nicht lief.
- **Editor:** oben der Satz, darunter die Karten. Beide zeigen immer denselben Stand. Ein Tipp auf ein blaues Wort springt zur passenden Karte. Ein Tipp auf eine Karte öffnet ihre Einstellungen als Blatt von unten. Aktionen ordnet man durch Ziehen um; für Screenreader gibt es „Nach oben“ und „Nach unten“.
- **Ein Satz für beide Stellen:** Übersicht und Editor zeigen denselben erzeugten Satz, die Übersicht ohne blaue Wörter. Nach vier Zeilen endet er mit „und 6 weitere Schritte“. Die Sätze auf den Karten im Entwurf sind nur Beispiele.
- **Noch nicht gezeichnet:** Einstellungen eines Bausteins, Vorlagen, Verlauf, Zuverlässigkeit, mehrere Auslöser und Bedingungen, dunkle Fassung. Stufe 1 beginnt mit diesen Entwürfen, gebaut werden sie erst, wenn Timo sie gesehen hat.
- **Baustein hinzufügen:** Suche, Gruppen, „Zuletzt benutzt“. Braucht ein Baustein eine Berechtigung, Internet oder den Dauerbetrieb, steht das vor dem Hinzufügen dabei.
- **Stil:** feste blaue Palette wie im Entwurf (`#2d628c` auf `#cde5ff`), hell und dunkel, große Rundungen, kurze ruhige Bewegungen. Keine wechselnden Systemfarben.

## Wie ein Makro funktioniert

- **Auslöser:** einer oder mehrere. Einer davon genügt.
- **Bedingungen:** keine oder mehrere. Alle müssen stimmen, geprüft wird im Moment des Auslösens.
- **Aktionen:** laufen der Reihe nach. Scheitert eine, läuft der Rest weiter, und der Fehler steht im Verlauf.
- **Läuft ein Makro noch,** wenn es erneut ausgelöst wird, kommt der neue Lauf danach dran.
- **Platzhalter:** Auslöser liefern Angaben wie `[Vorname]`, `[Termin]`, `[Ort]` oder `[Gerät]`. In Textfeldern wählt man sie aus, tippen muss man sie nicht. Angeboten werden nur die, die jeder Auslöser des Makros liefert.
- **Bausteine, die einen Termin brauchen** („bis zum Terminende“, „Termin hat einen Ort“, „Termin liegt in Kalender X“), gibt es nur, wenn alle Auslöser des Makros Termin-Auslöser sind. „Bis zum Terminende“ entfällt beim Auslöser „Termin: Ende“. Ändert man die Auslöser so, dass ein Baustein nicht mehr passt, markiert der Editor ihn, und das Makro lässt sich erst danach wieder einschalten.
- **Testen:** startet die Aktionen sofort, ohne Auslöser und Bedingungen. Platzhalter kommen vom nächsten echten Ereignis (nächster Termin, nächster Geburtstag), sonst aus Beispieldaten. „Nicht stören“ endet im Test nach 10 Sekunden von selbst.
- **Verbunden** heißt: Die Verbindung kommt neu zustande. Besteht sie beim Einschalten des Makros oder nach einem Neustart schon, löst das nichts aus. Kurze Abbrüche unter zwei Minuten zählen nicht als neue Verbindung.
- **Warten:** in Stufe 1 höchstens 60 Sekunden.

### Verpasst, verschoben, neu gestartet

- Jeder Auslöser läuft je Ereignis höchstens einmal, auch wenn der Termin danach verschoben wird. Liegt der neue Beginn noch in der Zukunft, gilt der verschobene Termin als neues Ereignis.
- **Termin:** Ist der Zeitpunkt „15 Minuten vorher“ schon vorbei, der Termin aber noch nicht zu Ende, läuft das Makro sofort. Das gilt für kurzfristig eingetragene Termine, nach einem Neustart und beim Einschalten des Makros.
- **Geburtstag:** Wird am selben Tag nachgeholt.
- **Uhrzeit:** Wird bis zu 15 Minuten nachgeholt, sonst steht „Verpasst“ im Verlauf.
- Ein durch Neustart abgebrochener Lauf wird nicht fortgesetzt. „Nicht stören“ ist davon ausgenommen, siehe unten.

Jeder Baustein ist in sich abgeschlossen: Einstellungen, Berechtigungen, Satzteil und Ausführung gehören zusammen. Der Satz entsteht aus ganzen Satzteilen je Sprache, nicht aus einzelnen Wörtern.

## Bausteine der Stufe 1

| Auslöser | Bedingungen | Aktionen |
| --- | --- | --- |
| Termin: vor Beginn, Beginn, Ende | Uhrzeit und Wochentag | „Nicht stören“ an: bis zum Terminende, für eine Dauer oder bis zum Ausschalten |
| Uhrzeit und Wochentage | Termin liegt in Kalender X | „Nicht stören“ aus |
| Kontakt hat Geburtstag, um Uhrzeit | Termin hat einen Ort | App öffnen |
| Bluetooth-Gerät verbunden oder getrennt | Mit WLAN X verbunden oder nicht | Musik abspielen oder pausieren |
| WLAN verbunden oder getrennt | „Nicht stören“ ist an oder aus | Meldung, mit bis zu drei Knöpfen |
| Von Hand | Musik läuft oder läuft nicht | Nachricht vorbereiten (öffnet die SMS-App, gesendet wird von Hand) |
| | | Warten |

Ganztägige Termine ignoriert der Termin-Auslöser, außer man schaltet sie ein. Knöpfe in Meldungen öffnen eine App, einen Link oder eine vorbereitete Nachricht.

Bluetooth-Geräte erkennt die App an der Adresse. Der Name fehlt beim Verbinden manchmal. Meldet sich ein Gerät zugleich klassisch und über LE, zählt das als eine Verbindung.

### „Nicht stören“

- Die App legt einen eigenen Modus an. Vorbild ist `bedtime/BedtimeDnd.kt` in clearclock. Die Regeln bleiben ungesetzt, dann übernimmt Android beim Anlegen Timos Ausnahmen. Spätere Änderungen an „Bitte nicht stören“ übernimmt der Modus aber nicht: Ab Android 15 steht er als eigener Eintrag unter Einstellungen → Modi, mit eigenen Ausnahmen. Die App erklärt das beim Einrichten und hat einen Knopf „Ausnahmen einstellen“, der direkt zur Seite ihres Modus führt. Derselbe Knopf steht auf der Seite „Zuverlässigkeit“.
- Schaltet Timo den Modus von Hand aus, meldet Android das sofort (`AUTOMATIC_ZEN_RULE_STATUS_CHANGED`, auch bei geschlossener App).
- Seit Android 15 kann eine neue App nur ihren eigenen Modus beenden. „Nicht stören aus“ beendet deshalb nur, was clearautomate eingeschaltet hat. Selbst eingeschaltetes „Nicht stören“ und die Schlafenszeit bleiben an. Das steht am Baustein.
- „Nicht stören an“ ist ein Zustand, kein einmaliger Befehl. Die App merkt sich jeden Grund (dieser Termin, diese Dauer, bis zum Ausschalten) und lässt den Modus an, solange mindestens ein Grund gilt. Überlappende und dicht aufeinanderfolgende Termine sind damit abgedeckt.
- Die Gründe überstehen einen Neustart. Wird ein Termin verschoben oder gelöscht, passt die App das Ende an.
- „Nicht stören aus“ und das Ausschalten von Hand streichen alle Gründe, die gerade gelten. Für diese Termine bleibt der Modus aus, auch wenn sich der Kalender danach ändert. Spätere Termine schalten ihn wieder ein. Kommt Timo während eines Termins nach Hause, ist er also wieder erreichbar, wie bei seinem heutigen Makro.

## Vorlagen der Stufe 1

| Vorlage | Ablauf |
| --- | --- |
| Ruhe im Termin | 15 Minuten vor einem Termin → „Nicht stören“ bis zum Terminende |
| Zu Hause wieder erreichbar | Mit dem WLAN zu Hause verbunden → „Nicht stören“ aus |
| Musik im Auto | Bluetooth-Gerät verbunden, keine Musik läuft → Spotify öffnen, 5 Sekunden warten, Musik abspielen |
| Geburtstage | Kontakt hat Geburtstag, 10 Uhr → Meldung mit Knopf „Nachricht schreiben“ |

- **Musik abspielen** startet die Musik ohne die App zu öffnen, auch bei gesperrtem Handy. Hat die Musik-App eine Wiedergabe-Sitzung, sendet die App ihr `play()`. Sonst schickt sie `MEDIA_PLAY` an den Medienknopf-Empfänger der Musik-App. Das startet Spotify auch, wenn es nicht läuft. Bis die Musik spielt, dauert es dann etwa 15 Sekunden. Spotify nur zu öffnen startet keine Musik.
- **Musik im Auto:** Läuft nach 20 Sekunden noch nichts, versucht „Musik abspielen“ es einmal erneut. Geht auch das nicht, kommt eine Meldung „Musik starten“ zum Antippen. Spotify ohne vorherige Wiedergabe spielt auch auf `MEDIA_PLAY` nichts. Dann hilft nur die Meldung.
- Beim Übernehmen fragt die App nur das Nötige ab, etwa WLAN, Gerät oder Musik-App.
- Der Geburtstagstext lässt sich in einem normalen Textfeld ändern. Timos eigener Text kommt nicht in die App, weil der Quellcode öffentlich ist. Er trägt ihn selbst ein.
- Geburtstag am 29. Februar: in anderen Jahren am 28. Februar. Kontakte ohne Nummer bekommen eine Meldung ohne Knopf. Je Geburtstagskind eine Meldung.

## Zuverlässigkeit

- Zeitpunkte plant die App mit genauen Alarmen (`setExactAndAllowWhileIdle`), aber nie als Wecker (`setAlarmClock`). So erscheint nichts im Uhr-Widget. In der Technikprobe kamen alle Alarme auf unter eine Sekunde genau.
- Kalenderänderungen meldet ein `JobScheduler`-Job mit Inhalts-Auslöser, ohne regelmäßiges Nachsehen. Änderungen in Google Kalender kommen nach etwa einer Minute an, weil sie über Googles Server laufen. Ohne Netz kommen sie erst mit der nächsten Synchronisierung.
- Genaue Alarme muss man ab Android 14 meist erst erlauben. Ohne Erlaubnis laufen Makros trotzdem, können aber eine Stunde oder im Energiesparmodus noch später kommen. Die App sagt das deutlich, und zwar schon beim Einschalten eines Makros mit Termin oder Uhrzeit.
- Eine Seite „Zuverlässigkeit“ in den Einstellungen zeigt, was fehlt: Berechtigungen, genaue Alarme, Akku-Einschränkung. Jeder Punkt hat einen Knopf zur passenden Systemseite.
- Der Verlauf hält Auslöser, Ergebnis und Grund fest, zum Beispiel „Nicht gelaufen: Musik lief schon“. 30 Tage, höchstens 500 Einträge, nur auf dem Handy, ohne Nachrichtentexte.

## Datenschutz und Berechtigungen

- **Stufe 1 kommt ohne Internetzugriff aus.** Erst Stufe 2 braucht ihn.
- Berechtigungen fragt die App erst ab, wenn ein Baustein sie braucht, mit einem Satz zur Begründung. Wird eine abgelehnt, bleibt das Makro gespeichert, aber ausgeschaltet.

| Berechtigung | Baustein |
| --- | --- |
| Kalender lesen | Termin |
| Kontakte lesen | Geburtstag |
| Geräte in der Nähe | Bluetooth |
| Standort, auch im Hintergrund | WLAN, weil Android den Namen des Netzes sonst nicht verrät |
| „Nicht stören“-Zugriff | „Nicht stören“ |
| Benachrichtigungszugriff | Erkennen, ob Musik läuft, und Musik steuern |
| Über anderen Apps einblenden | App aus dem Hintergrund öffnen |
| Meldungen senden | Meldung |

Google verlangt für den Standort im Hintergrund eine Erklärung in der Play Console, ein kurzes Video, einen Hinweis in der App und eine Datenschutzerklärung. Lehnt Google ab, entfällt der WLAN-Baustein.

Für Kontakte gilt ab dem 27.01.2027 etwas Ähnliches: Apps mit Zielversion 37 dürfen sie nur lesen, wenn Androids Kontaktauswahl nicht reicht, und müssen das in der Play Console begründen. Google nennt die Verwaltung der Geburtstage aller Kontakte als Beispiel, aber keine Automatisierungs-Apps. Lehnt Google ab, wählt man die Kontakte für den Geburtstags-Auslöser einzeln aus.

**Es gibt nur eine Fassung der App,** die aus dem Play Store. Wie bei clearscan wird F-Droid nicht bedient.

Makros gehören zum Android-Backup, der Verlauf nicht. Außerdem lassen sich alle Makros als Datei sichern und wiederherstellen. So nimmt Timo sie aus der Debug-Version in die spätere Play-Store-Version mit.

## Technik

| Thema | Entscheidung |
| --- | --- |
| Paket | `eu.clearautomate.app`, Debug-Version `eu.clearautomate.app.debug` |
| Sprache, UI | Kotlin, Jetpack Compose, Material 3, Room, DataStore; Versionen wie clearscan |
| Android | ab 10 (API 29), weil der eigene „Nicht stören“-Modus erst dort sauber geht; Zielversion 37 |
| Speicherformat | Makros mit Versionsnummer je Baustein, damit spätere Versionen alte Makros lesen können |
| Sprachen | Englisch (Standard) und Deutsch von Anfang an, die übrigen 14 der clear-Familie vor dem Store-Start |
| Repo | `C:\Users\localuser\code\clearautomate`, öffentlich auf GitHub [Timo] |
| Lizenz | Source Available [Timo]: Jeder darf den Quellcode ansehen und prüfen, aber ohne schriftliche Erlaubnis nicht nutzen, ausführen, bauen, kopieren, ändern oder weitergeben. Rechteinhaber: Timo Genzen. |

Lizenztext: wie `LICENSE` in clearlauncher, ohne Abschnitt 6 (frühere GPL-Versionen) und mit Kontakt über clearapps.eu. Er erlaubt ausdrücklich, die offizielle App zu benutzen, und nennt die Rechte, die GitHub bei öffentlichen Repos einräumt (Ansehen und Forken). In Texten nie „Open Source“ schreiben. Kein Code aus GPL-Projekten anderer. Beiträge Fremder nimmt das Repo nicht an.

## Reihenfolge

0. **Technikprobe** auf Timos Handy, Wegwerf-Code: WLAN-Wechsel ohne Dienst erkennen, Bluetooth bei geschlossener App, Spotify bei gesperrtem Handy starten, genaue Alarme, Ausnahmen des eigenen „Nicht stören“-Modus. Erledigt am 21.12.2026 auf Android 17. Die Ergebnisse stehen in den Abschnitten oben. WLAN geht nicht ohne Dienst, deshalb läuft ein Dienst nur für WLAN-Makros.
1. **Kern:** zuerst die fehlenden Entwürfe, dann Übersicht, Editor, Verlauf, Bausteine und vier Vorlagen wie oben. Danach nutzt Timo die App im Alltag.
2. **Losfahren zum Termin:** Fahrzeit, Knopf „Navigation starten“, auch für kurzfristige Termine und lange Fahrten. Vorher zu klären: Die heute genutzten Dienste Nominatim und OSRM sind freie öffentliche Server und nicht für eine verbreitete App gedacht.
3. **Mehr Logik:** Wenn/Sonst, Wiederholen, eigene Variablen, „eine von mehreren Bedingungen“. Dazu der Dauerbetrieb mit den ersten Auslösern, die ihn brauchen, zum Beispiel „App wurde geöffnet“.
4. **Breite:** weitere Bausteine in Paketen Richtung MacroDroid. Die Reihenfolge legt Timo fest.
5. **Reif für den Store:** übrige Sprachen, Barrierefreiheit, Googles Erklärungen. Kann nach Stufe 2 vorgezogen werden.

Jede Stufe bekommt einen eigenen Umsetzungsplan und ist für sich benutzbar.

**Grenzen im Play Store:** SMS und Anrufliste sind streng geregelt. Google nennt eine Ausnahme für Automatisierungs-Apps, entscheidet aber im Einzelfall. Manche Systemeinstellungen sperrt Android für normale Apps ganz. Den vollen Umfang von MacroDroid wird die Play-Store-Version deshalb wohl nicht erreichen.

## Wann Stufe 1 gut ist

- Timos vier Makros laufen sieben Tage im Alltag. Jeder Termin, jede Bluetooth-Verbindung und jeder Geburtstag steht richtig im Verlauf. Die entsprechenden MacroDroid-Makros sind dabei ausgeschaltet.
- Mit erlaubten genauen Alarmen beginnt „Nicht stören“ höchstens eine Minute neben der geplanten Zeit.
- Überlappende, verschobene, gelöschte und kurzfristig eingetragene Termine sowie ein Neustart mitten im Termin sind automatisch getestet.
- Bei „Musik im Auto“ zählt als Erfolg, dass die Musik spielt. Die Meldung zum Antippen ist nur der Notnagel und gilt nicht als bestanden.
- Das Uhr-Widget von clearlauncher zeigt keinen falschen Wecker, und es gibt keine Dauermeldung. Ausnahme ist WLAN: Solange ein WLAN-Makro eingeschaltet ist, läuft ein Dienst mit Dauermeldung.
- „Musik im Auto“ lässt sich ohne Vorlage in unter zwei Minuten bauen.
- Timo findet die App schön.

Getestet wird zuerst im Emulator `App_Tests_Pixel_9`. WLAN, Bluetooth, Spotify und Pünktlichkeit gehen nur auf Timos Handy. Auf beiden nur die Debug-Version.

## Was Timo selbst erledigen muss

- Für die Technikprobe Wireless Debugging einschalten und einmal ein Bluetooth-Gerät und das WLAN verbinden.
- Während der sieben Tage die passenden MacroDroid-Makros ausschalten.

## Dem Entwickler überlassen

Aufbau der Module, Datenbank, Planung der Alarme, Erkennen von Kalenderänderungen, Wortlaut der Satzteile, Symbole, genaue Abstände und Bewegungen innerhalb des Entwurfs.
