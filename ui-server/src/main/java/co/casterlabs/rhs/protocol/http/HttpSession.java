package co.casterlabs.rhs.protocol.http;

import com.sun.net.httpserver.HttpExchange;

import co.casterlabs.rhs.protocol.uri.SimpleUri;

public class HttpSession {
    private final SimpleUri uri;

    private HttpSession(SimpleUri uri) {
        this.uri = uri;
    }

    public static HttpSession from(HttpExchange exchange) {
        String host = exchange.getLocalAddress().getHostString();
        String rawPath = exchange.getRequestURI().toString();
        return new HttpSession(SimpleUri.from(host, rawPath));
    }

    public SimpleUri uri() {
        return this.uri;
    }
}

