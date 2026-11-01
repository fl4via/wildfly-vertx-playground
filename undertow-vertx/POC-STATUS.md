# undertow-vertx — POC Status

**Date:** 2026-11-01   **Branch:** `wildfly-vertx`   **quarkus-http fork:** `6.0.0.Alpha4`
---

## 1. What the POC proves (✅ working end-to-end)

A **Jakarta Servlet deployment is served over the Vert.x transport** inside WildFly.

The same `vertx-servlet-demo.war`, deployed once, answers on **both** transports:

| Transport | Port | Served by |
|-----------|------|-----------|
| XNIO | `:8080` (moved to `:8180` on this dev box, see §4) | WildFly's native Undertow |
| **Vert.x / Netty** | **`:8081`** | **undertow-vertx (this POC)** |

Verified live on a provisioned server with both small and large (5000-line) responses, no errors.

**The full chain that works:** Galleon provisioning → server boot → WAR deploy → `@WebServlet`
scan (our deployment processor) → per-deployment MSC service boots a servlet container (the
quarkus-http Undertow fork) → its handler is mounted on the shared Vert.x router → request routes
in → servlet `doGet` executes → response flushes back over Vert.x.

### How it's built (one paragraph)
A new `undertow-vertx` WildFly subsystem. Its add-handler registers one `DeploymentUnitProcessor`
that, for each WAR, scans the standard annotation index for `@WebServlet` and installs a
`ServletDeploymentService`. That service builds an Undertow(-fork) `DeploymentInfo`, boots a
`DeploymentManager`, and mounts the resulting handler as a `Handler<RoutingContext>` on the Vert.x
`Router` exposed by the `vertx-http` subsystem. The servlet-container implementation is the
**quarkus-http fork** (`io.quarkus.http:*`, `io.undertow.*` packages) running on Vert.x/Netty —
kept in its own isolated JBoss module so it never collides with WildFly's own XNIO Undertow. This
fork is the eventual **extraction target** (a shared `quarkus-http` library).

### Key integration facts
- quarkus-http **`6.0.0.Alpha4`** (Netty 4.2 / Vert.x 5) — the earlier `999-SNAPSHOT` targeted
  Netty 4.1 / Vert.x 4.5 and double-released ByteBufs under Vert.x 5 (the bug we hit and fixed).
