# clearautomate Fundament (Stufe 0 und Kernlogik) – Umsetzungsplan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Ziel:** Das Repo steht, die offenen Android-Fragen sind auf Timos Handy beantwortet, die fehlenden Bildschirme sind gezeichnet, und die Logik der Makros ist fertig und getestet.

**Aufbau:** Die gesamte Logik liegt als reines Kotlin ohne Android unter `core/` und wird auf dem PC getestet. Zeit, Kalender und Systemzustand kommen immer als Parameter hinein. Die Technikprobe ist Wegwerf-Code auf einem eigenen lokalen Zweig und kommt nie nach `main`.

**Technik:** Kotlin 2.4.21, AGP 9.5.3, Compose-BOM 2026.12.00, Material3 1.5.0, kotlinx.serialization 1.11.0, Coroutines 1.10.2, JUnit 4.13.2, `java.time`.

**Spec:** [2026-12-19-clearautomate-design.md](../specs/2026-12-19-clearautomate-design.md)

**Danach:** Ein zweiter Plan baut die sichtbare App: Datenbank, Anbindung an Android, Editor, Vorlagen, Verlauf, Sicherung. Er hängt von den Ergebnissen der Technikprobe und von Timos Urteil über die Entwürfe ab und wird deshalb erst dann geschrieben. Dieses Fundament ergibt noch keine App, die Timo benutzen kann.

## Global Constraints

- Paket und Namespace `eu.clearautomate.app`, Debug `eu.clearautomate.app.debug`; minSdk 29, targetSdk 37, compileSdk 37.1.
- Stufe 1 ohne `INTERNET`. Nie `setAlarmClock`. Kein Code aus GPL-Projekten anderer.
- Repo öffentlich: `C:\Users\localuser\code\clearautomate`, `Unharmed1613/clearautomate`, ein Zweig `main`. In Texten „Source Available“, nie „Open Source“.
- **Nichts Privates ins Repo:** kein Inhalt aus `Meine MacroDroid-Makros.md` (WLAN-Name, Geburtstagstext), keine echten Geräte, Kontakte oder Termine, auch nicht in Tests.
- Commit-Autor `Timo Genzen <328656559+Unharmed1613@users.noreply.github.com>`, nur lokal im Repo gesetzt. Code, Kommentare und Commits auf Englisch.
- `core/` importiert nichts aus `android.*` oder `androidx.*`.
- Emulator `emulator-5580`, adb immer mit `-s`. Timos Handy nur in Task 2 und nur nach Bescheid. Nur Debug-Versionen installieren.

## Review Focus

1. Ein Makro wird ausgeschaltet oder gelöscht, während sein „Nicht stören“ läuft: Der Modus endet, sofern kein anderer Grund gilt. → Task 5
2. Zeitumstellung: Ein Makro um 02:30 läuft in der Nacht ohne 02:30 einmal, in der Nacht mit doppeltem 02:30 auch nur einmal. → Task 6
3. Die Sicherungsdatei stammt aus einer neueren Version: Unbekannte Bausteine bleiben erhalten, das Makro ist ausgeschaltet, nichts stürzt ab. → Task 3
4. Platzhalter ohne Wert, zum Beispiel ein Termin ohne Ort: Der Text enthält eine Leerstelle statt `[Ort]`. → Task 8
5. Eine Terminserie: Jeder einzelne Termin der Serie löst aus, nicht nur der erste. → Task 4

## Dateien

