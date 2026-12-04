# Code erklärt: das Control-Programm

Diese Datei ist ein Leitfaden für Khaled und Ahmad: Welche Datei wozu da ist, in welcher
Reihenfolge man den Code liest und was die einzelnen Teile tun. Am Ende stehen Fragen, die bei
der Abgabe kommen können.

Stand: 04.12.2026, alle vier Pakete aus `ROADMAP.md` fertig und an der Simulation getestet.

---

## 1. Projekt in VS Code öffnen

- **Ordner öffnen:** Datei → Ordner öffnen → den Ordner `schein` wählen.
- **Java-Erweiterung:** Links auf „Erweiterungen“ (Strg+Shift+X), „Extension Pack for Java“ von
  Microsoft installieren. Danach ist der Code farbig, und man kann zu Methoden springen.
- **Diese Datei lesbar anzeigen:** Markdown-Datei öffnen, dann **Strg+Shift+V** (Vorschau).
- **Datei schnell öffnen:** **Strg+P** und den Namen tippen, z. B. `HttpApi`.
- **Zu einer Methode springen:** in einer Java-Datei **Strg+Shift+O** und den Namen tippen,
  z. B. `OpenDoors`.
- **Wo ist das definiert?** Auf einen Namen klicken und **F12** (oder Strg+Klick).
- **Wo wird das benutzt?** Rechtsklick → „Alle Verweise suchen“ (**Shift+F12**).
- **Was hat sich geändert?** Links „Quellcodeverwaltung“ (Strg+Shift+G).

## 2. Wegweiser: alle Dateien

| Datei / Ordner | Wozu | Lesen? |
| --- | --- | --- |
| `CODE_ERKLAERT.md` | Diese Datei | ja |
| `PROJEKT_KONTEXT.md` | Unsere Entscheidungen, Stand, offene Fragen (deutsch) | ja |
| `README.md` | Überblick, Bauen und Starten (englisch) | ja, kurz |
| `API.md` | Schnittstelle zwischen HMI und Control-Programm, in zwei Schichten | **ja, gehört zur Abgabe** |
| `ROADMAP.md` | Arbeitsplan mit den vier Paketen, alles abgehakt | überfliegen |
| `src/` | **Der Code**, siehe Abschnitt 4 | **ja** |
| `tests/FakeHmi.java` | Test-HMI zum Ausprobieren ohne die echte HMI | kurz |
| `docs/` | Aufgabenblatt (PDF) | einmal |
| `notes/` | Modbus-Adressen und Beobachtungen an der Simulation | bei Bedarf |
| `AGENTS.md` | Regeln für KI-Assistenten | nein |
| `lib/EasyModbusJava.jar` | Fertige Modbus-Bibliothek (nicht von uns) | nein |
| `Makefile`, `manifest.txt` | Bauen unter Linux/Mac, Einstellungen für das JAR | nein |
| `.vscode/` | Einstellungen für VS Code (Formatierung) | nein |
| `build/` | Entsteht beim Bauen, ist nicht in Git | nein |

## 3. Das große Bild

```
                 HMI (Elias und Joshua, Rust, Port 8081)
   Befehle und GET  │                    ▲  Meldungen bei jeder Änderung
                    ▼                    │
             HttpApi.java          HmiClient.java
              (Paket 3)              (Paket 4)
                    │                    ▲
                    │           SensorMonitor.java
                    │         (Paket 4, alle 100 ms)
                    ▼                    │
             ElevatorController.java ────┘
               Paket 2: Türlogik  (OpenDoors, CloseDoors, ResetSimulation)
               Paket 1: Signale   (IsDoorOpened, SetOpenMotor, ...)
                    │
                    ▼  Modbus/TCP (Bibliothek EasyModbus)
             SPS-Simulation (ea-pc111, Port 506)
```

`main.java` legt alle Teile an, verbindet sie und startet sie.

**Die Schichten bleiben getrennt** (so verlangt es `AGENTS.md`):

- Nur Paket 1 spricht mit Modbus.
- Die Türlogik (Paket 2) benutzt nur Paket 1.
- Der HTTP-Teil (Paket 3 und 4) benutzt nur die Methoden aus Paket 1 und 2 und enthält selbst
  keine Türlogik.

**Drei Abläufe laufen gleichzeitig** (in Java heißen sie *Threads*):

1. **Haupt-Thread:** die Schleife in `SensorMonitor.Run()`. Sie liest alle 100 ms die Sensoren.
2. **HTTP-Thread:** Der eingebaute `HttpServer` von Java beantwortet die Anfragen der HMI, eine
   nach der anderen.
