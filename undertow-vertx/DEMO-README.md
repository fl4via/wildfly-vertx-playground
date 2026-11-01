# undertow-vertx POC Demo Guide

**For the Nov 3, 2026 Kick-Off Presentation**

This guide provides a push-button way to provision a WildFly server with the `undertow-vertx` layer and demonstrate that a Jakarta Servlet deployment is served over **both** the XNIO (Undertow) and Vert.x/Netty transports.

---

## Quick Start (Automated Demo)

The simplest way to run the demo is with the provided script:

```bash
# 1. Build the project (if not already done)
mvn clean install -DskipTests

# 2. Run the automated demo
./undertow-vertx/demo-run.sh
```

This script will:
- Provision a WildFly server with the `undertow-vertx` layer enabled
- Build and deploy the demo WAR
- Start the server
- Test both HTTP transports (:8080 and :8081)
- Leave the server running for manual exploration

**Expected output:**
```
✓ Hello from a servlet! [Port 8080 - Undertow/XNIO]
✓ Hello from a servlet! [Port 8081 - Vert.x/Netty (undertow-vertx)]
```

Press `Ctrl+C` to stop the server when done.

---

## What This Demonstrates

The POC proves that **a Jakarta Servlet deployment can run on the Vert.x transport inside WildFly**.

When you deploy `vertx-servlet-demo.war`, the **same WAR** is served on **two transports simultaneously**:

| Transport | Port | Implementation | URL |
|-----------|------|----------------|-----|
| **XNIO** | `:8080` | WildFly's native Undertow | `http://localhost:8080/vertx-servlet-demo/hello` |
| **Vert.x / Netty** | `:8081` | undertow-vertx bridge (this POC) | `http://localhost:8081/vertx-servlet-demo/hello` |

Both return the identical response, proving the Vert.x transport works end-to-end.

---

## Prerequisites

Before running the demo:

1. **Build the project:**
   ```bash
   mvn clean install -DskipTests
   ```
   
2. **Free ports:**
   - `:8080` (Undertow HTTP)
   - `:8081` (Vert.x HTTP)
   - `:9990` (WildFly management)
   
   **Common issue:** On this dev machine, port `:8080` is often held by a separate Quarkus `undertow-io-site` dev app. Stop it before running:
   ```bash
   # Check what's on :8080
   lsof -i :8080
   
   # Kill if needed (or stop the Quarkus dev process)
   ```

3. **Tools:**
   - `curl` (for testing)
   - `lsof` (for port checking, script uses it)

---

## Manual Setup (Step-by-Step)

If you want to understand the provisioning process or run it manually:

### Option A: Using the Automated Script

Already covered in Quick Start above.

### Option B: Manual Provisioning with CLI

```bash
# 1. Copy the built dist
cp -r dist/target/wildfly-43.0.0.Beta1-SNAPSHOT ./my-demo-server

# 2. Add undertow-vertx to standalone.xml using JBoss CLI
cd my-demo-server
cat > add-undertow-vertx.cli <<'EOF'
embed-server --server-config=standalone.xml
/extension=org.wildfly.extension.undertow-vertx:add
/subsystem=undertow-vertx:add
stop-embedded-server
EOF

./bin/jboss-cli.sh --file=add-undertow-vertx.cli
rm add-undertow-vertx.cli

# 3. Start the server
./bin/standalone.sh

# 4. In another terminal, build and deploy the WAR
cd <project-root>
mvn -f undertow-vertx/demo-war/pom.xml clean package
cp undertow-vertx/demo-war/target/vertx-servlet-demo.war \
   my-demo-server/standalone/deployments/

# 5. Test both transports
curl http://localhost:8080/vertx-servlet-demo/hello
curl http://localhost:8081/vertx-servlet-demo/hello
```

### Option C: Using Galleon Provisioning Descriptor

The `demo-provision.xml` file is provided for reference but requires the Galleon CLI tool:

```bash
# Install Galleon CLI if not already available
# (See https://docs.wildfly.org/galleon/)

# Provision using the descriptor
galleon.sh install wildfly@maven(org.jboss.universe:community-universe):current \
  --dir=my-wildfly-server \
  --config=undertow-vertx/demo-provision.xml

# Then start and deploy as above
```

