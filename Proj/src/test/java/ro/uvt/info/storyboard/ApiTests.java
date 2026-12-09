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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class ApiTests {

    @Autowired
    private WebApplicationContext webContext;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(webContext).build();
    }

    private long postForId(String url, String json) throws Exception {
        MvcResult result = mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andReturn();
        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    private long createFilm() throws Exception {
        return postForId("/films", "{\"title\":\"Film\",\"budgetCap\":5000}");
    }

    private long createScene(long filmId) throws Exception {
        return postForId("/films/" + filmId + "/scenes", "{\"title\":\"Intro\",\"description\":\"Night\"}");
    }

    private long createShot(long sceneId, String title) throws Exception {
        return postForId("/scenes/" + sceneId + "/shots", "{\"title\":\"" + title + "\",\"durationSec\":5}");
    }

    @Test
    void createFilmReturnsId() throws Exception {
        createFilm();
    }

    @Test
    void createSceneReturnsId() throws Exception {
        createScene(createFilm());
    }

    @Test
    void addShotReturnsIdTitleAndDuration() throws Exception {
        long sceneId = createScene(createFilm());
        mvc.perform(post("/scenes/" + sceneId + "/shots")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Wide\",\"durationSec\":5}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title").value("Wide"))
                .andExpect(jsonPath("$.durationSec").value(5))
                .andExpect(jsonPath("$.hasSketch").value(false))
                .andExpect(jsonPath("$.texts").isEmpty());
    }

    @Test
    void addDirectionToShotReturnsIdTypeAndText() throws Exception {
        long shotId = createShot(createScene(createFilm()), "Wide");
        mvc.perform(post("/shots/" + shotId + "/directions")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"Rain.\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.type").value("DIRECTION"))
                .andExpect(jsonPath("$.text").value("Rain."));
    }

    @Test
    void addDialogueToShotReturnsIdTypeAndText() throws Exception {
        long shotId = createShot(createScene(createFilm()), "Wide");
        mvc.perform(post("/shots/" + shotId + "/dialogue")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"Hello\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("DIALOGUE"))
                .andExpect(jsonPath("$.text").value("Hello"));
    }

    @Test
    void filmTreeShowsShotsWithTheirTextsInOrder() throws Exception {
        long filmId = createFilm();
        long sceneId = createScene(filmId);
        long wideId = createShot(sceneId, "Wide");
        createShot(sceneId, "Close");
        postForId("/shots/" + wideId + "/directions", "{\"text\":\"Rain.\"}");
        postForId("/shots/" + wideId + "/dialogue", "{\"text\":\"Hello\"}");

        mvc.perform(get("/films/" + filmId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Film"))
                .andExpect(jsonPath("$.scenes[0].title").value("Intro"))
                .andExpect(jsonPath("$.scenes[0].shots[0].title").value("Wide"))
                .andExpect(jsonPath("$.scenes[0].shots[1].title").value("Close"))
                .andExpect(jsonPath("$.scenes[0].shots[0].texts[0].type").value("DIRECTION"))
                .andExpect(jsonPath("$.scenes[0].shots[0].texts[1].type").value("DIALOGUE"))
                .andExpect(jsonPath("$.scenes[0].shots[1].texts").isEmpty());
    }

    @Test
    void getShotReturnsItsTexts() throws Exception {
        long shotId = createShot(createScene(createFilm()), "Wide");
        postForId("/shots/" + shotId + "/directions", "{\"text\":\"Rain.\"}");

        mvc.perform(get("/shots/" + shotId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(shotId))
                .andExpect(jsonPath("$.texts.length()").value(1));
    }

    @Test
    void getSceneReturnsItsShots() throws Exception {
        long sceneId = createScene(createFilm());
        createShot(sceneId, "Wide");

        mvc.perform(get("/scenes/" + sceneId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(sceneId))
                .andExpect(jsonPath("$.shots.length()").value(1));
    }

    @Test
    void listFilmsContainsCreatedFilm() throws Exception {
        long filmId = createFilm();
        mvc.perform(get("/films"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + filmId + ")].title").value("Film"));
    }

    @Test
    void deleteTextRemovesItFromShot() throws Exception {
        long shotId = createShot(createScene(createFilm()), "Wide");
        postForId("/shots/" + shotId + "/directions", "{\"text\":\"Rain.\"}");
        long lineId = postForId("/shots/" + shotId + "/dialogue", "{\"text\":\"Hello\"}");

        mvc.perform(delete("/texts/" + lineId)).andExpect(status().isNoContent());
        mvc.perform(get("/shots/" + shotId))
                .andExpect(jsonPath("$.texts.length()").value(1))
                .andExpect(jsonPath("$.texts[0].type").value("DIRECTION"));
    }

    @Test
    void deleteShotRemovesItFromScene() throws Exception {
        long filmId = createFilm();
        long sceneId = createScene(filmId);
        long shotId = createShot(sceneId, "Wide");
        postForId("/shots/" + shotId + "/dialogue", "{\"text\":\"Hello\"}");

        mvc.perform(delete("/shots/" + shotId)).andExpect(status().isNoContent());
        mvc.perform(get("/films/" + filmId)).andExpect(jsonPath("$.scenes[0].shots").isEmpty());
    }

    @Test
    void deleteSceneRemovesItFromFilm() throws Exception {
        long filmId = createFilm();
        long sceneId = createScene(filmId);

        mvc.perform(delete("/scenes/" + sceneId)).andExpect(status().isNoContent());
        mvc.perform(get("/films/" + filmId)).andExpect(jsonPath("$.scenes").isEmpty());
    }

    @Test
    void deleteFilmMakesItNotFound() throws Exception {
        long filmId = createFilm();

        mvc.perform(delete("/films/" + filmId)).andExpect(status().isNoContent());
        mvc.perform(get("/films/" + filmId)).andExpect(status().isNotFound());
    }

    @Test
    void unknownFilmReturns404WithMessage() throws Exception {
        mvc.perform(get("/films/-1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Film -1 not found"));
    }

    @Test
    void textOnUnknownShotReturns404() throws Exception {
        mvc.perform(post("/shots/-1/directions")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"Rain.\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteUnknownTextOrShotReturns404() throws Exception {
        mvc.perform(delete("/texts/-1")).andExpect(status().isNotFound());
        mvc.perform(delete("/shots/-1")).andExpect(status().isNotFound());
    }

    @Test
    void blankFilmTitleReturns400() throws Exception {
        mvc.perform(post("/films").contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("title must not be empty"));
    }

    @Test
    void blankTextReturns400() throws Exception {
        long shotId = createShot(createScene(createFilm()), "Wide");
        mvc.perform(post("/shots/" + shotId + "/directions")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"text\":\" \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void zeroShotDurationReturns400() throws Exception {
        long sceneId = createScene(createFilm());
        mvc.perform(post("/scenes/" + sceneId + "/shots")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Wide\",\"durationSec\":0}"))
                .andExpect(status().isBadRequest());
    }
}
