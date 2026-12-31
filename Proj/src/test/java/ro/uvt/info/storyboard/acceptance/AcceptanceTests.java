package ro.uvt.info.storyboard.acceptance;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import ro.uvt.info.storyboard.acceptance.ApiClient.Reply;
import ro.uvt.info.storyboard.observer.StoryboardSubject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:acceptance-test;DB_CLOSE_DELAY=-1",
        "server.shutdown=immediate"
})
@Tag("validation")
class AcceptanceTests {

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private StoryboardSubject subject;

    private ApiClient api;
    private long film;
    private long intro;
    private long wide;
    private long close;

    @BeforeEach
    void createFilm() throws Exception {
        api = new ApiClient(port);
        film = api.create("/films", "{\"title\":\"Noaptea în oraș\",\"budgetCap\":500}");
        intro = api.create("/films/" + film + "/scenes", "{\"title\":\"Intro\",\"description\":\"Night\"}");
        wide = api.create("/scenes/" + intro + "/shots", "{\"title\":\"Wide\",\"durationSec\":5}");
        close = api.create("/scenes/" + intro + "/shots", "{\"title\":\"Close\",\"durationSec\":3}");
    }

    @AfterEach
    void deleteFilms() throws Exception {
        api.deleteCreatedFilms();
    }

    private long prop(String title, int price, String type) throws Exception {
        return api.create("/films/" + film + "/props",
                "{\"title\":\"" + title + "\",\"price\":" + price + ",\"type\":\"" + type + "\"}");
    }

    private long actor(String name) throws Exception {
        return api.create("/films/" + film + "/cast", "{\"name\":\"" + name + "\"}");
    }

    private String propMarker(long prop, int x) {
        return "{\"x\":" + x + ",\"y\":10,\"propId\":" + prop + "}";
    }

    @Test
    @DisplayName("R1: the whole film can be built and viewed as a tree")
    void buildAndViewTheTree() throws Exception {
        api.create("/shots/" + wide + "/directions", "{\"text\":\"Rain falls.\"}");
        api.create("/shots/" + wide + "/dialogue", "{\"text\":\"Unde ești?\"}");

        Reply tree = api.get("/films/" + film);
        assertEquals("Noaptea în oraș", tree.read("$.title"));
        assertEquals("Intro", tree.read("$.scenes[0].title"));
        assertEquals("Wide", tree.read("$.scenes[0].shots[0].title"));
        assertEquals("Close", tree.read("$.scenes[0].shots[1].title"));
        assertEquals("Rain falls.", tree.read("$.scenes[0].shots[0].texts[0].text"));
        assertEquals("Unde ești?", tree.read("$.scenes[0].shots[0].texts[1].text"));
    }

    @Test
    @DisplayName("R2: deleting a node deletes everything under it and nothing else")
    void deleteAtEveryLevel() throws Exception {
        long text = api.create("/shots/" + wide + "/directions", "{\"text\":\"Rain falls.\"}");
        api.delete("/texts/" + text);
        assertEquals(0, api.get("/shots/" + wide).size("$.texts"));

        api.delete("/shots/" + wide);
        assertEquals(404, api.send("GET", "/shots/" + wide, null).status());
        assertEquals("Close", api.get("/films/" + film).read("$.scenes[0].shots[0].title"));

        api.delete("/scenes/" + intro);
        assertEquals(404, api.send("GET", "/shots/" + close, null).status());
        assertEquals(0, api.get("/films/" + film).size("$.scenes"));

        api.delete("/films/" + film);
        assertEquals(404, api.send("GET", "/films/" + film, null).status());
    }

    @Test
    @DisplayName("R3: a prop in use cannot be deleted until its markers are removed")
    void propInUseIsProtected() throws Exception {
        long car = prop("Car", 200, "PROP");
        long marker = api.create("/shots/" + wide + "/markers", propMarker(car, 10));

        Reply refused = api.send("DELETE", "/props/" + car, null);
        assertEquals(409, refused.status());
        assertEquals("Scene 'Intro', shot 'Wide'", refused.read("$.usedIn[0]"));

        api.delete("/markers/" + marker);
        api.delete("/props/" + car);
        assertEquals(0, api.get("/films/" + film + "/props").size("$"));
    }

    @Test
    @DisplayName("R4: a drawing is saved exactly, replaced and deleted")
    void drawing() throws Exception {
        byte[] grid = new byte[1800];
        for (int i = 0; i < grid.length; i++) {
            grid[i] = (byte) (i * 31);
        }
        String bits = Base64.getEncoder().encodeToString(grid);
        String empty = Base64.getEncoder().encodeToString(new byte[1800]);
        String url = "/shots/" + wide + "/sketch";

        assertEquals(200, api.send("PUT", url, "{\"bits\":\"" + bits + "\"}").status());
        assertEquals(bits, api.get(url).read("$.bits"));
        assertEquals(200, api.send("PUT", url, "{\"bits\":\"" + empty + "\"}").status());
        assertEquals(0, api.get(url).number("$.blackCells"));
        api.delete(url);
        assertEquals(404, api.send("GET", url, null).status());
    }

