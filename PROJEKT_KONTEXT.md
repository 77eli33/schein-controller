# Projektkontext: Aufzugssteuerung – Control-Programm

Stand: 2026-12-02 · Gruppe E · Kurs System Architecture (Prof. Krupp, HTWG Konstanz)

Dieses Dokument fasst zusammen, was bisher geplant und beschlossen wurde. Es ergänzt `AGENTS.md`.
**Die Regeln in `AGENTS.md` haben Vorrang:** Das ist ein Lernprojekt, der Nutzer schreibt den
Java-Code selbst, der Assistent erklärt, begleitet und reviewt in kleinen Schritten.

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

Anforderungen aus dem Aufgabenblatt:

- Das Control-Programm kann per Java und Modbus/TCP die **Tür öffnen, schließen und die Simulation zurücksetzen**.
- Es hat eine **API**, über die die HMI Befehle schickt und den Türzustand bekommt.
- HMI und Control-Programm müssen auf **zwei verschiedenen Rechnern** laufen können.
- Die API wird in mindestens **zwei Schichten** beschrieben: eine **Basisschicht** ohne jeden Bezug
  zum Aufzug (wiederverwendbar) und eine **Anwendungsschicht** mit den Aufzugsfunktionen.
- Zielplattform des Control-Programms: **JamaicaVM-Binary auf dem Raspberry Pi der Gruppe** (Raum
  A231, erreichbar über ea-pc165) oder alternativ ein **Java-1.8-JAR auf ea-pc165**.
- Zugriff auf die SPS nur **aus dem Labor oder über das HTWG-VPN**. Abfragetakt ca. 100 ms reicht.

## 2. Team

| Wer | Teil | Wo |
| --- | --- | --- |
| Control-Team: der Nutzer und Ahmad | Java-Control-Programm: Modbus-Anbindung, Türlogik, HTTP-Server und HTTP-Client | dieses Repo |
| HMI-Team: Elias und Joshua | HMI als Rust-Programm (axum als HTTP-Server, reqwest als HTTP-Client) | https://github.com/77eli33/schein-hmi |

Die HMI ist **nicht** Teil dieses Repos und wird hier nicht bearbeitet. Wir stimmen nur die
Schnittstelle (Abschnitt 6) mit dem HMI-Team ab. Die Programmiersprache der HMI ist laut Aufgabe
frei, da beide Seiten über HTTP reden.

## 3. Arbeitsweise

- `AGENTS.md` lesen und befolgen: kleine Schritte, Nutzer schreibt den Code, keine Frameworks,
  keine Lambdas, Streams oder Nebenläufigkeit ohne ausdrückliche Entscheidung des Nutzers, keine
  automatisch hinzugefügte Fehlerbehandlung. Java-Syntax und Bibliotheksaufrufe beim ersten
  Auftreten erklären.
- Der Nutzer hat **nicht immer Zugang** zur SPS (nur Labor oder VPN). Schritte, die die SPS brauchen,
  sollten gebündelt werden. Der HTTP-Teil (Abschnitt 9, Phase B) lässt sich auch ohne SPS bauen.
- Bauen und Starten über das `Makefile`: `make build`, `make run`. Weitere Wörter nach `make run`
  werden als Programmargumente weitergegeben. Kompiliert wird mit `--release 8`, also nur
  Sprachmittel und APIs von Java 8.

## 4. Verbindung und Modbus-Zuordnung (Gruppe E)

- Host `ea-pc111.ei.htwg-konstanz.de`, **Port 506**
- Web-Visualisierung: `http://ea-pc111.ei.htwg-konstanz.de:8080/aufzugesimu.htm` (Simulation)
  und `…/aufzugectrl.htm` (Control)
- Unit ID: **1**. Der Code setzt keine Unit ID, deshalb nimmt EasyModbus seinen Standardwert 1
  (mit `javap` geprüft). Damit funktioniert das Öffnen.
- Adressen sind nullbasierte Offsets. Für Bits gilt: Offset = Byte × 8 + Bit (z. B. `%IX10.1` → 81).

