package ro.uvt.info.storyboard.acceptance;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import ro.uvt.info.storyboard.acceptance.ApiClient.Reply;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:acceptance-test;DB_CLOSE_DELAY=-1",
        "server.shutdown=immediate"
})
@Tag("validation")
class InvalidDataTests {

    @Value("${local.server.port}")
    private int port;

    private ApiClient api;
    private long film;
    private long scene;
    private long shot;

    @BeforeEach
    void createFilm() throws Exception {
        api = new ApiClient(port);
        film = api.create("/films", "{\"title\":\"Film\"}");
        scene = api.create("/films/" + film + "/scenes", "{\"title\":\"Intro\"}");
        shot = api.create("/scenes/" + scene + "/shots", "{\"title\":\"Wide\",\"durationSec\":5}");
    }

    @AfterEach
    void deleteFilms() throws Exception {
        api.deleteCreatedFilms();
    }

    private String url(String template) {
        return template.replace("{film}", "" + film).replace("{scene}", "" + scene).replace("{shot}", "" + shot);
    }

    private static String text(int length) {
        return "a".repeat(length);
    }

    static Stream<Arguments> rejectedData() {
        return Stream.of(
                Arguments.of("film without title", "/films", "{\"title\":\" \"}",
                        "title must not be empty"),
                Arguments.of("film with long title", "/films", "{\"title\":\"" + text(256) + "\"}",
                        "title must have at most 255 characters"),
                Arguments.of("film with long description", "/films",
                        "{\"title\":\"A\",\"description\":\"" + text(2001) + "\"}",
                        "description must have at most 2000 characters"),
                Arguments.of("film with negative cap", "/films", "{\"title\":\"A\",\"budgetCap\":-1}",
                        "budgetCap must not be negative"),
                Arguments.of("film with huge cap", "/films", "{\"title\":\"A\",\"budgetCap\":10000000000}",
                        "budgetCap is too large"),
                Arguments.of("scene without title", "/films/{film}/scenes", "{}",
                        "title must not be empty"),
                Arguments.of("scene with long title", "/films/{film}/scenes", "{\"title\":\"" + text(256) + "\"}",
                        "title must have at most 255 characters"),
                Arguments.of("shot without title", "/scenes/{scene}/shots", "{\"title\":\"\",\"durationSec\":5}",
                        "title must not be empty"),
                Arguments.of("shot with zero duration", "/scenes/{scene}/shots",
                        "{\"title\":\"A\",\"durationSec\":0}", "durationSec must be positive"),
                Arguments.of("shot with negative duration", "/scenes/{scene}/shots",
                        "{\"title\":\"A\",\"durationSec\":-5}", "durationSec must be positive"),
                Arguments.of("empty stage direction", "/shots/{shot}/directions", "{\"text\":\"\"}",
                        "text must not be empty"),
                Arguments.of("long stage direction", "/shots/{shot}/directions",
                        "{\"text\":\"" + text(2001) + "\"}", "text must have at most 2000 characters"),
                Arguments.of("empty dialogue", "/shots/{shot}/dialogue", "{\"text\":\" \"}",
                        "text must not be empty"),
                Arguments.of("prop without price", "/films/{film}/props", "{\"title\":\"Car\",\"type\":\"PROP\"}",
                        "price must be zero or positive"),
                Arguments.of("prop with negative price", "/films/{film}/props",
                        "{\"title\":\"Car\",\"price\":-1,\"type\":\"PROP\"}", "price must be zero or positive"),
                Arguments.of("prop with huge price", "/films/{film}/props",
                        "{\"title\":\"Car\",\"price\":10000000000,\"type\":\"PROP\"}", "price is too large"),
                Arguments.of("prop without type", "/films/{film}/props", "{\"title\":\"Car\",\"price\":1}",
                        "type must be PROP or BACKGROUND"),
                Arguments.of("actor without name", "/films/{film}/cast", "{\"name\":\"\"}",
                        "name must not be empty"),
                Arguments.of("actor with long name", "/films/{film}/cast", "{\"name\":\"" + text(256) + "\"}",
                        "name must have at most 255 characters"),
                Arguments.of("marker without target", "/shots/{shot}/markers", "{\"x\":1,\"y\":1}",
                        "exactly one of propId or castMemberId must be set"),
                Arguments.of("marker without position", "/shots/{shot}/markers", "{\"propId\":1}",
                        "x and y are required"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("rejectedData")
    void invalidDataIsRejectedAndNothingIsSaved(String name, String path, String json, String message)
            throws Exception {
        String before = api.get("/films/" + film + "/export").body();
        int films = api.get("/films").size("$");

        Reply reply = api.send("POST", url(path), json);
        assertEquals(400, reply.status());
        assertEquals(message, reply.read("$.error"));
        assertEquals(before, api.get("/films/" + film + "/export").body());
        assertEquals(films, api.get("/films").size("$"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"title\":", "[]", "{\"title\":\"A\",\"budgetCap\":\"abc\"}"})
    void unreadableJsonIsRejected(String json) throws Exception {
        assertEquals(400, api.send("POST", "/films", json).status());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/films/-1", "/films/-1/summary", "/films/-1/storyboard", "/films/-1/export",
            "/films/-1/props", "/films/-1/cast", "/scenes/-1", "/shots/-1", "/shots/-1/sketch", "/shots/-1/markers"})
    void missingItemsAreNotFound(String path) throws Exception {
        assertEquals(404, api.send("GET", path, null).status());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/films/-1", "/scenes/-1", "/shots/-1", "/texts/-1", "/markers/-1", "/props/-1",
            "/cast/-1", "/shots/-1/sketch"})
    void missingItemsCannotBeDeleted(String path) throws Exception {
        assertEquals(404, api.send("DELETE", path, null).status());
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"x\":-1,\"y\":0", "\"x\":0,\"y\":-1", "\"x\":160,\"y\":0", "\"x\":0,\"y\":90"})
    void markersOutsideTheGridAreRejected(String position) throws Exception {
        long actor = api.create("/films/" + film + "/cast", "{\"name\":\"Ana\"}");
        String json = "{" + position + ",\"castMemberId\":" + actor + "}";
        assertEquals(400, api.send("POST", "/shots/" + shot + "/markers", json).status());
        assertEquals(0, api.get("/shots/" + shot + "/markers").size("$"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"x\":0,\"y\":0", "\"x\":159,\"y\":89"})
    void markersInTheCornersAreAccepted(String position) throws Exception {
        long actor = api.create("/films/" + film + "/cast", "{\"name\":\"Ana\"}");
        api.create("/shots/" + shot + "/markers", "{" + position + ",\"castMemberId\":" + actor + "}");
    }

    @Test
    void longestAllowedValuesAreAccepted() throws Exception {
        api.create("/films", "{\"title\":\"" + text(255) + "\",\"description\":\"" + text(2000)
                + "\",\"budgetCap\":9999999999.99}");
        api.create("/shots/" + shot + "/dialogue", "{\"text\":\"" + text(2000) + "\"}");
    }
}
