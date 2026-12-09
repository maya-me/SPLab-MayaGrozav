package ro.uvt.info.storyboard;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.Base64;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class FilmExportApiTests {

    @Autowired
    private WebApplicationContext webContext;

    private MockMvc mvc;
    private long filmId;
    private String bits;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(webContext).build();
    }

    private long postForId(String url, String json) throws Exception {
        MvcResult result = mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn();
        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    private void buildFilm() throws Exception {
        filmId = postForId("/films", "{\"title\":\"Noaptea\",\"description\":\"Scurt\",\"budgetCap\":1000}");
        long carId = postForId("/films/" + filmId + "/props", "{\"title\":\"Car\",\"price\":200,\"type\":\"PROP\"}");
        long anaId = postForId("/films/" + filmId + "/cast", "{\"name\":\"Ana\"}");
        long sceneId = postForId("/films/" + filmId + "/scenes", "{\"title\":\"Intro\",\"description\":\"Night\"}");
        long wideId = postForId("/scenes/" + sceneId + "/shots", "{\"title\":\"Wide\",\"durationSec\":5}");
        postForId("/scenes/" + sceneId + "/shots", "{\"title\":\"Close\",\"durationSec\":3}");
        postForId("/shots/" + wideId + "/directions", "{\"text\":\"Rain.\"}");
        postForId("/shots/" + wideId + "/dialogue", "{\"text\":\"Hello\",\"castMemberId\":" + anaId + "}");
        postForId("/shots/" + wideId + "/markers", "{\"x\":10,\"y\":12,\"propId\":" + carId + "}");
        postForId("/shots/" + wideId + "/markers", "{\"x\":30,\"y\":40,\"castMemberId\":" + anaId + "}");
        byte[] grid = new byte[1800];
        grid[0] = (byte) 0x80;
        bits = Base64.getEncoder().encodeToString(grid);
        mvc.perform(put("/shots/" + wideId + "/sketch").contentType(MediaType.APPLICATION_JSON)
                .content("{\"bits\":\"" + bits + "\"}")).andExpect(status().isOk());
    }

    private String exportJson() throws Exception {
        return mvc.perform(get("/films/" + filmId + "/export"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void exportContainsTheWholeFilm() throws Exception {
        buildFilm();
        mvc.perform(get("/films/" + filmId + "/export"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("film-" + filmId + ".json")))
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.title").value("Noaptea"))
                .andExpect(jsonPath("$.props[0].key").value(1))
                .andExpect(jsonPath("$.props[0].title").value("Car"))
                .andExpect(jsonPath("$.cast[0].name").value("Ana"))
                .andExpect(jsonPath("$.scenes[0].shots.length()").value(2))
                .andExpect(jsonPath("$.scenes[0].shots[0].sketchBits").value(bits))
                .andExpect(jsonPath("$.scenes[0].shots[0].texts[1].castKey").value(1))
                .andExpect(jsonPath("$.scenes[0].shots[0].markers[0].propKey").value(1))
                .andExpect(jsonPath("$.scenes[0].shots[0].markers[1].castKey").value(1));
    }

    @Test
    void importedCopyHasTheSameContent() throws Exception {
        buildFilm();
        long copyId = postForId("/films/import", exportJson());

        mvc.perform(get("/films/" + copyId))
                .andExpect(jsonPath("$.title").value("Noaptea"))
                .andExpect(jsonPath("$.budgetCap").value(1000))
                .andExpect(jsonPath("$.scenes[0].title").value("Intro"))
                .andExpect(jsonPath("$.scenes[0].shots[0].title").value("Wide"))
                .andExpect(jsonPath("$.scenes[0].shots[0].hasSketch").value(true))
                .andExpect(jsonPath("$.scenes[0].shots[0].texts[0].text").value("Rain."))
                .andExpect(jsonPath("$.scenes[0].shots[0].texts[1].castMemberName").value("Ana"))
                .andExpect(jsonPath("$.scenes[0].shots[0].markers[0].propTitle").value("Car"))
                .andExpect(jsonPath("$.scenes[0].shots[0].markers[1].castMemberName").value("Ana"))
                .andExpect(jsonPath("$.scenes[0].shots[1].title").value("Close"));
        mvc.perform(get("/films/" + copyId + "/summary"))
                .andExpect(jsonPath("$.budget.total").value(200.0))
                .andExpect(jsonPath("$.runtime.totalSec").value(8));
    }

    @Test
    void importedCopyIsIndependentOfTheOriginal() throws Exception {
        buildFilm();
        long copyId = postForId("/films/import", exportJson());
        mvc.perform(get("/films/" + copyId + "/props"))
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/films/" + filmId + "/props"))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void importWithUnknownCastKeyIsRejected() throws Exception {
        String json = "{\"version\":1,\"title\":\"X\",\"props\":[],\"cast\":[],\"scenes\":[{\"title\":\"S\",\"shots\":"
                + "[{\"title\":\"A\",\"durationSec\":2,\"texts\":[{\"type\":\"DIALOGUE\",\"text\":\"Hi\",\"castKey\":7}],"
                + "\"markers\":[]}]}]}";
        mvc.perform(post("/films/import").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("unknown cast key 7"));
    }

    @Test
    void importWithoutTitleIsRejected() throws Exception {
        mvc.perform(post("/films/import").contentType(MediaType.APPLICATION_JSON).content("{\"version\":1}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void importWithMarkerOutsideGridIsRejected() throws Exception {
        String json = "{\"version\":1,\"title\":\"X\",\"props\":[{\"key\":1,\"title\":\"Car\",\"price\":1,\"type\":\"PROP\"}],"
                + "\"cast\":[],\"scenes\":[{\"title\":\"S\",\"shots\":[{\"title\":\"A\",\"durationSec\":2,\"texts\":[],"
                + "\"markers\":[{\"x\":200,\"y\":1,\"propKey\":1}]}]}]}";
        mvc.perform(post("/films/import").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest());
    }

    @Test
    void exportOfUnknownFilmIsNotFound() throws Exception {
        mvc.perform(get("/films/-1/export")).andExpect(status().isNotFound());
    }
}