```
app/src/main/java/eu/clearautomate/app/
  MainActivity.kt                 leerer Startbildschirm bis zum nächsten Plan
  core/model/Macro.kt             Macro, BlockRef, EventData, EventKind
  core/model/Blocks.kt            Parameter aller Bausteine der Stufe 1
  core/model/BlockRegistry.kt     Typ → Parameter, Version, Bedarf
  core/model/MacroCodec.kt        JSON für Speicher und Sicherung
  core/model/MacroCheck.kt        passt alles zusammen?
  core/plan/CalendarPlanner.kt    welche Termine sind fällig, wann wieder wecken
  core/plan/DailyPlanner.kt       Uhrzeit-Auslöser
  core/plan/Birthdays.kt          Geburtstage
  core/plan/ConnectionFilter.kt   kurze Abbrüche aussortieren
  core/dnd/DndState.kt            Gründe für „Nicht stören“
  core/sentence/Sentence.kt       Satz aus Satzteilen
  core/run/MacroRunner.kt         Bedingungen, Aktionen, Verlauf
  core/run/Placeholders.kt        [Vorname] und andere
app/src/test/java/…               je Datei ein Test mit gleichem Pfad
```

---

### Task 1: Repo und Projekt

**Files:** Create: Gradle-Dateien, `.gitignore`, `.gitattributes`, `keystore/debug.keystore` (aus clearscan übernehmen und anpassen), `LICENSE`, `README.md`, `AndroidManifest.xml`, `MainActivity.kt`, `values/strings.xml`, `values-de/strings.xml`, `docs/superpowers/{specs,plans}/`

- [x] **Step 1:** Projekt nach dem Vorbild von `C:\Users\localuser\code\clearscan` anlegen: gleiche Versionen und Build-Typen (`debug`, `release`, `trial`), ohne CameraX, OpenCV, Exif, PDFBox und `ndk`. `versionCode = 1`, `versionName = "0.1"`.
- [x] **Step 2:** `LICENSE` aus clearlauncher übernehmen: Name ersetzen, Abschnitt 6 streichen und neu nummerieren, Kontakt ist das Kontaktformular auf clearapps.eu (Adresse auf der Website nachsehen).
- [x] **Step 3:** `README.md` mit einem Satz zur App und dem Lizenzabschnitt wie in clearscan.
- [x] **Step 4:** `MainActivity` zeigt nur den App-Namen. Das Manifest enthält keine Berechtigungen.
- [x] **Step 5:** Run: `./gradlew :app:assembleDebug :app:testDebugUnitTest` · Expected: `BUILD SUCCESSFUL`
- [x] **Step 6:** Spec, diesen Plan und den Entwurf nach `docs/superpowers/` legen. Vor dem Commit das ganze Repo nach dem WLAN-Namen und dem Geburtstagstext durchsuchen. Expected: kein Treffer.
- [x] **Step 7:** Commit `chore: project setup`, dann `gh repo create clearautomate --public --source . --remote origin --push`.

### Task 2: Technikprobe auf Timos Handy

**Files:** Zweig `technikprobe`, nur lokal, nie gepusht. Create (in Drive): `01 Design/2026-12-19-clearautomate-technikprobe.md` mit den Ergebnissen.

Eine einfache Seite mit Knöpfen und einem Protokoll, das in eine Datei schreibt und auch bei geschlossener App weiterläuft. Keine Tests.

| Frage | Probe | Entscheidung |
| --- | --- | --- |
| WLAN ohne Dienst? | `registerNetworkCallback` mit `PendingIntent`, danach SSID lesen, Standort „Immer zulassen“. App aus der Übersicht wischen, WLAN aus und an, dreimal | SSID kommt jedes Mal: ohne Dienst. Sonst Dienst nur für WLAN-Makros |
| Bluetooth bei geschlossener App? | Manifest-Empfänger für `ACTION_ACL_CONNECTED` und `ACTION_ACL_DISCONNECTED` | Muss gehen, sonst Dienst auch hier |
| Spotify bei gesperrtem Handy? | a) App mit Overlay-Recht öffnen; b) Wiedergabe über vorhandene `MediaSession`; c) `MEDIA_PLAY` direkt an Spotifys Empfänger; je mit und ohne laufenden Spotify-Prozess | Reihenfolge der Versuche für „Musik abspielen“ |
| Pünktlich? | Fünf Alarme mit `setExactAndAllowWhileIdle`, Bildschirm aus, über mindestens eine Stunde | Höchstens 60 Sekunden Abweichung |
| Uhr-Widget? | Während ein Alarm geplant ist, clearlauncher ansehen | Kein Wecker sichtbar |
| Ausnahmen bei „Nicht stören“? | Eigener Modus nach `BedtimeDnd.kt`, Regeln ungesetzt lassen. Erlaubten und nicht erlaubten Kontakt anrufen lassen. Ausnahmen in Android ändern, wiederholen | Gelten sie nicht: Schritt „Ausnahmen einstellen“ beim Einrichten |
| Von Hand ausgeschaltet? | Modus in den Schnelleinstellungen beenden, dann Zustand lesen | Wie die App das bemerkt |
| Kalenderänderung? | `JobScheduler` mit Inhalts-Auslöser auf `CalendarContract`, Termin verschieben | Verzögerung messen; über 5 Minuten: zusätzlich regelmäßig nachsehen |

