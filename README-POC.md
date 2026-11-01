# WildFly + Vert.x POC

A proof of concept showing that **Vert.x can serve HTTP inside WildFly** as a
first-class, Galleon-provisioned subsystem — an alternative HTTP stack running
alongside Undertow on a separate port. The Vert.x runtime code is kept aligned
with Quarkus so that the common HTTP logic can later be extracted into a shared
`quarkus-http` library used by both projects.

Branch: `wildfly-vertx` · Server version: `43.0.0.Beta1-SNAPSHOT`

---

## What it does

- Registers two WildFly subsystems, provisioned **by default**:
  - `vertx` (`urn:wildfly:vertx:1.0`) — manages a Vert.x instance (event loops,
    worker pools, optional clustering).
  - `vertx-http` (`urn:wildfly:vertx-http:1.0`) — runs a Vert.x HTTP server with
    a Vert.x Web `Router`, on an **alternate port (8081)** so it never collides
    with Undertow's 8080.
- Boots out of the box: no manual `standalone.xml` edits, no post-build CLI.
- Serves a live response — the request is handled on a Vert.x event loop, not by
  Undertow.

---

## Architecture at a glance

Each module separates **portable Vert.x runtime code** from **WildFly glue**:

```
vertx/                      Core Vert.x subsystem
  runtime/                  Pure Vert.x code  — aligned with Quarkus (extractable)
  extension/               WildFly glue: Extension, SubsystemDefinition, Parser, XSD
  deployment-spi/          Cross-module SPI
  latebound-mdc-provider/  MDC integration for request tracing

vertx-http/                 HTTP server subsystem
  runtime/                  HTTP server logic — aligned with Quarkus (extractable)
  extension/               WildFly glue + HttpServerService (creates/starts the server)
  deployment-spi/          HTTP SPI
```

- **`runtime/` = the extraction target.** Mirrors `io.quarkus.vertx.*`
  package-for-package; each file keeps a POC Note ("Adapted from io.quarkus…").
  This is the code destined for the shared `quarkus-http` library.
- **`extension/` = WildFly-only.** Subsystem definitions, XML parsers, and XSDs
  have no Quarkus counterpart (Quarkus configures via `application.properties`);
  they are the adapter layer and are **not** extraction candidates.

---

## Build

Full build (provisions the distribution and runs validation tests):

```bash
mvn clean install
```

Fast iteration on just the Vert.x modules + distribution:

```bash
mvn install -pl vertx/extension,vertx-http/extension,galleon-pack/galleon-feature-pack,build,dist
```

---

## Run & demo

```bash
# Start the server
./dist/target/wildfly-43.0.0.Beta1-SNAPSHOT/bin/standalone.sh

# In another terminal — hit the Vert.x HTTP server on its own port
curl http://localhost:8081/
# -> Hello from WildFly Vert.x HTTP Server!

# Undertow is untouched and still on 8080
curl http://localhost:8080/
```

A clean request path appears in the server log (TCP connection → request →
response), confirming Vert.x — not Undertow — handled it.

---

## Configuration

Both subsystems appear in the standard configs and are fully managed. All
attributes are optional and default to working values, so an empty element is
valid:

```xml
<subsystem xmlns="urn:wildfly:vertx:1.0"/>
<subsystem xmlns="urn:wildfly:vertx-http:1.0"/>
```

Example of overriding defaults (e.g. change the HTTP port):

```xml
<subsystem xmlns="urn:wildfly:vertx-http:1.0" port="9090"/>
```

Key `vertx-http` attributes: `port` (8081), `host` (0.0.0.0), `ssl-port`,
`ssl-enabled`, `body-max-size`, `read-timeout`, `enable-compression`,
`compression-level`, `cors-enabled`, proxy forwarding. Key `vertx` attributes:
`event-loops-pool-size`, `worker-pool-size`, `internal-blocking-pool-size`,
`prefer-native-transport`, and cluster settings.

---

## Scope boundary

This POC positions Vert.x as an **HTTP server** ("Undertow 3"), not as an
application framework. Application-level Quarkus features are intentionally out
of scope and are kept as REFERENCE ONLY or excluded:

- **In scope:** HTTP server, routing, request/response, ports, (future) SSL,
  compression, Vert.x instance lifecycle, logging/MDC.
- **Out of scope:** event bus / `@ConsumeEvent`, Mutiny reactive integration
  (WildFly has SmallRye), Jackson serializers (WildFly has Jackson), Quarkus
  Arc/CDI glue, dev mode / Dev UI, native image, Quarkus security integration.
- **GraphQL:** not pursued — it is application-level and WildFly already ships
  SmallRye GraphQL over Undertow. Kept as reference only.

The local Quarkus reference source lives under each module's `EXCLUDED_FILES/`
(git-ignored); the authoritative reference is the Quarkus repo.

---

## Status & next steps

**Achieved:** Vert.x serves real HTTP inside WildFly on 8081 as a default,
first-class subsystem, with runtime code kept Quarkus-aligned for extraction.

Possible next steps:

- Wire SSL/TLS (currently stubbed) and expand `vertx-http` server options.
- `undertow-vertx` bridge to integrate with the existing stack (module scaffolded,
  disabled in the root `pom.xml`).
- Begin extracting the shared `runtime/` code into the `quarkus-http` library.
- Deployment support (serving application routes), beyond the current
  infrastructure-only POC.
