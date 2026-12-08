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

    @Test
    void createFilmReturnsId() throws Exception {
        createFilm();
    }

    @Test
    void createSceneReturnsId() throws Exception {
        createScene(createFilm());
    }

    @Test
    void addDirectionReturnsIdTypeAndText() throws Exception {
        long sceneId = createScene(createFilm());
        mvc.perform(post("/scenes/" + sceneId + "/directions")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"Rain.\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.type").value("DIRECTION"))
                .andExpect(jsonPath("$.text").value("Rain."));
    }

    @Test
    void addDialogueReturnsIdTypeAndText() throws Exception {
        long sceneId = createScene(createFilm());
        mvc.perform(post("/scenes/" + sceneId + "/dialogue")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"Hello\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.type").value("DIALOGUE"))
                .andExpect(jsonPath("$.text").value("Hello"));
    }

    @Test
    void addShotReturnsIdTypeAndDuration() throws Exception {
        long sceneId = createScene(createFilm());
        mvc.perform(post("/scenes/" + sceneId + "/shots")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Wide\",\"durationSec\":5}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.type").value("SHOT"))
                .andExpect(jsonPath("$.durationSec").value(5));
    }

    @Test
    void filmTreeListsElementsInOrder() throws Exception {
        long filmId = createFilm();
        long sceneId = createScene(filmId);
        postForId("/scenes/" + sceneId + "/directions", "{\"text\":\"Rain.\"}");
        postForId("/scenes/" + sceneId + "/dialogue", "{\"text\":\"Hello\"}");
        postForId("/scenes/" + sceneId + "/shots", "{\"title\":\"Wide\",\"durationSec\":5}");

        mvc.perform(get("/films/" + filmId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Film"))
                .andExpect(jsonPath("$.scenes[0].title").value("Intro"))
                .andExpect(jsonPath("$.scenes[0].elements[0].type").value("DIRECTION"))
                .andExpect(jsonPath("$.scenes[0].elements[1].type").value("DIALOGUE"))
                .andExpect(jsonPath("$.scenes[0].elements[2].type").value("SHOT"));
    }

    @Test
    void getSceneReturnsItsElements() throws Exception {
        long sceneId = createScene(createFilm());
        postForId("/scenes/" + sceneId + "/directions", "{\"text\":\"Rain.\"}");

        mvc.perform(get("/scenes/" + sceneId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(sceneId))
                .andExpect(jsonPath("$.elements.length()").value(1));
    }

    @Test
    void listFilmsContainsCreatedFilm() throws Exception {
        long filmId = createFilm();
        mvc.perform(get("/films"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + filmId + ")].title").value("Film"));
    }

    @Test
    void deleteElementRemovesItFromTree() throws Exception {
        long filmId = createFilm();
        long sceneId = createScene(filmId);
        postForId("/scenes/" + sceneId + "/directions", "{\"text\":\"Rain.\"}");
        long lineId = postForId("/scenes/" + sceneId + "/dialogue", "{\"text\":\"Hello\"}");

        mvc.perform(delete("/elements/" + lineId)).andExpect(status().isNoContent());
        mvc.perform(get("/films/" + filmId))
                .andExpect(jsonPath("$.scenes[0].elements.length()").value(1))
                .andExpect(jsonPath("$.scenes[0].elements[0].type").value("DIRECTION"));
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
    void unknownSceneReturns404() throws Exception {
        mvc.perform(post("/scenes/-1/directions")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"Rain.\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteUnknownElementReturns404() throws Exception {
        mvc.perform(delete("/elements/-1")).andExpect(status().isNotFound());
    }

    @Test
    void blankFilmTitleReturns400() throws Exception {
        mvc.perform(post("/films").contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("title must not be empty"));
    }

    @Test
    void zeroShotDurationReturns400() throws Exception {
        long sceneId = createScene(createFilm());
        mvc.perform(post("/scenes/" + sceneId + "/shots")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Wide\",\"durationSec\":0}"))
                .andExpect(status().isBadRequest());
    }
}