| Signal | SPS-Adresse | Modbus-Bereich | Offset | Bedeutung | Status |
| --- | --- | --- | --- | --- | --- |
| POreset | %QX0.0 | Coil (schreiben) | 0 | Simulation zurücksetzen, Fehler quittieren | **getestet**, Reset per Java erfolgreich |
| POdclose | %QX1.4 | Coil (schreiben) | 12 | Türmotor schließen | abgeleitet, noch nicht getestet |
| POdopen | %QX1.5 | Coil (schreiben) | 13 | Türmotor öffnen | laut letztem Commit funktioniert Öffnen; im Code bestätigen |
| PIs_dopened | %IX10.0 | Discrete Input (lesen) | 80 | Tür ganz offen | vom Nutzer identifiziert |
| PIs_dclosed | %IX10.1 | Discrete Input (lesen) | 81 | Tür ganz geschlossen | vom Nutzer identifiziert |
| PIm_ready | %IX10.2 | Discrete Input (lesen) | 82 | Motor bereit | abgeleitet |
| PIm_on | %IX10.3 | Discrete Input (lesen) | 83 | Motor läuft | abgeleitet |
| PIm_error | %IX10.4 | Discrete Input (lesen) | 84 | Motorfehler, nur mit POreset zu beheben | abgeleitet |
| PIcycles | %ID1 | Discrete Inputs (vermutlich) | 32–63 | SPS-Zyklen seit Start (32 Bit) | Zählermuster beobachtet, Grenzen und Bitreihenfolge ungeprüft |
| PIaufzugID | %IW4 | Input Register | 4 | Instanz-ID (1 bis 4) | ungeprüft |

Details und Beobachtungen: `notes/notes`, `notes/modbus-addresses.txt`.

### EasyModbus (`lib/EasyModbusJava.jar`)

Klasse `de.re.easymodbus.modbusclient.ModbusClient`. Die Methodennamen beginnen ungewöhnlich mit
Großbuchstaben. Relevante Methoden (geprüft mit `javap`):

| Methode | Zweck | Wirft (checked) |
| --- | --- | --- |
| `new ModbusClient(String host, int port)` | Client anlegen | – |
| `void Connect()` | Verbindung aufbauen | `UnknownHostException`, `IOException` |
| `void setUnitIdentifier(byte id)` | Unit ID setzen | – |
| `boolean[] ReadDiscreteInputs(int start, int anzahl)` | Eingänge lesen, z. B. `(80, 5)` | `ModbusException`, `UnknownHostException`, `SocketException`, `IOException` |
| `void WriteSingleCoil(int adresse, boolean wert)` | Ausgang setzen | wie oben |
| `int[] ReadInputRegisters(int start, int anzahl)` | Register lesen | wie oben |
| `boolean isConnected()` | Verbindung prüfen | – |
| `void Disconnect()` | Verbindung schließen | `IOException` |

## 5. Türverhalten und Steuerlogik

Vier Zustände im Normalbetrieb, dazu ein Fehlerzustand:

```
Geschlossen --OPEN--> Öffnet --Endlage--> Offen --CLOSE--> Schließt --Endlage--> Geschlossen
(PIs_dclosed=1)      (POdopen=1)      (PIs_dopened=1)     (POdclose=1)
Aus jedem Zustand: PIm_error=1 → Fehler. Nur POreset behebt ihn.
```

Geplante Regeln:

1. **Öffnen:** `POdopen = true`, `POdclose` bleibt `false`. Sobald `PIs_dopened = true`, wieder `POdopen = false`.
2. **Schließen:** genauso mit `POdclose` und `PIs_dclosed`.
3. **Nie beide Motorbefehle gleichzeitig auf `true`.**
4. **Reset:** `POreset` kurz `true`, dann `false`, danach beide Motorbefehle `false`.
5. **Weitergabe an die HMI:** Die fünf Eingänge (Tür offen, Tür zu, Motor bereit, Motor läuft,
   Motorfehler) werden einzeln weitergegeben. Die HMI leitet ihre Anzeige selbst daraus ab.

Noch an der echten Simulation zu klären:

- Muss der Motorbefehl bis zur Endlage anliegen, oder reicht ein Impuls?
- Was löst `PIm_error` genau aus?
- In welchem Zustand steht die Tür nach einem Reset?
- Was soll passieren, wenn während des Öffnens „Schließen“ kommt?

