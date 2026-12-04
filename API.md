# Elevator Control API

## 1. Basic Layer

Communication between the Control System and the HMI is based on HTTP over TCP/IP. Both systems act as HTTP servers and clients.

### Network Configuration

| Parameter | Control System | HMI |
|---|---|---|
| Bind address | `0.0.0.0` | `0.0.0.0` |
| Port | `8080` | `8081` |
| Default remote host | `localhost` | `localhost` |

The remote host must be configurable on both systems.

### Data Format

Messages containing data use JSON with the following HTTP header:

`Content-Type: application/json`

Boolean values are represented as:

```json
{"value": true}
```

### HTTP Status Codes

| Code | Meaning |
|---|---|
| 200 OK | Requested data returned |
| 202 Accepted | Command accepted for execution |
| 204 No Content | Feedback successfully received |
| 409 Conflict | Command cannot be executed in the current state |

Command acceptance does not indicate successful completion of the requested operation.

## 2. Application Layer

### Commands (HMI → Control)

The Control System exposes the following endpoints:

| Method | Path | Description |
|---|---|---|
| POST | `/door/open` | Open the door |
| POST | `/door/close` | Close the door |
| POST | `/reset` | Reset the simulation |

Requests have no body.

Responses: `202 Accepted`, or `409 Conflict` while a motor error is present.

### Sensor Feedback (Control → HMI)

The HMI exposes the following endpoints:

| Method | Path | Description |
|---|---|---|
| POST | `/door/is_opened` | Door fully opened |
| POST | `/door/is_closed` | Door fully closed |
| POST | `/motor/is_ready` | Motor ready |
| POST | `/motor/is_on` | Motor running |
| POST | `/motor/has_error` | Motor error present |

All requests contain a boolean JSON payload:

```json
{"value": false}
```

The Control System sends feedback whenever the corresponding signal changes.

The HMI responds with `204 No Content`.

### State Retrieval (HMI → Control)

The Control System exposes the same five sensor paths via GET.

Requests have no body. Responses contain the current boolean sensor value as JSON.

Example:

```http
GET /door/is_opened HTTP/1.1
Host: localhost:8080
```

```http
HTTP/1.1 200 OK
Content-Type: application/json
Content-Length: 15

{"value": true}
```

The HMI uses these endpoints to retrieve the initial system state at startup.

## 3. Behaviour of the Control System

The following points were open in the first version of this document. The Control System implements them like the HMI developers' mock:

- `POST /reset` is always accepted with `202 Accepted`, also during a motor error. A running door movement is stopped before the reset.
- A door command received during a door movement, or when the door is already in the requested position, is answered with `202 Accepted` but does not start a new movement.
- Each sensor change is sent once, in the order of the changes. Failed feedback is not repeated; the Control System keeps running.
- At start, the Control System sends all five sensor values once.
- Connection monitoring and reconnection are not implemented.