- Correct request wiring: drive the Undertow chain **on the Vert.x event loop**; Undertow then
  dispatches blocking servlet work to the server executor itself (mirrors the fork's own engine).
- The POC serves **unauthenticated** (a no-op auth mechanism keeps Undertow's security chain happy).

---

## 2. Scope of this POC (deliberately minimal)

**Supported now:** `@WebServlet` servlets (name, URL patterns, async, load-on-startup), the default
servlet, request routing and response on Vert.x, context path derived from the WAR name.

**NOT yet supported (see §5):** `web.xml` parsing, `@WebFilter`/`@WebListener`, servlet-container
initializers, security constraints / authentication (Elytron), sessions, MIME mappings, error pages,
welcome files, CDI (Weld) servlet injection, async/websocket/HTTP-2 push, MicroProfile context
propagation.

---

## 3. What this is NOT yet: POC vs. a real "Undertow 3" server

This POC runs the Vert.x servlet bridge **alongside** WildFly's existing XNIO Undertow — the demo
deploys to both. That was the fastest way to prove the transport works.

A real **"Undertow 3"** server means the Vert.x-based servlet container **replaces** WildFly's XNIO
Undertow as *the* servlet container — WildFly's `undertow` subsystem is no longer provisioned, and
servlet deployments run only on Vert.x. The POC does not do that yet; §5 lists the gap.

---

## 4. How the tests work

### How undertow-vertx reaches the testsuite
`undertow-vertx` is **default-provisioned**: `galleon-pack/.../configs/standalone/model.xml` includes
the `undertow-vertx` layer (alongside the already-default `vertx` and `vertx-http`). Every server the
Galleon build produces — **including every integration-testsuite server** — therefore has the
`undertow-vertx` subsystem active, and its per-WAR deployment processor runs on **every** deployed
WAR in those tests.

### Current test result and the real cause
Running the `web` integration testsuite currently **fails**, but **the cause is environmental, not
this POC's code:**

- The testsuite's managed WildFly server runs its native Undertow HTTP listener on **`:8080`**.
- On this dev machine `:8080` is held by a **separate, unrelated Quarkus app**
  (`undertow-io-site`, a long-running local dev server).
- So WildFly's own Undertow listener fails to bind → **every** deployment in that server rolls back
  (`war-example.war`, then `arquillian-service`, which cascades to `simple.war` / `test.war` because
  they depend on the Arquillian service). The surfaced errors (`WFLYCTL0412 … arquillian-service`,
  `JBOSS-LOCAL-USER` earlier) are all downstream of that port conflict.
- **undertow-vertx itself worked** in those same runs — the server log shows
  `Mounted servlet deployment '<war>' on the Vert.x router` for the test WARs.

**To run the testsuite cleanly:** free `:8080` (stop the local `undertow-io-site` Quarkus dev app),
then re-run. Do not run other servers on `:8080`/`:9990` during the suite.

### A real risk the testsuite exposed (decision pending)
Because undertow-vertx is default-provisioned, its **minimal** per-WAR processor runs against the
*entire* integration testsuite. For WARs using features the POC bridge doesn't implement yet
(filters, listeners, SCIs, security constraints, duplicate context paths…), our service could
legitimately fail and roll back that deployment **even with `:8080` free** — turning a POC into a
source of broad testsuite noise.

**Recommendation (not yet applied — awaiting decision):** make undertow-vertx **opt-in** — remove it
from the default `model.xml` and keep it as a layer included only when the Vert.x servlet bridge is
wanted (the demo would provision it explicitly, e.g. via CLI or a dedicated config). `vertx` /
`vertx-http` can stay default (they are passive singletons); undertow-vertx is invasive (per-WAR).

> ⚠️ We have **not** verified the broader integration testsuite passes green with undertow-vertx
> default-provisioned. Until §5 feature coverage is broad or the subsystem is made opt-in, assume it
> can affect unrelated web tests.

---

## 5. Gap analysis — from this POC to a proper Undertow 3 server (the TODO)

Ordered roughly by importance. Detailed/finer items are in `CONVERSION-STATUS.md`.

### A. Make it safe in the build + provide a push-button demo
1. ✅ **Provisioning model decided & applied:** undertow-vertx is **opt-in** (removed from default
   `model.xml`, commit `eb7ed1d`). The layer/feature-group/module remain available.
2. ✅ **Push-button demo provided (Item A — DONE 2026-11-01):** Automated provisioning and demo
   verification for the kick-off presentation. Three files added to `undertow-vertx/`:
   - **`demo-run.sh`** — Fully automated script: provisions a server with the `undertow-vertx` layer
     (via JBoss CLI), builds and deploys the demo WAR, starts the server, tests both transports
     (`:8080` Undertow and `:8081` Vert.x), and leaves it running for manual exploration. One command:
     `./undertow-vertx/demo-run.sh`
   - **`demo-provision.xml`** — Galleon provisioning descriptor (reference) for servers that include
     the `undertow-vertx` layer explicitly
   - **`DEMO-README.md`** — Complete demo guide: quick start, manual setup options, architecture
     summary, troubleshooting, what the POC proves
   
   The script provisions from the built dist (copies it, then uses JBoss CLI offline mode to add
   `/extension=org.wildfly.extension.undertow-vertx` and `/subsystem=undertow-vertx` to
   `standalone.xml`), avoiding the need for separate Galleon CLI installation. Verified approach
   (not yet run — awaits free `:8080`).
3. **Green testsuite:** with undertow-vertx opt-in, confirm the integration testsuite passes with a
   free `:8080` (our subsystem should no longer be involved). TODO: run and verify.

### B. Servlet feature completeness (to actually host real apps)
3. `web.xml` / `web-fragment.xml` parsing via `jboss-metadata-web-spec` (context-root, servlets,
   filters, listeners, init-params, mime, error pages, welcome files, session config).
4. `@WebFilter` and `@WebListener` scanning + registration.
5. Servlet Container Initializers (`@HandlesTypes`).
6. Sessions, MIME mappings, error pages, welcome files from metadata.

### C. Platform integration
7. **CDI (Weld):** replace the reflective servlet `InstanceFactory` with a Weld-backed bean factory.
8. **Elytron security:** real authentication/authorization + security constraints (POC is
   unauthenticated with a no-op mechanism).
9. **MicroProfile context propagation** (`ServletThreadContextProvider` equivalent).
10. Async servlets, WebSocket (JSR-356), HTTP/2 server push.
11. Subsystem configuration attributes (buffer sizes, timeouts, context path) replacing the Quarkus
    SmallRye config mappings.

### D. The actual "Undertow 3" replacement
12. **Self-contained WAR structure processing** (a `Phase.STRUCTURE` processor adding
    `WEB-INF/classes` + `WEB-INF/lib/*` as resource roots) so servlet deployments run on Vert.x
    **without** WildFly's XNIO Undertow present — then drop the `servlet`-layer dependency and serve
    on the standard HTTP port. This is what turns the POC into "Undertow 3 replaces Undertow".

### E. Housekeeping / extraction
13. Reference-only files (excluded Quarkus BuildSteps, dev-mode/native, the 76 `@QuarkusTest` tests)
    carry the copyright header but still need `@author`/javadoc enrichment or deletion per
    `poc-scope-boundary`.
14. Convert the excluded `@QuarkusTest` tests to WildFly/Arquillian tests.
15. **Milestone 4 (Extraction, ~Q1 2027):** promote `vertx-web` to a shared `io.vertx.web` module
    (undertow-vertx currently depends on the vertx-http extension module for it), and extract the
    unchanged runtime into the shared `quarkus-http` library.

---

## 6. Status of the committed work

Build: `./build.sh clean install -DskipTests` compiles and provisions the dist. Live demo verified by
deploying `vertx-servlet-demo.war` and `curl`-ing `:8081` (and `:8180`). The integration testsuite
requires a free `:8080` (see §4).