## 6. API: HTTP in beide Richtungen

**Beschlossen mit dem HMI-Team:** HTTP mit JSON. Zustandsänderungen schickt das Control-Programm
**von sich aus** an die HMI, indem es dort einen `POST` aufruft (Idee von Elias). Beide Programme
sind deshalb **gleichzeitig HTTP-Server und HTTP-Client**.

**Stand der Abstimmung:** Die Einzelheiten unten (Ports, `GET`-Pfade, Reset, Motor-Pfade,
Statuscodes) wurden dem HMI-Team am 2026-12-02 vorgeschlagen. Die Bestätigung steht noch aus.

### Basisschicht (allgemein, ohne Bezug zum Aufzug)

| Nr. | Regel |
| --- | --- |
| B1 | Transport: HTTP/1.1 über TCP. Jeder Teilnehmer ist Server (empfängt Anfragen) und Client (schickt Anfragen). |
| B2 | Jeder Server lauscht auf `0.0.0.0` (Anfragen von jedem Rechner). Die Adresse der Gegenseite ist **einstellbar** (Startargument), Standardwert `localhost` zum Testen auf einem Rechner. |
| B3 | Daten: JSON in UTF-8. Ein Wert wird immer als `{"value": <wert>}` übertragen. |
| B4 | **Wert lesen:** `GET /<pfad>` → `200` und `{"value": <wert>}` |
| B5 | **Änderung melden:** `POST /<pfad>` mit Body `{"value": <wert>}` → `204 No Content`. Wer einen Wert besitzt, meldet ihn der Gegenseite bei jeder Änderung. |
| B6 | **Aktion auslösen:** `POST /<pfad>` ohne Body → `202 Accepted` |
| B7 | **Fehler:** passender Statuscode, Body optional mit kurzem Erklärungstext: `400` ungültige Anfrage, `404` unbekannter Pfad, `405` falsche Methode, `409` Aktion im aktuellen Zustand nicht möglich, `500` interner Fehler, `503` Gerät nicht erreichbar |
| B8 | **Lebenszeichen:** `GET /health` → `200` (auf beiden Seiten) |

### Anwendungsschicht (Aufzug)

**Control-Programm (wir), Port 8080, bietet an:**

| Methode | Pfad | Bedeutung | Antwort |
| --- | --- | --- | --- |
| `GET` | `/door/is_opened` | Tür ganz offen (PIs_dopened) | `200` + `{"value": true/false}` |
| `GET` | `/door/is_closed` | Tür ganz geschlossen (PIs_dclosed) | `200` + `{"value": true/false}` |
| `GET` | `/motor/is_ready` | Motor bereit (PIm_ready) | `200` + `{"value": true/false}` |
| `GET` | `/motor/is_on` | Motor läuft (PIm_on) | `200` + `{"value": true/false}` |
| `GET` | `/motor/has_error` | Motorfehler (PIm_error) | `200` + `{"value": true/false}` |
| `POST` | `/door/open` | Tür öffnen | `202`, bei aktivem Motorfehler `409` |
| `POST` | `/door/close` | Tür schließen | `202`, bei aktivem Motorfehler `409` |
| `POST` | `/reset` | Simulation zurücksetzen, Fehler quittieren | `202` |
| `GET` | `/health` | Lebenszeichen | `200` |

Ist die SPS nicht erreichbar, antworten die Tür-, Motor- und Reset-Pfade mit `503`.

**HMI (Elias und Joshua), Port 8081, bietet an (wir rufen dort auf):**

| Methode | Pfad | Body | Antwort |
| --- | --- | --- | --- |
| `POST` | `/door/is_opened` | `{"value": true/false}` | `204` |
| `POST` | `/door/is_closed` | `{"value": true/false}` | `204` |
| `POST` | `/motor/is_ready` | `{"value": true/false}` | `204` |
| `POST` | `/motor/is_on` | `{"value": true/false}` | `204` |
| `POST` | `/motor/has_error` | `{"value": true/false}` | `204` |
| `GET` | `/health` | – | `200` |

Im HMI-Repo umgesetzt sind bisher (Commit `c885281`, 2026-12-01): `GET /health`,
`POST /door/is_closed`, `POST /door/is_opened`, dazu ein Client für `POST /door/open`. Den Rest
ergänzt das HMI-Team.

