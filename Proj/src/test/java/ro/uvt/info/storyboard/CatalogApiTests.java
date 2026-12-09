package ro.uvt.info.storyboard;

import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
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
class CatalogApiTests {

    @Autowired
    private WebApplicationContext webContext;

    @PersistenceContext
    private EntityManager entityManager;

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

    private void postExpecting(String url, String json, int expectedStatus) throws Exception {
        mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().is(expectedStatus));
    }

    private long createFilm() throws Exception {
        return postForId("/films", "{\"title\":\"Film\"}");
    }

    private long createShot(long filmId) throws Exception {
        long sceneId = postForId("/films/" + filmId + "/scenes", "{\"title\":\"Intro\"}");
        return postForId("/scenes/" + sceneId + "/shots", "{\"title\":\"Wide\",\"durationSec\":5}");
    }

    private long createCastMember(long filmId, String name) throws Exception {
        return postForId("/films/" + filmId + "/cast", "{\"name\":\"" + name + "\"}");
    }

    private String prop(String title, String price, String type) {
        return "{\"title\":\"" + title + "\",\"details\":\"red\",\"price\":" + price + ",\"type\":\"" + type + "\"}";
    }

    @Test
    void addPropReturnsAllFields() throws Exception {
        long filmId = createFilm();
        mvc.perform(post("/films/" + filmId + "/props")
                        .contentType(MediaType.APPLICATION_JSON).content(prop("Car", "200", "PROP")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title").value("Car"))
                .andExpect(jsonPath("$.details").value("red"))
                .andExpect(jsonPath("$.price").value(200))
                .andExpect(jsonPath("$.type").value("PROP"));
    }

    @Test
    void addBackgroundProp() throws Exception {
        long filmId = createFilm();
        mvc.perform(post("/films/" + filmId + "/props")
                        .contentType(MediaType.APPLICATION_JSON).content(prop("Street", "0", "BACKGROUND")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("BACKGROUND"));
    }

    @Test
    void listPropsReturnsOnlyThisFilmsPropsInCreationOrder() throws Exception {
        long filmId = createFilm();
        long otherFilmId = createFilm();
        postForId("/films/" + filmId + "/props", prop("Car", "200", "PROP"));
        postForId("/films/" + filmId + "/props", prop("Lamp", "15.50", "PROP"));
        postForId("/films/" + otherFilmId + "/props", prop("Boat", "900", "PROP"));

        mvc.perform(get("/films/" + filmId + "/props"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].title").value("Car"))
                .andExpect(jsonPath("$[1].title").value("Lamp"));
    }

    @Test
    void propWithBlankTitleIsRejected() throws Exception {
        postExpecting("/films/" + createFilm() + "/props", prop(" ", "10", "PROP"), 400);
    }

    @Test
    void propWithNegativePriceIsRejected() throws Exception {
        postExpecting("/films/" + createFilm() + "/props", prop("Car", "-1", "PROP"), 400);
    }

    @Test
    void propWithoutPriceIsRejected() throws Exception {
        postExpecting("/films/" + createFilm() + "/props", "{\"title\":\"Car\",\"type\":\"PROP\"}", 400);
    }

    @Test
    void propWithoutTypeIsRejected() throws Exception {
        postExpecting("/films/" + createFilm() + "/props", "{\"title\":\"Car\",\"price\":10}", 400);
    }

    @Test
    void propWithUnknownTypeIsRejected() throws Exception {
        postExpecting("/films/" + createFilm() + "/props", prop("Car", "10", "VEHICLE"), 400);
    }

    @Test
    void propForUnknownFilmIsNotFound() throws Exception {
        postExpecting("/films/-1/props", prop("Car", "10", "PROP"), 404);
    }

    @Test
    void deletePropRemovesItFromList() throws Exception {
        long filmId = createFilm();
        long propId = postForId("/films/" + filmId + "/props", prop("Car", "200", "PROP"));

        mvc.perform(delete("/props/" + propId)).andExpect(status().isNoContent());
        mvc.perform(get("/films/" + filmId + "/props")).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void deleteUnknownPropIsNotFound() throws Exception {
        mvc.perform(delete("/props/-1")).andExpect(status().isNotFound());
    }

    @Test
    void addAndListCastMembers() throws Exception {
        long filmId = createFilm();
        createCastMember(filmId, "Ana");
        createCastMember(filmId, "Mihai");

        mvc.perform(get("/films/" + filmId + "/cast"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Ana"))
                .andExpect(jsonPath("$[1].name").value("Mihai"));
    }

    @Test
    void castMemberWithBlankNameIsRejected() throws Exception {
        postExpecting("/films/" + createFilm() + "/cast", "{\"name\":\"\"}", 400);
    }

    @Test
    void dialogueCanBeAttributedToCastMember() throws Exception {
        long filmId = createFilm();
        long shotId = createShot(filmId);
        long anaId = createCastMember(filmId, "Ana");

        mvc.perform(post("/shots/" + shotId + "/dialogue").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Hello\",\"castMemberId\":" + anaId + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.castMemberId").value(anaId))
                .andExpect(jsonPath("$.castMemberName").value("Ana"));

        mvc.perform(get("/films/" + filmId))
                .andExpect(jsonPath("$.scenes[0].shots[0].texts[0].castMemberName").value("Ana"));
    }

    @Test
    void dialogueWithoutCastMemberStillWorks() throws Exception {
        long shotId = createShot(createFilm());
        mvc.perform(post("/shots/" + shotId + "/dialogue").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Hello\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.castMemberId").doesNotExist());
    }

    @Test
    void dialogueWithCastMemberFromOtherFilmIsRejected() throws Exception {
        long shotId = createShot(createFilm());
        long strangerId = createCastMember(createFilm(), "Stranger");
        postExpecting("/shots/" + shotId + "/dialogue",
                "{\"text\":\"Hello\",\"castMemberId\":" + strangerId + "}", 400);
    }

    @Test
    void dialogueWithUnknownCastMemberIsNotFound() throws Exception {
        long shotId = createShot(createFilm());
        postExpecting("/shots/" + shotId + "/dialogue", "{\"text\":\"Hello\",\"castMemberId\":-1}", 404);
    }

    @Test
    void deleteUnusedCastMember() throws Exception {
        long filmId = createFilm();
        long anaId = createCastMember(filmId, "Ana");

        mvc.perform(delete("/cast/" + anaId)).andExpect(status().isNoContent());
        mvc.perform(get("/films/" + filmId + "/cast")).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void deleteCastMemberUsedInDialogueIsConflict() throws Exception {
        long filmId = createFilm();
        long shotId = createShot(filmId);
        long anaId = createCastMember(filmId, "Ana");
        postForId("/shots/" + shotId + "/dialogue", "{\"text\":\"Hello\",\"castMemberId\":" + anaId + "}");

        mvc.perform(delete("/cast/" + anaId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.usedIn[0]").value("Scene 'Intro', shot 'Wide': Hello"));
    }

    @Test
    void castMemberCanBeDeletedAfterItsLinesAreDeleted() throws Exception {
        long filmId = createFilm();
        long shotId = createShot(filmId);
        long anaId = createCastMember(filmId, "Ana");
        long lineId = postForId("/shots/" + shotId + "/dialogue",
                "{\"text\":\"Hello\",\"castMemberId\":" + anaId + "}");

        mvc.perform(delete("/texts/" + lineId)).andExpect(status().isNoContent());
        entityManager.flush();
        mvc.perform(delete("/cast/" + anaId)).andExpect(status().isNoContent());
    }

    @Test
    void deleteFilmWithAttributedDialogueAndCatalog() throws Exception {
        long filmId = createFilm();
        long shotId = createShot(filmId);
        long anaId = createCastMember(filmId, "Ana");
        postForId("/films/" + filmId + "/props", prop("Car", "200", "PROP"));
        postForId("/shots/" + shotId + "/dialogue", "{\"text\":\"Hello\",\"castMemberId\":" + anaId + "}");
        entityManager.flush();

        mvc.perform(delete("/films/" + filmId)).andExpect(status().isNoContent());
        entityManager.flush();
        mvc.perform(get("/films/" + filmId + "/props")).andExpect(status().isNotFound());
    }
}
