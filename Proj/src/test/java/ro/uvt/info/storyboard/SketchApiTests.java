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

import java.util.Base64;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class SketchApiTests {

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
                .andReturn();
        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    private long filmId;
    private long sceneId;

    private long createShot() throws Exception {
        filmId = postForId("/films", "{\"title\":\"Film\"}");
        sceneId = postForId("/films/" + filmId + "/scenes", "{\"title\":\"Intro\"}");
        return postForId("/scenes/" + sceneId + "/shots", "{\"title\":\"Wide\",\"durationSec\":5}");
    }

    private static String bitsWithBlackCells(int count) {
        byte[] bytes = new byte[1800];
        for (int i = 0; i < count; i++) {
            bytes[i / 8] |= (byte) (0x80 >> (i % 8));
        }
        return Base64.getEncoder().encodeToString(bytes);
    }

    private static String body(String bits) {
        return "{\"bits\":\"" + bits + "\"}";
    }

    @Test
    void saveSketchReturnsGridInfo() throws Exception {
        long shotId = createShot();
        String bits = bitsWithBlackCells(3);

        mvc.perform(put("/shots/" + shotId + "/sketch").contentType(MediaType.APPLICATION_JSON).content(body(bits)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shotId").value(shotId))
                .andExpect(jsonPath("$.width").value(160))
                .andExpect(jsonPath("$.height").value(90))
                .andExpect(jsonPath("$.blackCells").value(3))
                .andExpect(jsonPath("$.bits").value(bits));
    }

    @Test
    void savedSketchCanBeReadBack() throws Exception {
        long shotId = createShot();
        String bits = bitsWithBlackCells(10);
        mvc.perform(put("/shots/" + shotId + "/sketch").contentType(MediaType.APPLICATION_JSON).content(body(bits)));

        mvc.perform(get("/shots/" + shotId + "/sketch"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bits").value(bits))
                .andExpect(jsonPath("$.blackCells").value(10));
    }

    @Test
    void fullSketchSurvivesDatabaseReload() throws Exception {
        long shotId = createShot();
        String bits = bitsWithBlackCells(14400);
        mvc.perform(put("/shots/" + shotId + "/sketch").contentType(MediaType.APPLICATION_JSON).content(body(bits)))
                .andExpect(status().isOk());
        entityManager.flush();
        entityManager.clear();

        mvc.perform(get("/shots/" + shotId + "/sketch"))
                .andExpect(jsonPath("$.bits").value(bits))
                .andExpect(jsonPath("$.blackCells").value(14400));
    }

    @Test
    void savingAgainReplacesTheSketch() throws Exception {
        long shotId = createShot();
        mvc.perform(put("/shots/" + shotId + "/sketch").contentType(MediaType.APPLICATION_JSON)
                .content(body(bitsWithBlackCells(10))));
        mvc.perform(put("/shots/" + shotId + "/sketch").contentType(MediaType.APPLICATION_JSON)
                .content(body(bitsWithBlackCells(2))));

        mvc.perform(get("/shots/" + shotId + "/sketch")).andExpect(jsonPath("$.blackCells").value(2));
    }

    @Test
    void shotWithoutSketchReturns404() throws Exception {
        long shotId = createShot();
        mvc.perform(get("/shots/" + shotId + "/sketch"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Shot " + shotId + " has no sketch"));
    }

    @Test
    void deleteSketchRemovesIt() throws Exception {
        long shotId = createShot();
        mvc.perform(put("/shots/" + shotId + "/sketch").contentType(MediaType.APPLICATION_JSON)
                .content(body(bitsWithBlackCells(1))));

        mvc.perform(delete("/shots/" + shotId + "/sketch")).andExpect(status().isNoContent());
        mvc.perform(get("/shots/" + shotId + "/sketch")).andExpect(status().isNotFound());
    }

    @Test
    void deleteMissingSketchReturns404() throws Exception {
        long shotId = createShot();
        mvc.perform(delete("/shots/" + shotId + "/sketch")).andExpect(status().isNotFound());
    }

    @Test
    void treeShowsWhetherShotHasSketch() throws Exception {
        long shotId = createShot();
        mvc.perform(get("/films/" + filmId)).andExpect(jsonPath("$.scenes[0].elements[0].hasSketch").value(false));

        mvc.perform(put("/shots/" + shotId + "/sketch").contentType(MediaType.APPLICATION_JSON)
                .content(body(bitsWithBlackCells(1))));
        mvc.perform(get("/films/" + filmId)).andExpect(jsonPath("$.scenes[0].elements[0].hasSketch").value(true));
    }

    @Test
    void wrongSizeIsRejected() throws Exception {
        long shotId = createShot();
        String tooShort = Base64.getEncoder().encodeToString(new byte[100]);
        mvc.perform(put("/shots/" + shotId + "/sketch").contentType(MediaType.APPLICATION_JSON).content(body(tooShort)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidBase64IsRejected() throws Exception {
        long shotId = createShot();
        mvc.perform(put("/shots/" + shotId + "/sketch").contentType(MediaType.APPLICATION_JSON)
                        .content(body("not base64 !!")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void sketchOnUnknownShotReturns404() throws Exception {
        mvc.perform(put("/shots/-1/sketch").contentType(MediaType.APPLICATION_JSON)
                        .content(body(bitsWithBlackCells(1))))
                .andExpect(status().isNotFound());
    }

    @Test
    void sketchOnNonShotElementReturns404() throws Exception {
        createShot();
        long directionId = postForId("/scenes/" + sceneId + "/directions", "{\"text\":\"Rain.\"}");
        mvc.perform(put("/shots/" + directionId + "/sketch").contentType(MediaType.APPLICATION_JSON)
                        .content(body(bitsWithBlackCells(1))))
                .andExpect(status().isNotFound());
    }
}