- [x] **Step 1:** Probe bauen und im Emulator starten, soweit es dort geht.
- [x] **Step 2:** Timo Bescheid geben: Wireless Debugging einschalten, ein Bluetooth-Gerät bereithalten, eine zweite Person oder ein zweites Telefon für den Testanruf.
- [x] **Step 3:** Proben durchführen, Ergebnis je Zeile mit Datum, Android-Version und Messwert notieren.
- [x] **Step 4:** Spec dort anpassen, wo das Ergebnis etwas entscheidet. Widerspricht ein Ergebnis der Spec, zuerst Timo fragen.
- [x] **Step 5:** Probe-App vom Handy entfernen (nur das Debug-Paket), erteilte Rechte verschwinden damit.

### Task 3: Modell, Speicherformat, Prüfung

**Files:** `core/model/*.kt` und Tests

**Interfaces – Produces:**

```kotlin
@Serializable data class BlockRef(val type: String, val version: Int, val params: JsonObject)
@Serializable data class Macro(val id: String, val name: String, val enabled: Boolean,
    val triggers: List<BlockRef>, val conditions: List<BlockRef>, val actions: List<BlockRef>)

enum class EventKind { NONE, CALENDAR, CONTACT, DEVICE, NETWORK }
@Serializable data class CalendarRef(val account: String, val name: String)   // ids change between phones
@Serializable data class EventRef(val eventId: Long, val begin: Long)         // epoch millis
sealed interface EventData {
    data class Calendar(val ref: EventRef, val calendar: CalendarRef, val title: String, val location: String,
        val end: Long, val allDay: Boolean) : EventData
    data class Birthday(val contactKey: String, val fullName: String, val phone: String?) : EventData
    data class Device(val name: String) : EventData
    data class Network(val ssid: String) : EventData
    object None : EventData
}

enum class BlockKind { TRIGGER, CONDITION, ACTION }
class BlockDef<P : Any>(val type: String, val version: Int, val kind: BlockKind, val serializer: KSerializer<P>,
    val provides: EventKind = EventKind.NONE, val needs: (P) -> EventKind = { EventKind.NONE },
    val migrate: (from: Int, JsonObject) -> JsonObject = { _, json -> json })
object BlockRegistry { fun find(type: String): BlockDef<*>?; fun <P : Any> ref(def: BlockDef<P>, params: P): BlockRef
    fun decode(ref: BlockRef): Any? }   // null = unknown type, newer version or broken params

object MacroCodec { fun encode(macros: List<Macro>): String; fun decode(text: String): DecodeResult }
sealed interface DecodeResult { data class Ok(val macros: List<Macro>) : DecodeResult; object NotABackup : DecodeResult }

enum class Problem { NO_TRIGGER, NO_ACTION, UNKNOWN_BLOCK, NEEDS_CALENDAR, EVENT_END_AT_END, BAD_VALUE }
data class Finding(val kind: BlockKind?, val index: Int?, val problem: Problem)
fun checkMacro(macro: Macro): List<Finding>                                    // empty = may be enabled
```

Typen und Parameter in `Blocks.kt` (alle Version 1):

