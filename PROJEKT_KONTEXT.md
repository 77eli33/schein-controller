# Projektkontext: Aufzugssteuerung – Control-Programm

Stand: 2026-12-04 · Gruppe E · Kurs System Architecture (Prof. Krupp, HTWG Konstanz)
Abgabe: **Dienstag, 08.12.2026, 23:00 Uhr**

Dieses Dokument fasst zusammen, was geplant und beschlossen wurde. Es ergänzt die Dateien von
Elias im Repo:

- `AGENTS.md`: Regeln für den Code (einfaches Java 8, Modbus, Logik und HTTP getrennt halten)
- `ROADMAP.md`: der Arbeitsplan in vier Paketen. **Er ersetzt unseren alten Fahrplan.**
- `README.md`: Überblick über das Projekt

**Arbeitsweise seit 04.12.:** Claude schreibt den Code Paket für Paket nach `ROADMAP.md`.
Khaled und Ahmad prüfen ihn, testen ihn an der Simulation und müssen ihn erklären können.

---

## 1. Die Aufgabe in Kürze

Einführungsaufgabe (unbenotet, aber Pflicht vor dem Abschlussprojekt). Aufgabenblatt:
`docs/SysArch_IntroductoryAssignment_20261110eng.pdf`. Fristen stehen auf Moodle.

Ein Mensch soll eine simulierte Aufzugstür über eine Bedienoberfläche öffnen und schließen:

```
HMI (Rust)  ──Befehle per HTTP──▶  Control-Programm (Java)  ──Modbus/TCP──▶  SPS-Simulation
            ◀──Änderungen per HTTP──                          ◀─────────────  (ea-pc111, gegeben)
HMI-Team                             Control-Team (wir)
```

- Das Control-Programm kann per Java und Modbus/TCP die **Tür öffnen, schließen und die Simulation
  zurücksetzen**.
- Es hat eine **API**, über die die HMI Befehle schickt und den Türzustand bekommt.
- HMI und Control-Programm müssen auf **zwei verschiedenen Rechnern** laufen können.
- Die API wird in zwei Schichten beschrieben: **Basisschicht** ohne Bezug zum Aufzug und
  **Anwendungsschicht** mit den Aufzugsfunktionen.
- Zielplattform: **JamaicaVM-Binary auf dem Raspberry Pi der Gruppe** (Raum A231, über ea-pc165)
  oder alternativ ein **Java-1.8-JAR auf ea-pc165**. Wer auf Laborrechnern bauen will, muss das
  vorher dem Labor melden.
- Zugriff auf die SPS nur **aus dem Labor oder über das HTWG-VPN**. Abfragetakt ca. 100 ms.

## 2. Team und Repos

| Wer | Teil |
| --- | --- |
| Khaled und Ahmad (Control-Team) | Java-Control-Programm: Modbus, Türlogik, HTTP-Server, HTTP-Client |
| Elias und Joshua (HMI-Team) | HMI in Rust |

Die Verantwortung für das Control-Programm liegt bei Khaled und Ahmad. Elias hat beim Einstieg
geholfen (Repo, ROADMAP, AGENTS, API.md, Mock). Abstimmen müssen wir uns mit dem HMI-Team nur bei
dem, was die HMI betrifft: das Verhalten an der Schnittstelle.

- Gemeinsamer Stand des Control-Programms: https://github.com/77eli33/schein-controller (Repo von
  Elias). Khaled arbeitet auf seinem Laptop mit einer Kopie davon und lädt den Stand hoch, sobald
  er Schreibrechte hat (am 04.12. angefragt).
- HMI: https://github.com/77eli33/schein-hmi
- Elias hat außerdem einen Python-Mock des Control-Programms und die `API.md` geschrieben (siehe
  Abschnitt 6). Die `API.md` liegt seit 04.12. mit zwei Änderungen auch in diesem Repo.

## 3. Bauen und Starten

**Windows (Khaleds Laptop, cmd, im Ordner `schein`).** Es gibt dort kein `make`:

```
mkdir build\classes
javac --release 8 -cp lib\EasyModbusJava.jar -d build\classes src\*.java
java -cp "build\classes;lib\EasyModbusJava.jar" main status
```

Unter Windows trennt `;` die Einträge im Klassenpfad, die Anführungszeichen sind nötig. Die drei
Warnungen „Quellwert 8 ist veraltet“ sind normal.

**Linux und macOS:** `make build`, dann `make run status`. Weitere Wörter nach `make run` werden
als Argumente an das Programm weitergegeben.