**Note:** The `demo-run.sh` script uses the CLI approach (Option B) because it's simpler and doesn't require Galleon CLI installation.

---

## Understanding the Demo WAR

The demo WAR is intentionally minimal to prove the transport works:

**Source:** `undertow-vertx/demo-war/src/main/java/org/wildfly/demo/vertx/HelloServlet.java`

```java
@WebServlet(name = "HelloServlet", urlPatterns = "/hello")
public class HelloServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws IOException {
        response.setContentType("text/plain;charset=UTF-8");
        int port = request.getLocalPort();
        String transport = (port == 8081) ? "Vert.x/Netty (undertow-vertx)" : "Undertow/XNIO";
        response.getWriter().write("Hello from a servlet! [Port " + port + " - " + transport + "]");
    }
}
```

**Build standalone:**
```bash
mvn -f undertow-vertx/demo-war/pom.xml clean package
# Produces: undertow-vertx/demo-war/target/vertx-servlet-demo.war
```

The WAR name (`vertx-servlet-demo`) becomes the context path (`/vertx-servlet-demo`).

---

## Architecture Summary

When you provision with the `undertow-vertx` layer:

1. **Galleon layers pulled in:**
   - `undertow-vertx` → `vertx-http` → `vertx` (Vert.x subsystems)
   - `servlet` (WildFly's servlet stack for WAR structure processing)

2. **Subsystems registered in `standalone.xml`:**
   ```xml
   <subsystem xmlns="urn:wildfly:vertx:1.0"/>
   <subsystem xmlns="urn:wildfly:vertx-http:1.0" port="8081"/>
   <subsystem xmlns="urn:wildfly:undertow-vertx:1.0"/>
   ```

3. **Runtime behavior:**
   - When a WAR deploys, **both** subsystems process it:
     - WildFly's native `undertow` subsystem creates the servlet container on XNIO (`:8080`)
     - The `undertow-vertx` subsystem scans `@WebServlet` annotations and mounts them on the Vert.x router (`:8081`)
   - The Vert.x bridge uses the **quarkus-http fork** (`io.undertow.*` namespace, isolated in its own JBoss module) running on Vert.x/Netty

---

## Troubleshooting

### Server fails to start

**Check:**
```bash
# Ports must be free
lsof -i :8080
lsof -i :8081
lsof -i :9990

# Kill conflicting processes or stop other WildFly servers
```

### WAR deploys but returns 404 on :8081

**Verify:**
1. Check server log for `Mounted servlet deployment 'vertx-servlet-demo.war'` message
2. Ensure the subsystem is active:
   ```bash
   grep "urn:wildfly:undertow-vertx" my-demo-server/standalone/configuration/standalone.xml
   ```

### "Extension not found" error

The `undertow-vertx` module is opt-in. If you manually copied a dist from a clean build (without the script):
- Ensure you added the **extension** first: `/extension=org.wildfly.extension.undertow-vertx:add`
- Then add the subsystem: `/subsystem=undertow-vertx:add`

---

## What's Next (TODOs)

This POC is deliberately minimal. See `POC-STATUS.md` §5 for the full gap analysis.

**Key limitations:**
- No `web.xml` parsing yet (only `@WebServlet` annotations)
- No `@WebFilter` / `@WebListener` support
- No Elytron security integration (unauthenticated for the POC)
- No CDI (Weld) injection into servlets
- No sessions, error pages, welcome files

**The bridge itself is DONE** for the POC scope. Item A (this demo setup) is the provisioning/packaging task to make it presentable for the kick-off.

---

## Files in This Directory

- **`demo-run.sh`** — Automated demo script (recommended)
- **`demo-provision.xml`** — Galleon provisioning descriptor (reference)
- **`DEMO-README.md`** — This file
- **`demo-war/`** — The minimal servlet WAR used for testing
- **`POC-STATUS.md`** — Presentation-facing POC status (what works, gap analysis)
- **`CONVERSION-STATUS.md`** — Detailed engineering backlog

---

## License

```
Copyright The WildFly Authors
SPDX-License-Identifier: Apache-2.0
```