3. **Bewegungs-Thread:** Für jeden Tür-Befehl startet ein neuer Thread. Er läuft, bis die Tür
   am Ziel ist. So muss die HTTP-Antwort nicht warten, bis die Tür sich bewegt hat.

## 4. Die Dateien in Lesereihenfolge

### 4.1 `src/main.java`: der Startpunkt

Java startet ein Programm immer mit der Methode `public static void main(String[] args)`. In
`args` stehen die Wörter, die man beim Start hinter `main` schreibt.

Ablauf:

1. `new ElevatorController()` legt das Objekt an, das mit der SPS spricht.
2. `ConnectToElevator()` baut die Modbus-Verbindung auf. Ohne VPN oder Labornetz bricht das
   Programm hier ab.
3. Das erste Argument wird zum Befehl (`command`). Ohne Argument gilt `status`.
4. Bei `server`:
   - Das zweite Argument ist der HMI-Rechner, ohne Angabe `localhost`.
   - `HttpApi` startet den HTTP-Server (Paket 3).
   - `SensorMonitor.Run()` meldet ab jetzt jede Änderung an die HMI (Paket 4). Diese Schleife
     endet nie, deshalb läuft das Programm, bis man Strg+C drückt.
5. Bei `open`, `close`, `reset` wird die passende Methode einmal aufgerufen. Das ist zum Testen
   ohne HMI gedacht.
6. `PrintStatus()` gibt am Ende die fünf Sensorwerte aus.

Hinweis: Die Klasse heißt `main` (klein geschrieben), weil das `Makefile` sie so aufruft. Üblich
wären in Java Klassennamen mit großem Anfangsbuchstaben.

### 4.2 `src/ElevatorController.java`: Signale und Türlogik

**Oben: die Felder** (Variablen, die zum Objekt gehören)

- `host` und `port`: wo die SPS läuft.
- `COIL_...` und `INPUT_...`: die Modbus-Adressen als Namen. `static final` heißt: ein fester
  Wert, der sich nie ändert. So steht im Code `INPUT_DOOR_OPENED` statt einer nackten `80`.
- `POLL_INTERVAL_MS = 100`: alle 100 ms wird gelesen, wie im Aufgabenblatt empfohlen.
- `stopRequested`: wird bei einem Reset über HTTP auf `true` gesetzt, damit eine laufende
  Türbewegung aufhört (siehe Paket 2).
- `MBTCPClient`: das Objekt aus der EasyModbus-Bibliothek, das die Verbindung hält.

**Paket 1: ein Signal lesen oder schreiben**

- `ReadInput(adresse)` liest einen Eingang. `ReadDiscreteInputs(adresse, 1)` liefert eine Liste
  (ein Array) mit einem Wert, `[0]` nimmt diesen ersten Wert.
- `IsDoorOpened()`, `IsDoorClosed()`, `IsMotorReady()`, `IsMotorOn()`, `IsMotorError()` rufen
  nur `ReadInput` mit der passenden Adresse auf.
- `ReadAllSensors()` liest alle fünf Eingänge (80 bis 84) mit einer einzigen Anfrage. Das
  braucht Paket 4.
- `SetOpenMotor(true/false)`, `SetCloseMotor(...)`, `SetReset(...)` schreiben einen Ausgang
  (Coil) mit `WriteSingleCoil`.
- **`synchronized`** vor diesen Methoden: Mehrere Threads benutzen dieselbe Modbus-Verbindung.
  `synchronized` sorgt dafür, dass immer nur einer gleichzeitig hinein darf. Sonst könnten
  sich zwei Anfragen auf der Leitung vermischen.

**Paket 2: die Türlogik**

`OpenDoors()` (und genauso `CloseDoors()`):

1. Liegt ein Motorfehler vor? Dann nichts tun.
2. Ist die Tür schon offen? Dann auch nichts tun.
3. Den anderen Motor ausschalten, damit nie beide gleichzeitig laufen.
4. Den Öffnen-Motor einschalten.
5. Schleife: solange die Tür nicht offen ist,
   - bei `stopRequested` (Reset von der HMI): Motor aus, aufhören,
   - bei Motorfehler: Motor aus, aufhören,
   - sonst 100 ms warten (`Thread.sleep`) und wieder prüfen.
6. Tür ist offen: Motor ausschalten.

`ResetSimulation()`: zuerst beide Motoren aus, dann den Reset-Ausgang 200 ms lang auf `true` und
wieder auf `false`. Ohne das Ausschalten würde die Tür nach dem Reset sofort weiterfahren, weil
die SPS unsere Ausgänge behält.

### 4.3 `src/HttpApi.java`: der HTTP-Server (Paket 3)

- `implements HttpHandler`: Die Klasse verspricht Java, eine Methode `handle()` zu haben. Der
  `HttpServer` ruft sie bei jeder Anfrage auf.
