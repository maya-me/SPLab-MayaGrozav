package ro.uvt.info.storyboard.acceptance;

import com.jayway.jsonpath.JsonPath;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApiClient {

    record Reply(int status, String body) {

        <T> T read(String path) {
            return JsonPath.read(body, path);
        }

        double number(String path) {
            Number value = read(path);
            return value.doubleValue();
        }

        int size(String path) {
            List<Object> items = read(path);
            return items.size();
        }
    }

    private final HttpClient http = HttpClient.newHttpClient();
    private final String base;
    private final List<Long> films = new ArrayList<>();

    ApiClient(int port) {
        this.base = "http://localhost:" + port;
    }

    HttpClient http() {
        return http;
    }

    URI uri(String path) {
        return URI.create(base + path);
    }

    Reply send(String method, String path, String json) throws Exception {
        HttpRequest.BodyPublisher body = json == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8);
        HttpRequest request = HttpRequest.newBuilder(uri(path))
                .header("Content-Type", "application/json")
                .method(method, body)
                .build();
        HttpResponse<String> response =
                http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        return new Reply(response.statusCode(), response.body());
    }

    Reply get(String path) throws Exception {
        Reply reply = send("GET", path, null);
        assertEquals(200, reply.status());
        return reply;
    }

    long create(String path, String json) throws Exception {
        Reply reply = send("POST", path, json);
        assertEquals(201, reply.status());
        Number id = reply.read("$.id");
        if (path.equals("/films") || path.equals("/films/import")) {
            films.add(id.longValue());
        }
        return id.longValue();
    }

    void delete(String path) throws Exception {
        assertEquals(204, send("DELETE", path, null).status());
    }

    void deleteCreatedFilms() throws Exception {
        for (Long id : films) {
            send("DELETE", "/films/" + id, null);
        }
    }
}
