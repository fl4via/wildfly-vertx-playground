# The Road Ahead: Undertow 3 — WildFly / Vert.x Proof of Concept

This repository is an **exploratory fork of [WildFly](https://wildfly.org/)**, created
to experiment with [Eclipse Vert.x](https://vertx.io/) and [Netty](https://netty.io/)
as the basis for serving HTTP requests. It is a **proof of concept** for *Undertow 3*:
moving Undertow onto a Vert.x and Netty foundation, validated as a spike inside WildFly.

It demonstrates that a standard **Jakarta Servlet WAR, deployed once, can be served
simultaneously over two transports** — WildFly's existing XNIO-based Undertow on
port `8080`, and a new Vert.x / Netty transport on port `8081`.

Read the announcement: **[The Road Ahead: Undertow 3](http://undertow.io/blog/the-road-ahead-undertow-3)** on undertow.io.

---

## ⚠️ Please read first — this is an exploratory spike

This code exists to prove feasibility and to inform design. It is **not** a product,
not a release, and **not the final Undertow 3 APIs**.

- **Exploration only.** This is a feasibility spike, not production code and not a
  supported artifact. Do not build on it.
- **The work is still taking shape.** We are taking an iterative, engineering-first
  approach — validating real working code early while keeping room to get the
  architectural details right.
- **APIs are not defined yet.** Specific API shapes, protocol scope, and milestone
  timelines **will change** as implementation progresses. Nothing here should be
  treated as stable.
- **Production is unaffected.** Undertow 2.4 and Undertow EE — along with the
  maintained 2.3.x and 2.2.x branches — remain the supported, production-ready
  releases and continue to receive regular maintenance and security updates.

---

## What this POC shows

- Two WildFly subsystems boot a Vert.x instance and a Vert.x / Netty HTTP server
  inside WildFly.
- An `undertow-vertx` bridge scans a deployed WAR for `@WebServlet` annotations and
  mounts the servlets onto the Vert.x router.
- The same WAR answers on **both** transports at once:

  | Transport | Port | Served by |
  |-----------|------|-----------|
  | XNIO | `:8080` | WildFly's native Undertow |
  | **Vert.x / Netty** | **`:8081`** | **`undertow-vertx` (this POC)** |

The servlet request is handled on a Vert.x event loop, proving the transport works
end-to-end.

### Deliberately out of scope for the spike

The bridge is intentionally minimal. It does **not** yet cover `web.xml` parsing,
`@WebFilter` / `@WebListener`, CDI (Weld) injection, Elytron security (the POC runs
unauthenticated), sessions, error pages, or welcome files. These are tracked as
follow-on work, not omissions to rely on.

---

## Running the POC

**Prerequisites:** JDK 17+, Maven 3.6.0+ (3.9+ recommended), and free ports `8080`,
`8081`, and `9990`.

```bash
# 1. Build the full distribution
mvn clean install -DskipTests

# 2. Push-button demo: provisions a server with the undertow-vertx layer,
#    deploys the demo WAR, tests both transports, and leaves the server running.
./undertow-vertx/demo-run.sh
```

Then hit the demo servlet on each transport:

```bash
curl http://localhost:8080/vertx-servlet-demo/hello   # Undertow / XNIO
curl http://localhost:8081/vertx-servlet-demo/hello   # Vert.x / Netty
```

Both return the same greeting, confirming the servlet is served over the Vert.x
transport. Press `Ctrl+C` to stop the server.

> The `undertow-vertx` subsystem is **opt-in** — its per-WAR processor is invasive,
> so it is not provisioned by default. The demo script provisions the layer for you.
> See **[undertow-vertx/DEMO-README.md](undertow-vertx/DEMO-README.md)** for manual
> setup, troubleshooting, and options.

---

## Learn more

- **[README-POC.md](README-POC.md)** — architecture, module layout, and the
  Quarkus-alignment / shared-library extraction goal.
- **[POC-HANDOFF.md](POC-HANDOFF.md)** — full status by module, next steps, and
  decision points.
- **[undertow-vertx/DEMO-README.md](undertow-vertx/DEMO-README.md)** — the demo guide.

This is a fork of the standard WildFly source tree. For the upstream project's general
build and run instructions, see **[README-WILDFLY.md](README-WILDFLY.md)** or the
[WildFly documentation](https://docs.wildfly.org/).

---

## Acknowledgements

Thanks to **James Perkins**, who helped shape the initial architectural planning and
get this WildFly spike off the ground, and who will be collaborating as Undertow 3
moves forward. Thanks also to **Richard Opalka**, who leads day-to-day maintenance
and releases across the Undertow 2.x line.

---

## Follow along & share feedback

The full announcement is on [undertow.io](https://undertow.io/), where we will open
public tracking issues and share design updates and early milestones as the work
matures under the [Commonhaus Foundation](https://www.commonhaus.org/). Come join us
on Zulip or the [undertow-dev Google Group](https://groups.google.com/g/undertow-dev)
— we would love your feedback.

---

## License

[Apache License 2.0](http://www.apache.org/licenses/LICENSE-2.0)
</content>
</invoke>