| Typ | Parameter |
| --- | --- |
| `calendar.event` | `point: BEFORE_START/START/END`, `leadMinutes = 15` (1–1440), `includeAllDay = false` |
| `time.daily` | `minuteOfDay`, `weekdays: Set<DayOfWeek>` (nicht leer) |
| `contact.birthday` | `minuteOfDay = 600` |
| `bluetooth.device` | `address`, `name`, `connected` |
| `wifi.network` | `ssid`, `connected` |
| `manual` | – |
| `if.time` | `fromMinute`, `toMinute`, `weekdays` (über Mitternacht erlaubt, der Wochentag zählt am Beginn) |
| `if.calendar` | `calendars: List<CalendarRef>`; braucht CALENDAR |
| `if.location` | `present`; braucht CALENDAR |
| `if.wifi` | `ssid`, `connected` |
| `if.dnd` | `active` |
| `if.media` | `playing` |
| `dnd.on` | `until: EVENT_END/DURATION/MANUAL`, `minutes = 60` (1–1440); braucht CALENDAR nur bei EVENT_END |
| `dnd.off` | – |
| `app.open` | `packageName`, `label` |
| `media.control` | `play`, `packageName: String?` |
| `notify` | `title`, `text`, `buttons` (0–3: `label`, `kind: APP/LINK/MESSAGE`, `value`) |
| `message.prepare` | `text` |
| `wait` | `seconds` (1–60) |

- [x] **Step 1: Tests schreiben**

```kotlin
@Test fun everyBlockSurvivesEncodeAndDecode()          // one macro holding every type above
@Test fun unknownBlockIsKeptAndMacroIsDisabled() {
    val ok = MacroCodec.decode(backupWith("future.block", version = 1, enabled = true)) as DecodeResult.Ok
    assertEquals("future.block", ok.macros[0].actions[0].type)
    assertFalse(ok.macros[0].enabled)
    assertEquals(ok.macros, (MacroCodec.decode(MacroCodec.encode(ok.macros)) as DecodeResult.Ok).macros)
}
@Test fun newerVersionOfKnownBlockCountsAsUnknown()
@Test fun textThatIsNoBackupIsRejected()               // "", "{}", "hello", truncated JSON → NotABackup
@Test fun eventEndNeedsCalendarInEveryTrigger()        // calendar + manual trigger, dnd.on EVENT_END → NEEDS_CALENDAR at ACTION 0
@Test fun eventEndIsMeaninglessWhenTriggeredAtTheEnd() // point END → EVENT_END_AT_END
@Test fun dndForDurationWorksWithAnyTrigger()          // no findings
@Test fun waitOver60SecondsIsABadValue()
```

- [x] **Step 2:** Run: `./gradlew :app:testDebugUnitTest --tests "*core.model*"` · Expected: FAIL, nicht kompilierbar
- [x] **Step 3:** Umsetzen. Format der Sicherung: `{"app":"clearautomate","format":1,"macros":[…]}`.
- [x] **Step 4:** Derselbe Befehl · Expected: PASS
- [x] **Step 5:** Commit `feat: macro model, backup format and checks`

### Task 4: Termine planen

**Files:** `core/plan/CalendarPlanner.kt` und Test

**Interfaces – Consumes:** `EventData.Calendar`, `EventRef`, Parameter `CalendarEventParams` · **Produces:**

```kotlin
data class CalendarPlan(val due: List<EventData.Calendar>, val nextWake: Instant?)
/** events: all instances around now; ran: instances this trigger already fired for. */
fun planCalendar(params: CalendarEventParams, events: List<EventData.Calendar>, ran: Set<EventRef>, now: Instant): CalendarPlan
```

Regeln: Fällig ist ein Termin ab seinem Zeitpunkt, solange er nicht zu Ende ist; bei `END` bis 15 Minuten danach. Schon gelaufene `EventRef` zählen nicht noch einmal. Verschoben heißt: Es gibt ein gelaufenes `EventRef` mit derselben `eventId`, dessen `begin` nicht mehr in `events` vorkommt. Dann ist der Termin nur fällig, wenn sein neuer Beginn nach `now` liegt.

