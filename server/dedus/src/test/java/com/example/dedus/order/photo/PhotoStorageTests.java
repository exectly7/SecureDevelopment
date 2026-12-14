package com.example.dedus.order.photo;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;

import static org.junit.jupiter.api.Assertions.*;

class PhotoStorageTests {
    @Test
    void usesSignedRequestsForOnePrivateObject() throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        UUID id = UUID.randomUUID();
        var actions = new ConcurrentLinkedQueue<String>();
        byte[] image = {1, 2, 3};
        server.createContext("/photos/intake/" + id + ".jpg", exchange -> {
            try (exchange) {
                if (exchange.getRequestHeaders().getFirst("Authorization") == null) {
                    exchange.sendResponseHeaders(403, -1);
                    return;
                }
                actions.add(exchange.getRequestMethod());
                exchange.getRequestBody().readAllBytes();
                if (exchange.getRequestMethod().equals("GET")) {
                    exchange.sendResponseHeaders(200, image.length);
                    exchange.getResponseBody().write(image);
                } else {
                    exchange.sendResponseHeaders(200, -1);
                }
            }
        });
        server.start();
        String endpoint = "http://127.0.0.1:" + server.getAddress().getPort();
        try (var storage = new PhotoStorage(endpoint, "us-east-1", "photos", "test", "test")) {
            storage.save(id, image);
            assertArrayEquals(image, storage.read(id));
            storage.delete(id);
            assertEquals(java.util.List.of("PUT", "GET", "DELETE"), java.util.List.copyOf(actions));
        } finally {
            server.stop(0);
        }
    }
}