    @Test
    @DisplayName("R5: the budget counts the most copies needed in one shot and respects the cap")
    void budget() throws Exception {
        long car = prop("Car", 200, "PROP");
        api.create("/shots/" + wide + "/markers", propMarker(car, 10));
        api.create("/shots/" + wide + "/markers", propMarker(car, 20));
        api.create("/shots/" + close + "/markers", propMarker(car, 10));

        Reply summary = api.get("/films/" + film + "/summary");
        assertEquals(2, summary.number("$.budget.props[0].quantity"));
        assertEquals(400, summary.number("$.budget.total"));

        Reply refused = api.send("POST", "/shots/" + wide + "/markers", propMarker(car, 30));
        assertEquals(400, refused.status());
        assertEquals("Budget cap 500.00 exceeded: total would be 600.00", refused.read("$.error"));
        assertEquals(400, api.get("/films/" + film + "/summary").number("$.budget.total"));
    }

    @Test
    @DisplayName("R6: the summary shows the duration and where each actor appears")
    void runtimeAndCast() throws Exception {
        long ana = actor("Ana");
        api.create("/shots/" + wide + "/dialogue", "{\"text\":\"Hello\",\"castMemberId\":" + ana + "}");
        api.create("/shots/" + close + "/markers", "{\"x\":1,\"y\":1,\"castMemberId\":" + ana + "}");

        Reply summary = api.get("/films/" + film + "/summary");
        assertEquals(8, summary.number("$.runtime.totalSec"));
        assertEquals("Ana", summary.read("$.cast[0].name"));
        assertEquals(1, summary.number("$.cast[0].lines"));
        assertEquals(2, summary.number("$.cast[0].shots"));
        assertEquals("Intro", summary.read("$.cast[0].scenes[0]"));
    }

    @Test
    @DisplayName("R7: the storyboard shows all frames in order, numbered across scenes")
    void storyboard() throws Exception {
        long last = api.create("/films/" + film + "/scenes", "{\"title\":\"Final\"}");
        api.create("/scenes/" + last + "/shots", "{\"title\":\"Sunrise\",\"durationSec\":4}");

        Reply board = api.get("/films/" + film + "/storyboard");
        assertEquals(3, board.number("$.totalFrames"));
        assertEquals("Sunrise", board.read("$.scenes[1].frames[0].title"));
        assertEquals(3, board.number("$.scenes[1].frames[0].number"));
        assertEquals(1, board.number("$.scenes[1].frames[0].numberInScene"));
    }

    @Test
    @DisplayName("R8: an exported film can be imported as an independent copy")
    void exportAndImport() throws Exception {
        long car = prop("Car", 200, "PROP");
        api.create("/shots/" + wide + "/markers", propMarker(car, 10));
        String exported = api.get("/films/" + film + "/export").body();
        long copy = api.create("/films/import", exported);

        api.delete("/films/" + film);
        Reply tree = api.get("/films/" + copy);
        assertEquals("Noaptea în oraș", tree.read("$.title"));
        assertEquals("Car", tree.read("$.scenes[0].shots[0].markers[0].propTitle"));
        assertEquals(200, api.get("/films/" + copy + "/summary").number("$.budget.total"));
    }

    @Test
    @DisplayName("R9: an open page is told when the data changes")
    void liveUpdates() throws Exception {
        int before = subject.observerCount();
        CompletableFuture<HttpResponse<InputStream>> stream = api.http().sendAsync(
                HttpRequest.newBuilder(api.uri("/events")).build(), HttpResponse.BodyHandlers.ofInputStream());
        for (int i = 0; i < 100 && subject.observerCount() == before; i++) {
            Thread.sleep(50);
        }
        assertEquals(before + 1, subject.observerCount());

        api.create("/films/" + film + "/scenes", "{\"title\":\"Final\"}");
        String event = CompletableFuture.supplyAsync(() -> firstData(stream.join().body())).get(10, TimeUnit.SECONDS);
        assertEquals("data:AddSceneCommand", event);
        stream.join().body().close();
    }

    private String firstData(InputStream body) {
        return new BufferedReader(new InputStreamReader(body, StandardCharsets.UTF_8)).lines()
                .filter(line -> line.startsWith("data:"))
                .findFirst()
                .orElse("");
    }

    @Test
    @DisplayName("R10: the web interface is served by the application")
    void webInterface() throws Exception {
        assertTrue(api.get("/").body().contains("Storyboard Studio"));
        for (String file : List.of("/app.js", "/grid.js", "/icons.js", "/style.css")) {
            assertTrue(api.get(file).body().length() > 100);
        }
    }
}
