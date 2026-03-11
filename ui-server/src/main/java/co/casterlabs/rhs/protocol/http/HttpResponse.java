package co.casterlabs.rhs.protocol.http;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;

import co.casterlabs.rhs.HttpStatus;

public class HttpResponse {
    private final HttpStatus status;
    private final byte[] body;
    private final Map<String, String> headers = new LinkedHashMap<>();

    private HttpResponse(HttpStatus status, byte[] body) {
        this.status = status;
        this.body = body == null ? new byte[0] : body;
    }

    public static HttpResponse newFixedLengthResponse(HttpStatus status) {
        return new HttpResponse(status, new byte[0]);
    }

    public static HttpResponse newFixedLengthResponse(HttpStatus status, String body) {
        return new HttpResponse(status, body == null ? new byte[0] : body.getBytes(StandardCharsets.UTF_8));
    }

    public static HttpResponse newFixedLengthResponse(HttpStatus status, byte[] body) {
        return new HttpResponse(status, body);
    }

    public static HttpResponse newChunkedResponse(HttpStatus status, InputStream in) {
        try {
            return new HttpResponse(status, readAll(in));
        } catch (IOException e) {
            return new HttpResponse(status, new byte[0]);
        }
    }

    public HttpResponse mime(String mimeType) {
        if (mimeType != null && !mimeType.isBlank()) {
            this.headers.put("Content-Type", mimeType);
        }
        return this;
    }

    public HttpResponse header(String key, String value) {
        if (key != null && value != null) {
            this.headers.put(key, value);
        }
        return this;
    }

    public void writeTo(HttpExchange exchange) throws IOException {
        for (Map.Entry<String, String> header : this.headers.entrySet()) {
            exchange.getResponseHeaders().set(header.getKey(), header.getValue());
        }

        exchange.sendResponseHeaders(this.status.statusCode(), this.body.length);
        try (var out = exchange.getResponseBody()) {
            out.write(this.body);
        }
    }

    private static byte[] readAll(InputStream in) throws IOException {
        if (in == null) {
            return new byte[0];
        }

        try (InputStream input = in; ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            input.transferTo(output);
            return output.toByteArray();
        }
    }
}

