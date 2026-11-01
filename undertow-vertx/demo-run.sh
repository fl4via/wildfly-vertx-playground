#!/bin/bash
#
# Copyright The WildFly Authors
# SPDX-License-Identifier: Apache-2.0
#

#
# Push-button demo script for the undertow-vertx POC (Nov 3, 2026 kick-off).
#
# Provisions a WildFly server with the undertow-vertx layer, builds and deploys the demo WAR,
# and verifies that the same servlet is served on BOTH transports:
#   - WildFly Undertow (XNIO):  http://localhost:8080/vertx-servlet-demo/hello
#   - Vert.x (undertow-vertx):  http://localhost:8081/vertx-servlet-demo/hello
#
# Prerequisites:
#   - A successful build: mvn clean install -DskipTests (or at minimum: the dist artifact)
#   - Ports :8080, :8081, :9990 must be free (no other WildFly servers or apps running)
#   - curl (for testing)
#
# Usage:
#   ./undertow-vertx/demo-run.sh
#
# The script will:
#   1. Provision a fresh WildFly server with the undertow-vertx layer (into ./demo-server/)
#   2. Start the server in the background
#   3. Build and deploy the demo WAR
#   4. Test both HTTP transports
#   5. Leave the server running for manual exploration (Ctrl+C to stop)
#

set -e  # Exit on error

# Color output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Project root (assume script is in undertow-vertx/)
SCRIPT_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"
PROJECT_ROOT="$(dirname "$SCRIPT_DIR")"

# Paths
DEMO_SERVER_DIR="${PROJECT_ROOT}/demo-server"
DEMO_WAR_DIR="${SCRIPT_DIR}/demo-war"
DIST_DIR="${PROJECT_ROOT}/dist/target"
WILDFLY_VERSION="43.0.0.Beta1-SNAPSHOT"
LOCAL_MAVEN_REPO="${HOME}/.m2/repository"

echo -e "${BLUE}========================================${NC}"
echo -e "${BLUE}WildFly undertow-vertx POC Demo${NC}"
echo -e "${BLUE}========================================${NC}"
echo ""

# Step 1: Check prerequisites
echo -e "${YELLOW}[1/6] Checking prerequisites...${NC}"

if [ ! -d "${DIST_DIR}/wildfly-${WILDFLY_VERSION}" ]; then
    echo -e "${RED}ERROR: WildFly dist not found at ${DIST_DIR}/wildfly-${WILDFLY_VERSION}${NC}"
    echo -e "${RED}Please run: mvn clean install -DskipTests${NC}"
    exit 1
fi

if ! command -v curl &> /dev/null; then
    echo -e "${RED}ERROR: curl is required but not installed.${NC}"
    exit 1
fi

# Check if ports are free
if lsof -Pi :8080 -sTCP:LISTEN -t >/dev/null 2>&1 ; then
    echo -e "${RED}ERROR: Port 8080 is already in use. Please free it before running the demo.${NC}"
    exit 1
fi

if lsof -Pi :9990 -sTCP:LISTEN -t >/dev/null 2>&1 ; then
    echo -e "${RED}ERROR: Port 9990 (management) is already in use. Stop other WildFly servers first.${NC}"
    exit 1
fi

echo -e "${GREEN}✓ Prerequisites OK${NC}"
echo ""

# Step 2: Provision the server with undertow-vertx layer
echo -e "${YELLOW}[2/6] Provisioning WildFly server with undertow-vertx layer...${NC}"

# Remove old demo server if it exists
if [ -d "${DEMO_SERVER_DIR}" ]; then
    echo "  Removing existing demo-server directory..."
    rm -rf "${DEMO_SERVER_DIR}"
fi

# Use the wildfly-maven-plugin approach (simpler than Galleon CLI)
# We'll use the built dist as a feature pack and layer on top of it
echo "  Copying the dist and enabling undertow-vertx via CLI..."

# Copy the built dist
cp -r "${DIST_DIR}/wildfly-${WILDFLY_VERSION}" "${DEMO_SERVER_DIR}"