**Befehle zum Testen ohne HMI** (das Argument nach `main`):

| Befehl | Wirkung |
| --- | --- |
| `server [hmi-rechner]` | Normalbetrieb: HTTP-Server auf Port 8080 (Paket 3) und Meldungen an die HMI auf `hmi-rechner`:8081 (Paket 4), Standard `localhost`. Läuft, bis man Strg+C drückt |
| `status` (auch ohne Argument) | Gibt die fünf Sensorwerte aus |
| `open` | Öffnet die Tür bis zur Endlage |
| `close` | Schließt die Tür bis zur Endlage |
| `reset` | Schaltet beide Motoren aus und setzt die Simulation zurück |

Kompiliert wird mit `--release 8`, also nur Sprachmittel und APIs von Java 8. Auf dem Laptop ist
Java 21 (Temurin) installiert.

**JAR für den Laborrechner ea-pc165** (erlaubte Alternative zum Raspberry Pi): Befehle in
`CODE_ERKLAERT.md`, Abschnitt 8, unter Linux/Mac `make jar`. Ergebnis ist der Ordner
`build/deploy` mit `aufzug.jar` und `lib/`. Diesen ganzen Ordner auf den Zielrechner kopieren und
dort `java -jar aufzug.jar server <HMI-Rechner>` starten. Wie man auf ea-pc165 kommt, ist noch
offen.

**Code verstehen:** `CODE_ERKLAERT.md` führt durch alle Dateien.

## 4. Verbindung und Modbus-Zuordnung (Gruppe E)

- Host `ea-pc111.ei.htwg-konstanz.de`, **Port 506**, Unit ID **1** (EasyModbus-Standard, im Code
  nicht gesetzt)
- Web-Visualisierung: `http://ea-pc111.ei.htwg-konstanz.de:8080/aufzugesimu.htm` (Simulation)
  und `…/aufzugectrl.htm` (Control)
- Adressen sind nullbasierte Offsets. Für Bits gilt: Offset = Byte × 8 + Bit (z. B. `%IX10.1` → 81).

| Signal | SPS-Adresse | Modbus-Bereich | Offset | Bedeutung | Status |
| --- | --- | --- | --- | --- | --- |
| POreset | %QX0.0 | Coil | 0 | Simulation zurücksetzen, Fehler quittieren | getestet |
| POdclose | %QX1.4 | Coil | 12 | Türmotor schließen | getestet 04.12. |
| POdopen | %QX1.5 | Coil | 13 | Türmotor öffnen | getestet |
| PIs_dopened | %IX10.0 | Discrete Input | 80 | Tür ganz offen | getestet |
| PIs_dclosed | %IX10.1 | Discrete Input | 81 | Tür ganz geschlossen | getestet 04.12. |
| PIm_ready | %IX10.2 | Discrete Input | 82 | Motor bereit | gelesen 04.12.: `true` bei geschlossener, `false` bei offener Tür |
| PIm_on | %IX10.3 | Discrete Input | 83 | Motor läuft | blieb beim Öffnen und Schließen `false`; gehört vermutlich zum Fahrmotor des Aufzugs, nicht zum Türmotor |
| PIm_error | %IX10.4 | Discrete Input | 84 | Motorfehler, nur mit POreset zu beheben | lesbar, noch nie `true` gesehen |
| PIcycles | %ID1 | Discrete Inputs (vermutlich) | 32–63 | SPS-Zyklen seit Start | ungeprüft, wird nicht gebraucht |
| PIaufzugID | %IW4 | Input Register | 4 | Instanz-ID (1 bis 4) | ungeprüft, wird nicht gebraucht |

Details: `notes/notes`, `notes/modbus-addresses.txt`.

EasyModbus (`lib/EasyModbusJava.jar`, Klasse `de.re.easymodbus.modbusclient.ModbusClient`): Die
Methodennamen beginnen mit Großbuchstaben, z. B. `Connect()`, `ReadDiscreteInputs(start, anzahl)`
(liefert `boolean[]`), `WriteSingleCoil(adresse, wert)`, `Disconnect()`. Sie werfen
`ModbusException` und `IOException`.

## 5. Türlogik (Paket 2, umgesetzt)

So arbeiten `OpenDoors()` und `CloseDoors()` in `src/ElevatorController.java`:

1. Bei Motorfehler nichts tun. Ist die Tür schon in der Zielstellung, auch nichts tun.
2. Den anderen Motor ausschalten, damit nie beide gleichzeitig laufen.
3. Den eigenen Motor einschalten und alle 100 ms den Zielsensor lesen.
4. Kommt ein Motorfehler, den Motor sofort ausschalten und aufhören.
5. Ist die Endlage erreicht, den Motor ausschalten.