- [x] **Step 1: Tests schreiben** (Termin 15:00–16:00, Vorlauf 15)

```kotlin
@Test fun wakesFifteenMinutesBefore()       // now 12:00 → due empty, nextWake 14:45
@Test fun isDueAtLeadTime()                 // 14:45 → due
@Test fun shortNoticeEventIsDueAtOnce()     // now 14:55, not ran → due
@Test fun runningEventIsDueAfterRestart()   // 15:30, not ran → due
@Test fun finishedEventIsNotDue()           // 16:00 → not due
@Test fun ranEventIsNotDueAgain()
@Test fun movedToFutureIsANewEvent()        // ran 15:00, now 14:50, begin now 18:00 → nextWake 17:45
@Test fun movedIntoThePastDoesNotRunAgain() // ran 15:00, now 14:50, begin now 14:30 → not due
@Test fun everyInstanceOfASeriesRuns()      // same eventId yesterday (ran, still listed) and today → today due
@Test fun allDayIsIgnoredUnlessIncluded()
@Test fun overlappingEventsAreAllDue()
@Test fun endTriggerIsCaughtUpForFifteenMinutes() // 16:10 due, 16:16 not due
```

- [x] **Step 2:** Run: `./gradlew :app:testDebugUnitTest --tests "*CalendarPlannerTest"` · Expected: FAIL
- [x] **Step 3:** Umsetzen.
- [x] **Step 4:** Derselbe Befehl · Expected: PASS
- [x] **Step 5:** Commit `feat: plan calendar triggers`

### Task 5: Gründe für „Nicht stören“

**Files:** `core/dnd/DndState.kt` und Test

**Interfaces – Produces:**

```kotlin
@Serializable sealed interface DndReason { val macroId: String
    @Serializable data class Event(override val macroId: String, val ref: EventRef, val end: Long) : DndReason
    @Serializable data class Until(override val macroId: String, val at: Long) : DndReason
    @Serializable data class Manual(override val macroId: String) : DndReason }
@Serializable data class DndState(val reasons: Set<DndReason> = emptySet(), val silenced: Set<EventRef> = emptySet()) {
    fun add(reason: DndReason): DndState                 // ignored if its event is silenced
    fun off(): DndState                                  // clears reasons, silences their events
    fun withoutMacro(macroId: String): DndState
    fun refresh(events: List<EventData.Calendar>, now: Instant): DndState
    fun isOn(now: Instant): Boolean
    fun nextChange(now: Instant): Instant? }             // null = off, or on without an end
```

`refresh` übernimmt neue Endzeiten, entfernt abgelaufene Gründe und gelöschte Termine und vergisst `silenced`, sobald der Termin vorbei ist. Ein verschobener Termin (gleiche `eventId`, altes `begin` verschwunden) behält Grund oder Stummschaltung mit neuem `EventRef`, wenn er schon begonnen hat. Liegt der neue Beginn in der Zukunft, entfällt beides.

- [x] **Step 1: Tests schreiben**

```kotlin
@Test fun staysOnUntilTheLastOverlappingEventEnds()   // ends 16:00 and 16:30 → on at 16:10, off at 16:30
@Test fun laterEndWinsOverDuration()
@Test fun offSilencesRunningEventsOnly()              // off(), add(same event) → off; add(next event) → on
@Test fun calendarChangeDoesNotReviveASilencedEvent() // off(), end moves 16:00→17:00, refresh, add → still off
@Test fun movedEndIsFollowed()
@Test fun deletedEventEndsTheMode()
@Test fun eventMovedToTonightEndsTheMode()
@Test fun disablingTheMacroEndsItsReasonsOnly()
@Test fun manualReasonHasNoEnd()                      // isOn, nextChange == null
@Test fun survivesSerialization()
```

- [x] **Step 2:** Run: `./gradlew :app:testDebugUnitTest --tests "*DndStateTest"` · Expected: FAIL
- [x] **Step 3:** Umsetzen.
- [x] **Step 4:** Derselbe Befehl · Expected: PASS
- [x] **Step 5:** Commit `feat: track reasons for do not disturb`