**Wann wir der HMI etwas schicken:** Beim Start einmal alle fünf Werte, danach nur noch bei einer
Änderung. Die Änderungen erkennt die Abfrage-Schleife (Abschnitt 9, A9).

Beispiele zum Testen ohne HMI:

```sh
curl http://localhost:8080/door/is_opened
curl -X POST http://localhost:8080/door/open
curl -X POST -H "Content-Type: application/json" -d '{"value": true}' http://localhost:8081/door/is_opened
```

## 7. Technische Hinweise und Risiken

- **HTTP-Server ohne Framework:** Java 8 bringt `com.sun.net.httpserver.HttpServer` mit. Das passt zur
  Regel „keine Frameworks“.
- **HTTP-Client ohne Framework:** `java.net.HttpURLConnection` aus der Java-8-Standardbibliothek reicht
  für einen `POST` mit `{"value": …}`.
- **Risiko JamaicaVM:** Ungeprüft ist, ob JamaicaVM auf dem Raspberry Pi `com.sun.net.httpserver`
  enthält. Das sollte **früh** mit einem Minimalprogramm getestet werden. Ausweichmöglichkeiten: das
  JAR auf ea-pc165 laufen lassen, oder einen kleinen eigenen HTTP-Server auf `java.net.ServerSocket`
  bauen.
- **Netzwerk:** Weil das Control-Programm die HMI aktiv anruft, muss es den HMI-Rechner erreichen
  können. Im Labornetz ist das kein Problem. Ein Laptop, der von zu Hause über VPN verbunden ist,
  ist vom Raspberry Pi im Labor vermutlich nicht erreichbar. Zum Testen zu Hause laufen beide
  Programme auf einem Rechner (`localhost`).
- **Nebenläufigkeit:** Der `HttpServer` beantwortet Anfragen in einem eigenen Thread, während die
  Modbus-Abfrage-Schleife im Hauptprogramm läuft. Beide greifen auf dieselbe Modbus-Verbindung bzw.
  denselben Zustand zu. Wenn es so weit ist, das dem Nutzer erklären und ihn entscheiden lassen
  (siehe `AGENTS.md`).
- **JSON in Java 8:** Es gibt keine eingebaute JSON-Bibliothek. `{"value": true}` lässt sich von Hand
  als String zusammensetzen. Das Control-Programm muss kein JSON einlesen, weil seine `POST`-Pfade
  keinen Body haben.
- **Verhalten, wenn die HMI nicht erreichbar ist:** noch offen. Laut `AGENTS.md` keine
  Fehlerbehandlung automatisch einbauen. Der Nutzer entscheidet.

## 8. Stand des Repos

Stand: 2026-12-02, nach dem gemeinsamen Durchgehen des Codes (A1).

Dateien: `AGENTS.md`, `CLAUDE.md`, `PROJEKT_KONTEXT.md`, `README.md`, `Makefile`, `.gitignore`,
`docs/SysArch_IntroductoryAssignment_20261110eng.pdf`, `lib/EasyModbusJava.jar`,
`notes/notes`, `notes/modbus-addresses.txt`, `src/ElevatorController.java`, `src/main.java`.

Was der Code in `src/` tut:

- `ElevatorController.java` legt einen `ModbusClient` für ea-pc111, Port 506 an (Unit ID nicht
  gesetzt, also 1).
  - `ConnectToElevator()` baut die Verbindung auf.
  - `ResetSimulation()` setzt Coil 0 für 200 ms auf `true`. Wird zurzeit nirgends aufgerufen.
  - `OpenDoors()` setzt Coil 13, liest Eingang 80 ohne Pause immer wieder, bis die Tür offen ist,
    und setzt Coil 13 dann wieder auf `false`.
- `main.java` (Klasse `main`, so ruft sie das `Makefile` auf) verbindet und öffnet die Tür. Danach
  endet das Programm.
- `make build` kompiliert ohne Fehler.

Teilweise vorhanden: A3 (Eingang 80 wird gelesen, aber nicht ausgegeben) und A6 (Öffnen bis zur
Endlage, aber ohne 100-ms-Takt).

Noch offene Abweichungen vom Plan:

