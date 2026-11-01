/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.wildfly.demo.vertx;

import java.io.IOException;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Trivial servlet used to prove that a Jakarta Servlet deployment is served over the Vert.x transport
 * by the undertow-vertx bridge.
 *
 * <p>Deploy {@code vertx-servlet-demo.war} to a server provisioned with the {@code undertow-vertx}
 * subsystem, then compare the two transports:
 * <ul>
 *   <li>WildFly Undertow (XNIO): {@code curl http://localhost:8080/vertx-servlet-demo/hello}
 *       <br>Returns: {@code Hello from a servlet! [Port 8080 - Undertow/XNIO]}</li>
 *   <li>Vert.x (undertow-vertx):  {@code curl http://localhost:8081/vertx-servlet-demo/hello}
 *       <br>Returns: {@code Hello from a servlet! [Port 8081 - Vert.x/Netty (undertow-vertx)]}</li>
 * </ul>
 * Both responses demonstrate the same deployment served on both transports simultaneously.
 * The servlet detects which port it's serving from to show the correct transport name.
 *
 * @author Flavia Rainone
 */
@WebServlet(name = "HelloServlet", urlPatterns = "/hello")
public class HelloServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("text/plain;charset=UTF-8");
        int port = request.getLocalPort();
        String transport = (port == 8081) ? "Vert.x/Netty (undertow-vertx)" : "Undertow/XNIO";
        response.getWriter().write("Hello from a servlet! [Port " + port + " - " + transport + "]");
    }
}