### Task 6: Uhrzeit, Geburtstage, Verbindungen

**Files:** `core/plan/DailyPlanner.kt`, `core/plan/Birthdays.kt`, `core/plan/ConnectionFilter.kt` und Tests

**Interfaces – Produces:**

```kotlin
sealed interface DailyResult { object NotYet : DailyResult; object Due : DailyResult; object Missed : DailyResult }
/** lastHandled: day already run or logged as missed; enabledAt: earlier times are neither due nor missed. */
fun checkDaily(params: DailyParams, now: ZonedDateTime, lastHandled: LocalDate?, enabledAt: ZonedDateTime): DailyResult
fun nextDaily(params: DailyParams, after: ZonedDateTime): ZonedDateTime

data class ContactBirthday(val contactKey: String, val fullName: String, val phone: String?, val raw: String)
fun parseBirthday(raw: String): MonthDay?                 // "1990-05-04", "--05-04"; anything else null
fun birthdaysOn(day: LocalDate, contacts: List<ContactBirthday>): List<EventData.Birthday>
fun firstName(fullName: String): String                   // first word, trimmed

class ConnectionFilter(private val minGap: Duration = Duration.ofMinutes(2)) {
    fun onDisconnected(id: String, at: Instant)
    fun isNewConnection(id: String, at: Instant): Boolean }
```

Geburtstage sind am selben Tag ab der eingestellten Uhrzeit bis Mitternacht fällig; welche schon liefen, merkt sich der Aufrufer über `contactKey` und Tag.

- [x] **Step 1: Tests schreiben**

```kotlin
@Test fun dailyIsDueForFifteenMinutesThenMissed()     // 10:00: 09:59 NotYet, 10:15 Due, 10:16 Missed
@Test fun dailyRunsOncePerDay()
@Test fun enablingAfterTheTimeIsNotAMiss()
@Test fun dailySkipsOtherWeekdays()
@Test fun skippedHourRunsOnce()                       // Europe/Berlin, 2027-03-28, 02:30 → fires at 03:30, once
@Test fun doubledHourRunsOnce()                       // Europe/Berlin, 2027-10-31, 02:30 → first 02:30 only
@Test fun leapDayBirthdayFallsOnFeb28InOtherYears()   // --02-29: 2027-02-28 yes, 2028-02-28 no, 2028-02-29 yes
@Test fun unreadableBirthdayIsSkipped()               // "", "04.05.1990", "--13-40"
@Test fun firstNameIsTheFirstWord()                   // "  Anna Maria Muster " → "Anna"; "" → ""
@Test fun shortDropIsNotANewConnection()              // 119 s false, 120 s true, never seen before true
```

- [x] **Step 2:** Run: `./gradlew :app:testDebugUnitTest --tests "*core.plan*"` · Expected: FAIL bei den neuen Tests
- [x] **Step 3:** Umsetzen.
- [x] **Step 4:** Derselbe Befehl · Expected: PASS
- [x] **Step 5:** Commit `feat: daily times, birthdays and connection filter`

### Task 7: Der Satz

**Files:** `core/sentence/Sentence.kt` und Test; Satzteile in `values/strings.xml` und `values-de/strings.xml`; `SentenceStringsTest.kt`

**Interfaces – Produces:**

```kotlin
data class Phrase(val text: String, val kind: BlockKind, val index: Int)      // "sich {Autoradio} verbindet", braces = tappable
data class Connectors(val sentence: String, val sentenceWithIf: String, val or: String, val and: String,
    val comma: String, val more: (Int) -> String)                              // "Wenn %1$s, %2$s.", "Wenn %1$s und %2$s, %3$s."
data class Part(val text: String, val kind: BlockKind?, val index: Int?)       // kind null = plain text
/** maxActions lets the screen shorten the sentence until it fits four lines. */
fun buildSentence(triggers: List<Phrase>, conditions: List<Phrase>, actions: List<Phrase>,
    connectors: Connectors, maxActions: Int = Int.MAX_VALUE): List<Part>
```