- Die Schleife in `OpenDoors()` fragt ohne Pause ab (geplant: ca. 100 ms).
- `ResetSimulation()` setzt danach nicht beide Motorbefehle auf `false` (Regel 4 in Abschnitt 5).
- In `main.java` sind 6 der 8 Imports unbenutzt.

Letzter Commit vor dieser Aufräumrunde: „renamed elevator controller, working program to open door“.

## 9. Fahrplan in kleinen Schritten

Jeder Schritt ist klein genug, dass der Nutzer ihn selbst schreiben und verstehen kann.

**Phase A: Modbus und Türlogik (braucht Labor oder VPN)**

- [x] A1 Bestehenden Code in `src/` gemeinsam durchgehen: Was tun `main.java` und `ElevatorController.java`?
- [ ] A2 Tür schließen (Gegenstück zum Öffnen, Coil 12) und an der Visualisierung prüfen
- [ ] A3 Einen Eingang lesen (`PIs_dopened`, Offset 80) und ausgeben
- [ ] A4 Alle fünf Eingänge auf einmal lesen (`ReadDiscreteInputs(80, 5)`) und ausgeben
- [ ] A5 Abgeleitete Adressen (12, 82, 83, 84) bestätigen und `notes/` aktualisieren
- [ ] A6 Öffnen bis zur Endlage: Befehl setzen, alle 100 ms prüfen, bei Endlage Befehl zurücknehmen
- [ ] A7 Dasselbe für Schließen; sicherstellen, dass nie beide Befehle gleichzeitig `true` sind
- [ ] A8 Den letzten bekannten Stand der fünf Eingänge in Variablen speichern
- [ ] A9 Abfrage-Schleife, die bei jeder **Änderung** eines Eingangs etwas ausgibt (später: an die HMI meldet)

**Phase B: HTTP (geht auch ohne SPS, mit festen Beispielwerten)**

- [ ] B1 Minimaler `HttpServer` auf `0.0.0.0:8080` mit `GET /health`
- [ ] B2 `GET /door/is_opened` gibt einen festen Wert als `{"value": false}` zurück
- [ ] B3 Die übrigen vier `GET`-Pfade nach demselben Muster
- [ ] B4 `POST /door/open`, `/door/close`, `/reset`, zunächst nur mit Konsolenausgabe und `202`
- [ ] B5 Statuscodes `404` und `405` für unbekannte Pfade und falsche Methoden
- [ ] B6 HTTP-Client: einen `POST` mit `{"value": true}` an `http://localhost:8081/door/is_opened`
  schicken. Testen gegen Elias' HMI lokal (`cargo run` im HMI-Repo) oder ein einfaches Testwerkzeug.
- [ ] B7 HMI-Adresse und Port als Startargument übergeben (`make run <adresse> <port>`)

**Phase C: Zusammenführen und Ausliefern**

- [ ] C1 `GET`-Pfade lesen die echten Eingänge, `POST`-Pfade rufen die Türlogik auf
- [ ] C2 Beim Start alle fünf Werte an die HMI melden, danach jede Änderung aus A9
- [ ] C3 Früh prüfen: läuft `HttpServer` unter JamaicaVM auf dem Pi? Sonst JAR auf ea-pc165
- [ ] C4 Gemeinsamer Test mit der HMI im Labor, auf zwei verschiedenen Rechnern
- [ ] C5 API-Dokumentation (Basisschicht und Anwendungsschicht) für die Abgabe fertigstellen

## 10. Offene Punkte

- [ ] Bestätigung des HMI-Teams zu Ports, `GET`-Pfaden, Reset, Motor-Pfaden und Statuscodes
- [ ] Auf welchem Rechner läuft die HMI bei der Vorführung? Wie heißt der Raspberry Pi in A231 im Netz?
- [ ] Unterstützt JamaicaVM `com.sun.net.httpserver` und `java.net.HttpURLConnection`?
- [ ] Was tut das Control-Programm, wenn die HMI nicht erreichbar ist?
- [ ] Abgeleitete Modbus-Adressen bestätigen
- [ ] Türverhalten klären (Impuls oder Halten, Fehlerauslöser, Zustand nach Reset, widersprüchliche Befehle)
