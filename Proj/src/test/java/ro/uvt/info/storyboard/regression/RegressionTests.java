package ro.uvt.info.storyboard.regression;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Tag("regression")
class RegressionTests {

    @Autowired
    private WebApplicationContext webContext;

    @Autowired
    private ObjectMapper mapper;

    private final List<Long> createdFilms = new ArrayList<>();
    private MockMvc mvc;
    private Snapshots snapshots;

    private long filmId;
    private long carId;
    private long streetId;
    private long anaId;
    private long introId;
    private long wideId;
    private long closeId;
    private long wideDialogueId;
    private long wideCarMarkerId;

    @BeforeEach
    void buildFilm() throws Exception {
        mvc = MockMvcBuilders.webAppContextSetup(webContext).build();
        snapshots = new Snapshots(mapper);

        filmId = createFilm("{\"title\":\"Noaptea în oraș\",\"description\":\"Scurtmetraj\",\"budgetCap\":1000.50}");
        carId = create("/films/" + filmId + "/props",
                "{\"title\":\"Mașină\",\"details\":\"Roșie\",\"price\":199.99,\"type\":\"PROP\"}");
        long lampId = create("/films/" + filmId + "/props", "{\"title\":\"Lamp\",\"price\":25,\"type\":\"PROP\"}");
        streetId = create("/films/" + filmId + "/props", "{\"title\":\"Street\",\"price\":300,\"type\":\"BACKGROUND\"}");
        create("/films/" + filmId + "/props", "{\"title\":\"Unused\",\"price\":10,\"type\":\"PROP\"}");
        anaId = create("/films/" + filmId + "/cast", "{\"name\":\"Ana\"}");
        long mihaiId = create("/films/" + filmId + "/cast", "{\"name\":\"Mihai\"}");

        introId = create("/films/" + filmId + "/scenes", "{\"title\":\"Intro\",\"description\":\"Night\"}");
        long finalId = create("/films/" + filmId + "/scenes", "{\"title\":\"Final\"}");
        wideId = create("/scenes/" + introId + "/shots", "{\"title\":\"Wide\",\"durationSec\":5}");
        closeId = create("/scenes/" + introId + "/shots", "{\"title\":\"Close\",\"durationSec\":3}");
        long insertId = create("/scenes/" + introId + "/shots", "{\"title\":\"Insert\",\"durationSec\":2}");
        long lastId = create("/scenes/" + finalId + "/shots", "{\"title\":\"Last\",\"durationSec\":60}");

        create("/shots/" + wideId + "/directions", "{\"text\":\"Rain falls.\"}");
        wideDialogueId = create("/shots/" + wideId + "/dialogue",
                "{\"text\":\"Unde ești?\",\"castMemberId\":" + anaId + "}");
        create("/shots/" + wideId + "/dialogue", "{\"text\":\"Off screen\"}");
        create("/shots/" + closeId + "/dialogue", "{\"text\":\"Aici.\",\"castMemberId\":" + mihaiId + "}");
        create("/shots/" + lastId + "/dialogue", "{\"text\":\"Gata.\",\"castMemberId\":" + anaId + "}");

        create("/shots/" + wideId + "/markers", "{\"x\":80,\"y\":45,\"propId\":" + streetId + "}");
        wideCarMarkerId = create("/shots/" + wideId + "/markers", "{\"x\":10,\"y\":12,\"propId\":" + carId + "}");
        create("/shots/" + wideId + "/markers", "{\"x\":20,\"y\":12,\"propId\":" + carId + "}");
        create("/shots/" + wideId + "/markers", "{\"x\":159,\"y\":89,\"castMemberId\":" + anaId + "}");
        create("/shots/" + closeId + "/markers", "{\"x\":0,\"y\":0,\"propId\":" + lampId + "}");
        create("/shots/" + insertId + "/markers", "{\"x\":5,\"y\":5,\"propId\":" + carId + "}");

        byte[] grid = new byte[1800];
        grid[0] = (byte) 0x80;
        grid[1799] = 0x01;
        mvc.perform(put("/shots/" + wideId + "/sketch").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bits\":\"" + Base64.getEncoder().encodeToString(grid) + "\"}"))
                .andExpect(status().isOk());
    }

    @AfterEach
    void deleteCreatedFilms() throws Exception {
        for (Long id : createdFilms) {
            mvc.perform(delete("/films/" + id));
        }
    }

    private String send(MockHttpServletRequestBuilder request, int expectedStatus) throws Exception {
        return mvc.perform(request).andExpect(status().is(expectedStatus))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private String read(String url) throws Exception {
        return send(get(url), 200);
    }

    private String postJson(String url, String json, int expectedStatus) throws Exception {
        return send(post(url).contentType(MediaType.APPLICATION_JSON).content(json), expectedStatus);
    }

    private long create(String url, String json) throws Exception {
        Number id = JsonPath.read(postJson(url, json, 201), "$.id");
        return id.longValue();
    }

    private long createFilm(String json) throws Exception {
        long id = create("/films", json);
        createdFilms.add(id);
        return id;
    }

    @Test
    void filmTree() throws Exception {
        snapshots.check("film-tree", read("/films/" + filmId));
    }

    @Test
    void sceneAndShot() throws Exception {
        snapshots.check("scene", read("/scenes/" + introId));
        snapshots.check("shot", read("/shots/" + wideId));
    }

    @Test
    void catalog() throws Exception {
        snapshots.check("props", read("/films/" + filmId + "/props"));
        snapshots.check("cast", read("/films/" + filmId + "/cast"));
    }

    @Test
    void sketchAndMarkers() throws Exception {
        snapshots.check("sketch", read("/shots/" + wideId + "/sketch"));
        snapshots.check("markers", read("/shots/" + wideId + "/markers"));
    }

    @Test
    void summary() throws Exception {
        snapshots.check("summary", read("/films/" + filmId + "/summary"));
    }

    @Test
    void storyboard() throws Exception {
        snapshots.check("storyboard", read("/films/" + filmId + "/storyboard"));
    }

    @Test
    void exportedFilm() throws Exception {
        snapshots.check("export", read("/films/" + filmId + "/export"));
    }

    @Test
    void importedCopyExportsTheSameFilm() throws Exception {
        String original = read("/films/" + filmId + "/export");
        Number copyId = JsonPath.read(postJson("/films/import", original, 201), "$.id");
        createdFilms.add(copyId.longValue());
        snapshots.check("export", read("/films/" + copyId + "/export"));
    }

    @Test
    void treeAfterDeletes() throws Exception {
        send(delete("/shots/" + closeId), 204);
        send(delete("/texts/" + wideDialogueId), 204);
        send(delete("/markers/" + wideCarMarkerId), 204);
        send(delete("/shots/" + wideId + "/sketch"), 204);
        snapshots.check("storyboard-after-deletes", read("/films/" + filmId + "/storyboard"));
        snapshots.check("summary-after-deletes", read("/films/" + filmId + "/summary"));
    }

    @Test
    void itemsInUseCannotBeDeleted() throws Exception {
        snapshots.check("conflict-prop", send(delete("/props/" + carId), 409));
        snapshots.check("conflict-cast", send(delete("/cast/" + anaId), 409));
        snapshots.check("film-tree", read("/films/" + filmId));
    }

    @Test
    void rejectedMarkersChangeNothing() throws Exception {
        String url = "/shots/" + wideId + "/markers";
        long tankId = create("/films/" + filmId + "/props", "{\"title\":\"Tank\",\"price\":900,\"type\":\"PROP\"}");
        snapshots.check("error-budget", postJson(url, "{\"x\":1,\"y\":1,\"propId\":" + tankId + "}", 400));
        snapshots.check("error-background", postJson(url, "{\"x\":1,\"y\":1,\"propId\":" + streetId + "}", 400));
        snapshots.check("error-outside-grid", postJson(url, "{\"x\":160,\"y\":1,\"propId\":" + carId + "}", 400));
        snapshots.check("markers", read(url));
    }

    @Test
    void failedImportSavesNothing() throws Exception {
        int before = JsonPath.<List<Object>>read(read("/films"), "$").size();
        snapshots.check("error-import", postJson("/films/import",
                "{\"version\":1,\"title\":\"Broken\",\"scenes\":[{\"title\":\"S\",\"shots\":[{\"title\":\"A\","
                        + "\"durationSec\":2,\"texts\":[{\"type\":\"DIALOGUE\",\"text\":\"Hi\",\"castKey\":7}]}]}]}", 400));
        int after = JsonPath.<List<Object>>read(read("/films"), "$").size();
        assertEquals(before, after);
    }

    @Test
    void missingItems() throws Exception {
        snapshots.check("missing-film", send(get("/films/-1"), 404));
        snapshots.check("missing-shot", send(get("/shots/-1"), 404));
        snapshots.check("missing-sketch", send(get("/shots/" + closeId + "/sketch"), 404));
    }
}