Auslöser werden mit „oder“ verbunden, Bedingungen mit „und“, Aktionen mit Komma und „und“. Jeder Bausteintyp bekommt je Sprache eigene ganze Satzteile, zum Beispiel `bluetooth.device` getrennt für verbunden und getrennt. Geschweifte Klammern aus Nutzertexten (Gerätenamen) dürfen die Markierung nicht stören.

- [x] **Step 1: Tests schreiben**

```kotlin
@Test fun germanExample() = assertEquals(
    "Wenn sich Autoradio verbindet und keine Musik läuft, Spotify öffnen, 5 Sekunden warten und Musik abspielen.", text)
@Test fun tappablePartsPointToTheirBlock()            // "Spotify" → ACTION 0, "5 Sekunden" → ACTION 1
@Test fun twoTriggersAreJoinedWithOr()
@Test fun longMacroEndsWithRemainingSteps()           // 8 actions, maxActions 2 → ends with "und 6 weitere Schritte."
@Test fun oneRemainingStepIsSingular()                // "und 1 weiterer Schritt."
@Test fun bracesInADeviceNameStayText()               // device "Car {2}"
@Test fun everyBlockTypeHasPhrasesInBothLanguages()   // SentenceStringsTest reads both strings.xml against BlockRegistry
```

- [x] **Step 2:** Run: `./gradlew :app:testDebugUnitTest --tests "*Sentence*"` · Expected: FAIL
- [x] **Step 3:** Umsetzen, Satzteile für alle Typen aus Task 3 auf Englisch und Deutsch schreiben.
- [x] **Step 4:** Derselbe Befehl · Expected: PASS
- [x] **Step 5:** Commit `feat: describe a macro as a sentence`

### Task 8: Ablauf und Verlauf

**Files:** `core/run/MacroRunner.kt`, `core/run/Placeholders.kt` und Tests

**Interfaces – Consumes:** `Macro`, `BlockRegistry`, `EventData` · **Produces:**

```kotlin
interface ConditionChecker { suspend fun holds(params: Any, event: EventData): Boolean }
sealed interface ActionResult { object Done : ActionResult; data class Failed(val reason: String) : ActionResult }
interface ActionExecutor { suspend fun run(params: Any, event: EventData, macroId: String, test: Boolean): ActionResult }
enum class Outcome { RAN, RAN_WITH_ERRORS, CONDITION_NOT_MET, MISSED, TESTED }
data class LogEntry(val macroId: String, val macroName: String, val at: Instant, val triggerIndex: Int?,
    val outcome: Outcome, val blockKind: BlockKind?, val blockIndex: Int?, val reason: String?)
interface RunLog { suspend fun add(entry: LogEntry) }
fun prune(entries: List<LogEntry>, now: Instant): List<LogEntry>               // 30 days, newest 500

class MacroRunner(checker: ConditionChecker, executor: ActionExecutor, log: RunLog, now: () -> Instant) {
    suspend fun run(macro: Macro, triggerIndex: Int, event: EventData)
    suspend fun test(macro: Macro, event: EventData) }

enum class Placeholder { FIRST_NAME, FULL_NAME, EVENT, PLACE, START, END, DEVICE, NETWORK }
fun offeredPlaceholders(triggers: List<EventKind>): Set<Placeholder>
fun fill(text: String, event: EventData, zone: ZoneId, locale: Locale): String
```

Gespeichert werden Platzhalter sprachunabhängig als `{{first_name}}`; die App zeigt sie als `[Vorname]`. `reason` enthält nie Nachrichtentext, Kontaktnamen oder Termintitel.

- [x] **Step 1: Tests schreiben**