`ResetSimulation()` schaltet zuerst beide Motoren aus und setzt dann Coil 0 für 200 ms auf `true`.

An der Simulation beobachtet (04.12.): Der Motorbefehl wird bis zur Endlage gehalten, das
funktioniert. Nach einem Reset ist die Tür geschlossen.

Noch offen: Was löst `PIm_error` aus? Die Fehlerbehandlung ist geschrieben, aber ungetestet.

Erreicht die Tür ihr Ziel nie (z. B. Reset im Browser während der Fahrt), wartet die Schleife,
bis ein Reset über HTTP kommt: `POST /reset` setzt `stopRequested`, die Schleife hört auf, danach
folgt der eigentliche Reset. Bei den Testbefehlen (`main open`) gibt es diesen Abbruch nicht, dort
hilft Strg+C.

## 6. API

Maßgeblich ist die `API.md` im Repo. Sie stammt von Elias und hat zwei Änderungen (04.12.):

- Basisschicht: `409` heißt jetzt „Befehl im aktuellen Zustand nicht ausführbar“. Der Motorfehler
  steht erst in der Anwendungsschicht, weil die Basisschicht laut Aufgabe nichts vom Aufzug
  wissen darf.
- Abschnitt 3: statt „offene Punkte“ steht dort, wie sich das Control-Programm verhält (wie im
  Mock, siehe unten).

Kurzfassung:

- **Basisschicht:** HTTP über TCP, beide Seiten sind Server und Client. Server lauschen auf
  `0.0.0.0`, Control-Programm auf Port **8080**, HMI auf Port **8081**. Die Adresse der Gegenseite
  ist einstellbar, Standard `localhost`. Daten als JSON `{"value": true}` mit
  `Content-Type: application/json`. Statuscodes: `200` Daten, `202` Befehl angenommen, `204`
  Meldung empfangen, `409` Befehl abgelehnt.
- **Befehle (HMI → Control):** `POST /door/open`, `POST /door/close`, `POST /reset`, ohne Body.
  Antwort `202`, bei Motorfehler `409`. `202` heißt nur „angenommen“, nicht „fertig“.
- **Meldungen (Control → HMI):** `POST` an `/door/is_opened`, `/door/is_closed`,
  `/motor/is_ready`, `/motor/is_on`, `/motor/has_error` mit `{"value": …}`, immer wenn sich der
  Wert ändert. Die HMI antwortet `204`.
- **Abfrage (HMI → Control):** dieselben fünf Pfade per `GET`, Antwort `200` mit
  `{"value": …}`. Die HMI nutzt das beim Start.

**Entscheidung:** Push wie in `API.md`, Polling durch die HMI nur als Notlösung.

So verhält sich Elias' Mock bei den offenen Punkten der `API.md`. Wir machen es genauso:

- `POST /reset` antwortet immer `202`, auch bei Motorfehler.
- Kommt ein Befehl während einer Fahrt oder in der Zielstellung: `202`, aber keine neue Bewegung.
- Jede Änderung wird einmal gemeldet, in der Reihenfolge der Änderungen. Kein erneutes Senden;
  ein Fehler wird nur ausgegeben, das Programm läuft weiter.

Hinweis zur Abgabe: In der `API.md` steht „409 … motor error“ in der Basisschicht. Laut Aufgabe
darf die Basisschicht nichts vom Aufzug wissen. Besser dort: „409 = Befehl im aktuellen Zustand
nicht ausführbar“ und den Motorfehler erst in der Anwendungsschicht nennen.

**Test-HMI:** `tests/FakeHmi.java` ersetzt beim Testen die echte HMI. Sie lauscht auf Port 8081,
gibt jede Meldung aus und antwortet `204`. Sie gehört nicht zum Control-Programm. Bauen und starten
(Windows):

```
mkdir build\test
javac --release 8 -d build\test tests\FakeHmi.java
java -cp build\test FakeHmi
```

Beispiele zum Testen ohne HMI (Programm mit `main server` gestartet, zweites cmd-Fenster; `curl`
ist in Windows 10 und 11 eingebaut, `-i` zeigt den Statuscode):

```
curl -i http://localhost:8080/door/is_opened
curl -i -X POST http://localhost:8080/door/open
curl -i -X POST http://localhost:8080/reset
```

## 7. Technische Hinweise und Risiken