- `Start()`: erstellt den Server auf Port 8080. `0.0.0.0` heißt: Anfragen von jedem Rechner
  annehmen, nicht nur vom eigenen. `createContext("/", this)` schickt alle Pfade an `handle()`.
- `handle()`: liest Methode (`GET`/`POST`) und Pfad und verteilt weiter. Geht dabei etwas schief
  (z. B. Modbus-Verbindung weg), fängt der `catch`-Block den Fehler und antwortet `500`.
- `HandleGet()`: einer der fünf Sensorpfade → `SendValue()` mit dem aktuellen Wert. Unbekannter
  Pfad → `404`.
- `HandlePost()`: `/door/open`, `/door/close` → `HandleDoorCommand()`; `/reset` → `Reset()`.
- `HandleDoorCommand()`: bei Motorfehler `409`, sonst `StartMovement()` und sofort `202`.
- `StartMovement()`:
  - Läuft schon eine Bewegung (`movementThread.isAlive()`), wird der Befehl ignoriert, die
    Antwort ist trotzdem `202` (so steht es in `API.md`).
  - Sonst entsteht ein neuer `Thread`. Was er tun soll, steht im `Runnable` in der Methode
    `run()`: `OpenDoors()` oder `CloseDoors()` aufrufen.
  - Der `try`/`catch` in `run()` ist nötig, weil `run()` keine Fehler nach außen werfen darf.
- `Reset()`: setzt `stopRequested`, wartet mit `join()`, bis die laufende Bewegung aufgehört hat
  (höchstens etwa 100 ms), und ruft dann `ResetSimulation()` auf.
- `SendValue()`: baut den Text `{"value": true}` von Hand, setzt `Content-Type:
  application/json` und schickt ihn mit Status `200`.
- `SendStatus()`: schickt nur einen Statuscode ohne Inhalt (`-1` heißt: kein Body).

### 4.4 `src/SensorMonitor.java`: Änderungen erkennen (Paket 4)

- `PATHS`: die fünf HMI-Pfade, in derselben Reihenfolge wie die Werte aus `ReadAllSensors()`.
- `lastValues`: die Werte der letzten Runde. Am Anfang `null` (= noch nichts), deshalb werden
  beim Start alle fünf Werte einmal geschickt.
- `Run()`: endlose Schleife: `CheckOnce()`, 100 ms warten, wieder von vorn. Fehler beim Lesen
  werden nur ausgegeben, die Schleife läuft weiter.
- `CheckOnce()`: alle fünf Werte lesen, jeden mit dem alten vergleichen. Ist er anders, wird er
  mit `hmi.SendValue()` an die HMI geschickt. Danach werden die neuen Werte die alten.

### 4.5 `src/HmiClient.java`: Meldungen an die HMI (Paket 4)

- `host`: der HMI-Rechner, kommt aus dem Startargument.
- `SendValue(pfad, wert)`:
  1. Adresse bauen, z. B. `http://localhost:8081/door/is_opened`.
  2. Mit `HttpURLConnection` (gehört zu Java) einen `POST` vorbereiten, Inhalt
     `{"value": true}`.
  3. Höchstens 1 Sekunde warten (`TIMEOUT_MS`).
  4. Antwort-Status ausgeben (die HMI antwortet `204`).
  5. Klappt es nicht, gibt der `catch`-Block nur eine Meldung aus. Kein zweiter Versuch, das
     Programm läuft weiter.

### 4.6 `tests/FakeHmi.java`: die Test-HMI

Gehört nicht zum Control-Programm. Ein kleiner Server auf Port 8081, der jede Meldung ausgibt und
`204` antwortet, so wie die echte HMI. Damit lässt sich Paket 4 ohne die HMI von Elias testen.

## 5. Ein Befehl auf seinem Weg

So läuft „Tür öffnen“ durch das Programm:

1. Die HMI schickt `POST /door/open` an Port 8080.
2. `HttpApi.handle()` sieht `POST` → `HandlePost()` sieht `/door/open` → `HandleDoorCommand()`.
3. `controller.IsMotorError()` → Paket 1 → `ReadInput(84)` → Modbus → SPS. Kein Fehler.
4. `StartMovement("open")` startet einen neuen Thread. Die HMI bekommt sofort `202`.
5. Im neuen Thread läuft `OpenDoors()`: anderer Motor aus, `SetOpenMotor(true)` → Coil 13.
6. Alle 100 ms `IsDoorOpened()` → Eingang 80.
7. Gleichzeitig liest `SensorMonitor` alle 100 ms die Sensoren. Sobald „Tür zu“ `false` wird,
   schickt `HmiClient` `POST /door/is_closed {"value": false}` an die HMI.