```kotlin
@Test fun actionsRunInOrder()
@Test fun failingActionDoesNotStopTheRest()           // RAN_WITH_ERRORS, blockIndex of the failure
@Test fun exceptionInAnActionCountsAsFailure()        // CancellationException is rethrown
@Test fun firstUnmetConditionIsLoggedAndNothingRuns() // CONDITION_NOT_MET, CONDITION, index 1
@Test fun secondRunOfTheSameMacroWaits()              // two run() calls: no interleaving
@Test fun differentMacrosRunSideBySide()
@Test fun testSkipsConditionsAndMarksActionsAsTest()  // test = true reaches the executor, outcome TESTED
@Test fun onlySharedPlaceholdersAreOffered()          // CALENDAR + NONE → empty; CALENDAR → EVENT, PLACE, START, END
@Test fun missingValueBecomesEmpty()                  // "Ort: {{place}}" without location → "Ort: "
@Test fun placeholderInsideAValueIsNotFilledAgain()   // event title "{{place}}" stays as it is
@Test fun pruneKeepsThirtyDaysAndFiveHundred()
```

- [x] **Step 2:** Run: `./gradlew :app:testDebugUnitTest --tests "*core.run*"` · Expected: FAIL
- [x] **Step 3:** Umsetzen, ein `Mutex` je Makro.
- [x] **Step 4:** Run: `./gradlew :app:testDebugUnitTest` · Expected: alle Tests PASS
- [x] **Step 5:** Commit `feat: run macros and keep a history`, dann `main` pushen

### Task 9: Fehlende Bildschirme zeichnen

**Files:** Modify: `01 Design/clearautomate-entwurf.html` (gleicher Stil, gleiche Datei)

- [x] **Step 1:** Zeichnen: Einstellungen eines Bausteins (Beispiel Termin), Vorlagen, Einrichten einer Vorlage, Verlauf mit einem nicht gelaufenen Makro, Zuverlässigkeit samt Weg dorthin, Editor mit zwei Auslösern und zwei Bedingungen, Karte mit fehlender Berechtigung, leere Übersicht. Dazu Übersicht und Editor dunkel.
- [x] **Step 2:** Im Browser prüfen: nichts abgeschnitten, Text mindestens 4,5:1 auf seinem Grund.
- [ ] **Step 3:** Timo zeigen und ändern, bis er sie freigibt. Erst danach beginnt der zweite Plan.

## Abschluss

- [x] Kerndateien nach dem Projektordner-Standard anlegen: `clearautomate.md`, `-funktionen.md`, `-entscheidungen.md`, `-changelog.md`.
- [x] Spec und Plan liegen im Repo; die Fassungen in Drive nach dem Push löschen und im Steckbrief auf das Repo verweisen.
- [ ] Zweiten Plan schreiben.

Task 2 und Task 9 brauchen Timo. Sie hängen nicht von Task 3 bis 8 ab und können vorher, nachher oder dazwischen laufen.

## Abweichungen bei der Umsetzung

Die Schnittstellen im Code gelten, nicht die oben. Für den zweiten Plan wichtig:

- `planCalendar` gibt auch `ran` zurück. Vor dem Ausführen speichern und nach jeder Kalenderänderung neu aufrufen. Die Termine müssen zwei Tage zurückreichen.
- `EventRef.seriesId` ist `ORIGINAL_ID`, falls vorhanden, sonst `EVENT_ID`. Ganztägige Termine vorher mit `allDayToLocal` umrechnen.
- `DailyResult.Due` und `Missed` tragen den Tag, der als erledigt zu speichern ist.
- `ConnectionFilter`: `known` speichern. `sync` beim Start der App, nach einem Neustart und beim Einschalten eines Makros aufrufen.
- `DndState.missing` hält Gründe, deren Termin gerade im Kalender fehlt. Ein Makro zuerst ausschalten, dann `withoutMacro` aufrufen.
- `MacroRunner` fragt `isEnabled` vor jeder Aktion. Neues Ergebnis `STOPPED`.
- `DecodeResult.Ok` meldet `fromNewerVersion` und `unreadable`.
- Satzteile immer mit `phraseText` füllen. Ohne Auslöser oder Aktion gibt es keinen Satz.
- `if.time` mit gleichem Anfang und Ende bedeutet den ganzen Tag.