# The undertow-vertx module exists in the dist but is opt-in, so we need to add both
# the extension and subsystem to standalone.xml via CLI
cat > /tmp/add-undertow-vertx.cli <<'EOF'
embed-server --server-config=standalone.xml
# Register the undertow-vertx extension
/extension=org.wildfly.extension.undertow-vertx:add
# Add the undertow-vertx subsystem
/subsystem=undertow-vertx:add
stop-embedded-server
EOF

echo "  Adding undertow-vertx subsystem to standalone.xml..."
"${DEMO_SERVER_DIR}/bin/jboss-cli.sh" --file=/tmp/add-undertow-vertx.cli
rm /tmp/add-undertow-vertx.cli

echo -e "${GREEN}✓ Server provisioned at ${DEMO_SERVER_DIR}${NC}"
echo ""

# Step 3: Build the demo WAR
echo -e "${YELLOW}[3/6] Building demo WAR...${NC}"
mvn -f "${DEMO_WAR_DIR}/pom.xml" clean package -q

if [ ! -f "${DEMO_WAR_DIR}/target/vertx-servlet-demo.war" ]; then
    echo -e "${RED}ERROR: Demo WAR build failed${NC}"
    exit 1
fi

echo -e "${GREEN}✓ Demo WAR built: ${DEMO_WAR_DIR}/target/vertx-servlet-demo.war${NC}"
echo ""

# Step 4: Start the server
echo -e "${YELLOW}[4/6] Starting WildFly server...${NC}"

"${DEMO_SERVER_DIR}/bin/standalone.sh" > /tmp/wildfly-demo.log 2>&1 &
SERVER_PID=$!

echo "  Server PID: ${SERVER_PID}"
echo "  Waiting for server to start (checking log)..."

# Wait for server to be ready (check for "WildFly Full" started message)
TIMEOUT=120
ELAPSED=0
while [ $ELAPSED -lt $TIMEOUT ]; do
    if grep -q "WildFly.*started in" /tmp/wildfly-demo.log 2>/dev/null; then
        echo -e "${GREEN}✓ Server started${NC}"
        break
    fi
    sleep 2
    ELAPSED=$((ELAPSED + 2))
    echo -n "."
done

if [ $ELAPSED -ge $TIMEOUT ]; then
    echo -e "${RED}ERROR: Server failed to start within ${TIMEOUT}s${NC}"
    echo "Log tail:"
    tail -20 /tmp/wildfly-demo.log
    kill $SERVER_PID 2>/dev/null || true
    exit 1
fi

echo ""

# Step 5: Deploy the WAR
echo -e "${YELLOW}[5/6] Deploying vertx-servlet-demo.war...${NC}"

cp "${DEMO_WAR_DIR}/target/vertx-servlet-demo.war" "${DEMO_SERVER_DIR}/standalone/deployments/"
touch "${DEMO_SERVER_DIR}/standalone/deployments/vertx-servlet-demo.war.dodeploy"

# Wait for deployment
TIMEOUT=30
ELAPSED=0
while [ $ELAPSED -lt $TIMEOUT ]; do
    if [ -f "${DEMO_SERVER_DIR}/standalone/deployments/vertx-servlet-demo.war.deployed" ]; then
        echo -e "${GREEN}✓ WAR deployed${NC}"
        break
    fi
    if [ -f "${DEMO_SERVER_DIR}/standalone/deployments/vertx-servlet-demo.war.failed" ]; then
        echo -e "${RED}ERROR: Deployment failed${NC}"
        cat "${DEMO_SERVER_DIR}/standalone/deployments/vertx-servlet-demo.war.failed"
        kill $SERVER_PID 2>/dev/null || true
        exit 1
    fi
    sleep 1
    ELAPSED=$((ELAPSED + 1))
    echo -n "."
done

if [ $ELAPSED -ge $TIMEOUT ]; then
    echo -e "${RED}ERROR: Deployment timed out${NC}"
    kill $SERVER_PID 2>/dev/null || true
    exit 1
fi

echo ""