- **HTTP ohne Framework:** Server mit `com.sun.net.httpserver.HttpServer`, Client mit
  `java.net.HttpURLConnection`. Beides gibt es in Java 8 und kompiliert mit `--release 8`
  (geprüft). JSON wird von Hand als String gebaut, das Control-Programm muss kein JSON lesen.
- **Nebenläufigkeit:** Ab Paket 3 laufen HTTP-Anfragen, Türbewegung und die Abfrage-Schleife
  gleichzeitig. Alle teilen sich eine Modbus-Verbindung, deshalb muss der Zugriff darauf
  synchronisiert werden.
- **Risiko JamaicaVM:** Ungeprüft, ob JamaicaVM auf dem Pi `com.sun.net.httpserver` enthält.
  Ausweichen: JAR auf ea-pc165.
- **Netzwerk:** Das Control-Programm ruft die HMI aktiv an, muss den HMI-Rechner also erreichen.
  Zu Hause über VPN laufen beide Programme am besten auf einem Rechner (`localhost`).

## 8. Stand des Repos (04.12.)

- `src/ElevatorController.java`
  - Paket 1: eine Methode pro Signal: `IsDoorOpened`, `IsDoorClosed`, `IsMotorReady`,
    `IsMotorOn`, `IsMotorError`, `SetOpenMotor`, `SetCloseMotor`, `SetReset`. Nur diese
    benutzen den `ModbusClient` direkt.
  - Paket 2: `OpenDoors`, `CloseDoors`, `ResetSimulation` (siehe Abschnitt 5).
- `src/HttpApi.java` (Paket 3): HTTP-Server auf Port 8080 nach `API.md`. Nimmt Anfragen an und
  ruft nur Methoden von `ElevatorController` auf. Türbewegungen laufen in einem eigenen Thread,
  damit die Antwort `202` sofort kommt. Ein Befehl während einer Fahrt wird angenommen, aber
  ignoriert. `POST /reset` bricht eine laufende Fahrt ab.
- `src/HmiClient.java` (Paket 4): schickt einen Wert per `POST` mit `{"value": …}` an die HMI
  (Port 8081). Wartet höchstens 1 s. Ein Fehler wird nur ausgegeben, kein erneutes Senden.
- `src/SensorMonitor.java` (Paket 4): liest alle 100 ms die fünf Sensoren mit einer
  Modbus-Anfrage und schickt jeden geänderten Wert an die HMI. Beim Start einmal alle fünf.
- `src/main.java` (Klasse `main`): verbindet sich. Mit `server [hmi-rechner]` startet es den
  HTTP-Server und die Meldungen an die HMI, sonst führt es einen Testbefehl aus und gibt danach die
  fünf Sensorwerte aus.
- `tests/FakeHmi.java`: Test-HMI, siehe Abschnitt 6.
- `API.md`: die Schnittstelle in Basis- und Anwendungsschicht (siehe Abschnitt 6).
- Getestet am 04.12. über VPN an der echten Simulation: alle vier Pakete, mit curl und der
  Test-HMI. Noch nicht getestet: mit der echten HMI, und das Anhalten bei Motorfehler.
- Weitere Dateien: `AGENTS.md`, `ROADMAP.md`, `README.md`, `Makefile`, `.gitignore`, `.vscode/`,
  `docs/`, `lib/`, `notes/`, dieses Dokument.

## 9. Wie es weitergeht

Arbeitsplan: `ROADMAP.md`. Alle vier Pakete sind fertig und an der echten SPS getestet. Es fehlt:

- Stand auf GitHub hochladen (sobald Khaled Schreibrechte hat)
- Ahmad und Khaled gehen den ganzen Code durch und können ihn erklären
- Test mit der echten HMI, vorher auf einem Rechner (`localhost`), am Dienstag auf zwei Rechnern
- JAR für ea-pc165 bauen, falls das die Zielplattform ist

Zeitplan: Sa 05.12. Ahmad sieht den Code durch, Mo 07.12. JAR und letzter Test, Di 08.12.
gemeinsamer Test an der HTWG und Abgabe bis 23 Uhr.

## 10. Offene Fragen

- Abgabe: laut Khaled nur der Code (04.12.). `API.md` liegt dabei, weil die Aufgabe die
  API-Beschreibung verlangt.
- Zielplattform: Pi mit JamaicaVM oder JAR auf ea-pc165?
- Schreibrechte auf GitHub: am 04.12. bei Elias angefragt.
- Sind in der HMI alle fünf `POST`-Pfade umgesetzt?
- Auf welchem Rechner läuft die HMI am Dienstag, mit welchen IP-Adressen?
- Was löst `PIm_error` aus?