8. Die Tür ist offen: `OpenDoors()` schaltet den Motor aus, der Thread endet.
9. `SensorMonitor` bemerkt „Tür offen“ = `true` und meldet es der HMI. Die HMI zeigt die Tür
   als offen an.

## 6. Java-Begriffe kurz erklärt

| Begriff | Bedeutung |
| --- | --- |
| `class`, `new` | Eine Klasse ist der Bauplan, `new` baut daraus ein Objekt. |
| Feld | Variable, die zum Objekt gehört, z. B. `host`. |
| Methode | Ein benannter Ablauf, z. B. `OpenDoors()`. |
| `static final` | Fester Wert, gehört zur Klasse, nicht zu einem Objekt. |
| `boolean`, `boolean[]` | Wahr/falsch; mit `[]` eine Liste davon (Array). |
| `throws` | Die Methode kann diesen Fehler an den Aufrufer weitergeben. |
| `try` / `catch` | Fehler auffangen und selbst behandeln, statt das Programm abbrechen zu lassen. |
| `synchronized` | Immer nur ein Thread gleichzeitig darf hinein. |
| `volatile` | Eine Änderung an diesem Feld sehen alle Threads sofort. |
| `Thread`, `Runnable` | Ein zweiter, gleichzeitig laufender Ablauf; `run()` ist sein Inhalt. |
| `implements` | Die Klasse erfüllt eine vorgegebene Schnittstelle (z. B. `HttpHandler`). |
| `.equals()` | Vergleicht Texte (`String`) auf gleichen Inhalt. `==` würde das nicht zuverlässig tun. |

## 7. Fragen, die bei der Abgabe kommen können

**Warum Threads?** Damit die HMI sofort eine Antwort bekommt und nicht warten muss, bis die Tür
gefahren ist. Und damit die Sensoren weiter gelesen werden, während die Tür fährt.

**Warum `synchronized`?** Alle Threads teilen sich eine Modbus-Verbindung. Ohne `synchronized`
könnten zwei Threads gleichzeitig senden und die Antworten vertauschen.

**Was passiert bei einem Motorfehler?** Eine laufende Bewegung stoppt, neue Tür-Befehle bekommen
`409`. Nur ein Reset hebt den Fehler auf.

**Was passiert, wenn die HMI nicht erreichbar ist?** Die Meldung wird ausgegeben und verworfen.
Die Steuerung läuft weiter, die nächste Änderung wird normal geschickt.

**Warum 100 ms?** So steht es im Aufgabenblatt („refresh rate of approx. 100 ms“).

**Push oder Polling?** Push: Die Steuerung meldet Änderungen von sich aus an die HMI. Die HMI
kann zusätzlich per `GET` abfragen, z. B. beim Start.

**Basisschicht und Anwendungsschicht?** Die Basisschicht in `API.md` beschreibt allgemeine
Regeln (HTTP, JSON `{"value": …}`, Statuscodes) ohne jeden Bezug zum Aufzug. Die
Anwendungsschicht nennt die Aufzugs-Pfade wie `/door/open`. So könnte man die Basisschicht für
ein anderes Gerät wiederverwenden.

**Was macht EasyModbus?** Die Bibliothek setzt das Modbus/TCP-Protokoll um. Wir rufen nur
`Connect`, `ReadDiscreteInputs` und `WriteSingleCoil` auf.

## 8. Bauen, Starten, JAR (Windows)

Bauen und starten (im Ordner `schein`):

```
mkdir build\classes
javac --release 8 -cp lib\EasyModbusJava.jar -d build\classes src\*.java
java -cp "build\classes;lib\EasyModbusJava.jar" main server
```

**JAR bauen** (für den Laborrechner ea-pc165, die erlaubte Alternative zum Raspberry Pi):

```
mkdir build\deploy\lib
copy lib\EasyModbusJava.jar build\deploy\lib\
jar cfm build\deploy\aufzug.jar manifest.txt -C build\classes .
java -jar build\deploy\aufzug.jar status
```

- `manifest.txt` sagt Java, welche Klasse startet (`main`) und wo die Modbus-Bibliothek liegt
  (`lib/EasyModbusJava.jar`, neben dem JAR).
- Auf einen anderen Rechner kopiert man deshalb den **ganzen Ordner** `build\deploy` (das JAR
  und den Ordner `lib`).
- Dort starten: `java -jar aufzug.jar server <HMI-Rechner>`. Auf dem Laborrechner braucht es
  kein VPN, er ist im Labornetz.
- Noch offen: wie man auf ea-pc165 kommt (vermutlich per SSH über VPN) und welche Java-Version
  dort läuft. Java 8 oder neuer reicht.