# Step 6: Test both transports
echo -e "${YELLOW}[6/6] Testing both HTTP transports...${NC}"
echo ""

# Give the deployment processor a moment to mount on Vert.x
sleep 2

# Test Undertow (XNIO) on :8080
echo -e "${BLUE}Testing WildFly Undertow (XNIO) on :8080...${NC}"
UNDERTOW_RESPONSE=$(curl -s http://localhost:8080/vertx-servlet-demo/hello)
if [[ "$UNDERTOW_RESPONSE" == *"Hello from a servlet"* ]] && [[ "$UNDERTOW_RESPONSE" == *"8080"* ]]; then
    echo -e "${GREEN}✓${NC} $UNDERTOW_RESPONSE"
else
    echo -e "${RED}✗ Undertow response unexpected: $UNDERTOW_RESPONSE${NC}"
fi

echo ""

# Test Vert.x on :8081
echo -e "${BLUE}Testing undertow-vertx (Vert.x/Netty) on :8081...${NC}"
VERTX_RESPONSE=$(curl -s http://localhost:8081/vertx-servlet-demo/hello)
if [[ "$VERTX_RESPONSE" == *"Hello from a servlet"* ]] && [[ "$VERTX_RESPONSE" == *"8081"* ]]; then
    echo -e "${GREEN}✓${NC} $VERTX_RESPONSE"
else
    echo -e "${RED}✗ Vert.x response unexpected: $VERTX_RESPONSE${NC}"
fi

echo ""
echo -e "${GREEN}========================================${NC}"
echo -e "${GREEN}POC Demo Complete!${NC}"
echo -e "${GREEN}========================================${NC}"
echo ""
echo -e "The same servlet deployment is served on BOTH transports:"
echo -e "  ${BLUE}WildFly Undertow (XNIO):${NC}  curl http://localhost:8080/vertx-servlet-demo/hello"
echo -e "  ${BLUE}Vert.x (undertow-vertx):${NC}  curl http://localhost:8081/vertx-servlet-demo/hello"
echo ""
echo -e "Server is running in the background (PID: ${SERVER_PID})"
echo -e "Log: /tmp/wildfly-demo.log"
echo -e "Server directory: ${DEMO_SERVER_DIR}"
echo ""
echo -e "${YELLOW}Press Ctrl+C to stop the server and exit.${NC}"
echo ""

# Function to gracefully stop the server
stop_server() {
    echo ''
    echo -e "${YELLOW}Stopping server gracefully...${NC}"

    # Try graceful shutdown via CLI first
    if [ -n "$SERVER_PID" ] && kill -0 $SERVER_PID 2>/dev/null; then
        "${DEMO_SERVER_DIR}/bin/jboss-cli.sh" --connect --command=shutdown 2>/dev/null || true

        # Wait up to 30 seconds for graceful shutdown
        SHUTDOWN_TIMEOUT=30
        SHUTDOWN_ELAPSED=0
        while [ $SHUTDOWN_ELAPSED -lt $SHUTDOWN_TIMEOUT ]; do
            if ! kill -0 $SERVER_PID 2>/dev/null; then
                echo -e "${GREEN}✓ Server stopped gracefully${NC}"
                rm -f /tmp/wildfly-demo.log
                exit 0
            fi
            sleep 1
            SHUTDOWN_ELAPSED=$((SHUTDOWN_ELAPSED + 1))
        done

        # If still running after timeout, force kill
        echo -e "${YELLOW}Server didn't stop gracefully, forcing shutdown...${NC}"
        kill -9 $SERVER_PID 2>/dev/null || true
        sleep 2
    fi

    echo -e "${GREEN}✓ Server stopped${NC}"
    rm -f /tmp/wildfly-demo.log
    exit 0
}

# Trap Ctrl+C and other termination signals to gracefully stop the server
trap stop_server SIGINT SIGTERM EXIT

# Keep the script running and tail the log
echo -e "${BLUE}Tailing server log (Ctrl+C to stop):${NC}"
tail -f /tmp/wildfly-demo.log
