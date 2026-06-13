# AsyncSim — The WireMock for asynchronous integrations

Created by Akash Kanakari

AsyncSim is a configurable asynchronous integration simulator for vendor-style systems. It lets a development team replace an external sandbox with a local Spring Boot service that returns a synchronous response and then emits delayed callbacks or WebSocket/WAMP events.

The project is inspired by warehouse and fleet-controller integrations where a WES calls an AGV or Auto Connector API, then receives mission lifecycle events asynchronously.

## Why It Matters

Many vendor integrations are hard to test because the real sandbox may be unavailable, shared, slow, or unable to reproduce failure scenarios. AsyncSim lets developers and QA define vendor behavior as templates and run those flows locally.

Example flow:

```text
Client app -> POST /v2/mission/createMission
AsyncSim   -> 202 Accepted
AsyncSim   -> after 2s publish MISSION_ACCEPTED
AsyncSim   -> after 5s publish MISSION_STARTED
AsyncSim   -> after 10s publish MISSION_COMPLETED
```

## Tech Stack

- Backend: Spring Boot 3, Java 17, Spring Web, Spring Data JPA, WebClient, WebSocket/STOMP
- Database: PostgreSQL, Flyway
- Async execution: `ScheduledExecutorService`
- Payload extraction: Jayway JsonPath
- Frontend: React, Vite, Axios, STOMP.js
- Local tooling: Docker Compose for PostgreSQL

## Current Features

- Template CRUD API and React template builder
- Vendor-style trigger paths such as `/v2/mission/createMission`
- Configurable trigger HTTP method: `GET`, `POST`, `PUT`, `PATCH`, `DELETE`
- Configurable immediate response status/body
- Variable extraction from request body, query params, and named path variables
- Typed variable validation: `ANY`, `STRING`, `NUMBER`, `BOOLEAN`, `UUID`
- Optional variable mappings for fields that may be absent
- Auto-map body mode to turn top-level request body fields into variables
- Dynamic generated tokens: `{{$randomUUID}}`, `{{$timestamp}}`, `{{$isoDate}}`, `{{$randomInt}}`
- Sequential delayed callback/event blocks
- HTTP webhook delivery
- STOMP WebSocket delivery
- Basic WAMP v2 pub/sub delivery for no-auth Autobahn-style clients
- Failure injection: delay, duplicate, drop, invalid payload
- Request assertions before execution
- RPC discriminator support for shared trigger paths
- Dependent templates that can reuse prior run variables and cancel pending callbacks
- Run monitor with execution logs and cancellation

## Project Structure

```text
backend/   Spring Boot application
frontend/  React + Vite UI
tools/     Small local utilities, including callback receiver
docs/      Original planning documents
markdowns/ Markdown exports of planning docs
```

## Run Locally

Start PostgreSQL:

```powershell
docker compose up -d
```

Run the backend:

```powershell
cd backend
mvn spring-boot:run
```

Run the frontend:

```powershell
cd frontend
npm install
npm run dev
```

Frontend: `http://localhost:5173`

Backend: `http://localhost:8080`

STOMP endpoint: `ws://localhost:8080/ws`

WAMP endpoint: `ws://localhost:8080/api/fleet/wamp/`

## Template Example

Create a template:

```text
Name: create-mission
Trigger Method: POST
Trigger Path: /v2/mission/createMission
Delivery Mode: WAMP
WAMP Realm: default
WAMP Topic: v2.missions
```

Variable mappings:

```text
missionId   -> Body JsonPath $.missionId
source      -> Body JsonPath $.source
destination -> Body JsonPath $.destination
```

Immediate response:

```json
{
  "missionId": "{{missionId}}",
  "accepted": true,
  "correlationId": "{{$randomUUID}}"
}
```

Callback/event blocks:

```json
{ "missionId": "{{missionId}}", "status": "MISSION_ACCEPTED" }
```

```json
{ "missionId": "{{missionId}}", "status": "MISSION_STARTED" }
```

```json
{ "missionId": "{{missionId}}", "status": "MISSION_COMPLETED" }
```

Trigger it:

```powershell
Invoke-RestMethod `
  -Method Post `
  -Uri http://localhost:8080/v2/mission/createMission `
  -ContentType application/json `
  -Body '{ "missionId": "M-1001", "source": "A", "destination": "B" }'
```

## Trigger Inputs

Body:

```text
missionId -> $.missionId
```

Query param:

```text
GET /v2/mission/status?missionId=M-1001
missionId -> $.query.missionId
```

Named path variable:

```text
Trigger path: /v2/mission/{missionId}/cancel
Request:      DELETE /v2/mission/M-1001/cancel
Mapping:      missionId -> $.path.variables.missionId
```

## Dependent Templates

A template can depend on the latest run of another template. This is useful for flows like create mission followed by cancel mission.

Example:

```text
cancel-mission depends on create-mission
dependsOnMatchPath = $.path.variables.missionId
dependsOnMatchVar  = missionId
```

When `cancel-mission` runs, AsyncSim can merge variables from the prior `create-mission` run and cancel its pending callbacks, so a flow can move from `EXECUTING` to `CANCELLED` instead of eventually emitting `SUCCESS`.

## Request Assertions

Assertions validate the trigger context before variable extraction and scheduling.

Supported checks:

- Field exists
- Value is one of a configured set
- Value matches a regex

If validation fails, AsyncSim returns the configured assertion failure status/body and does not schedule callbacks.

## WAMP Notes

AsyncSim includes a minimal WAMP v2 broker for no-auth local simulation:

```text
Endpoint: ws://localhost:8080/api/fleet/wamp/
Subprotocol: wamp.2.json
Realm: default
Topic example: v2.missions
```

It supports the basic Autobahn-style flow:

```text
HELLO -> WELCOME
SUBSCRIBE -> SUBSCRIBED
AsyncSim publish -> EVENT
```

This is intended for local simulator testing, not as a full WAMP router.

## Verification Status

Frontend build has been verified with:

```powershell
npm run build
```

Backend compilation requires Maven. If Maven is not installed, install Maven or add Maven Wrapper before running:

```powershell
mvn test
```


## License

Copyright © 2026 Akash Kanakari

All Rights Reserved.

This project is published for portfolio and evaluation purposes.
Reuse, redistribution, modification, or commercial use is prohibited
without explicit written permission from the author.
