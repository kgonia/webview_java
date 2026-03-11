/**
 * MIT LICENSE
 *
 * Copyright (c) 2024 Alex Bowles @ Casterlabs
 * 
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 * 
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 * 
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package dev.webview.webview_java.uiserver;

import java.io.Closeable;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.util.function.Function;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import co.casterlabs.rhs.HttpStatus.StandardHttpStatus;
import co.casterlabs.rhs.protocol.http.HttpResponse;
import co.casterlabs.rhs.protocol.http.HttpSession;

/**
 * Serves files to the local machine, useful for bundling your own UI with your
 * Webview application.
 */
public class UIServer implements Closeable {
    private Function<HttpSession, HttpResponse> handler;

    private final HttpServer server;
    private final int port;
    private final String localAddress;

    public UIServer setHandler(Function<HttpSession, HttpResponse> handler) {
        this.handler = handler;
        return this;
    }

    public int getPort() {
        return this.port;
    }

    public String getLocalAddress() {
        return this.localAddress;
    }

    public UIServer() throws IOException {
        String hostname = "localhost";

        int selectedPort;
        try (ServerSocket serverSocket = new ServerSocket()) {
            serverSocket.setReuseAddress(false);
            serverSocket.bind(new InetSocketAddress(hostname, 0), 1);
            selectedPort = serverSocket.getLocalPort();
        }

        this.port = selectedPort;
        this.localAddress = String.format("http://%s:%d", hostname, this.port);
        this.server = HttpServer.create(new InetSocketAddress(hostname, this.port), 0);
        this.server.createContext("/", this::handleExchange);
        this.server.setExecutor(null);
    }

    private void handleExchange(HttpExchange exchange) throws IOException {
        HttpResponse response;

        try {
            if (this.handler == null) {
                response = HttpResponse.newFixedLengthResponse(StandardHttpStatus.NOT_FOUND);
            } else {
                response = this.handler.apply(HttpSession.from(exchange));
                if (response == null) {
                    response = HttpResponse.newFixedLengthResponse(StandardHttpStatus.NOT_FOUND);
                }
            }
        } catch (Exception e) {
            response = HttpResponse.newFixedLengthResponse(StandardHttpStatus.INTERNAL_ERROR, "Internal Server Error")
                .mime("text/plain; charset=utf-8");
        }

        response.writeTo(exchange);
    }

    public UIServer start() {
        this.server.start();
        return this;
    }

    @Override
    public void close() {
        this.server.stop(0);
    }

}
