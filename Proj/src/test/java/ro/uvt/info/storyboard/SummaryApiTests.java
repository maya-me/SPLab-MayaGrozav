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
import org.springframework.test.web.servlet.ResultActions;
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
class SummaryApiTests {

    @Autowired
    private WebApplicationContext webContext;

    @PersistenceContext
    private EntityManager entityManager;

    private MockMvc mvc;

    private long filmId;
    private long streetShotId;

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
        filmId = postForId("/films", "{\"title\":\"Film\",\"budgetCap\":500}");
        long carId = postForId("/films/" + filmId + "/props", "{\"title\":\"Car\",\"price\":200,\"type\":\"PROP\"}");
        postForId("/films/" + filmId + "/props", "{\"title\":\"Lamp\",\"price\":15.5,\"type\":\"PROP\"}");
        long anaId = postForId("/films/" + filmId + "/cast", "{\"name\":\"Ana\"}");

        long introId = postForId("/films/" + filmId + "/scenes", "{\"title\":\"Intro\"}");
        postForId("/scenes/" + introId + "/dialogue", "{\"text\":\"Hello\",\"castMemberId\":" + anaId + "}");
        long wideId = postForId("/scenes/" + introId + "/shots", "{\"title\":\"Wide\",\"durationSec\":5}");
        postForId("/scenes/" + introId + "/shots", "{\"title\":\"Close\",\"durationSec\":3}");
        postForId("/shots/" + wideId + "/markers", "{\"x\":1,\"y\":1,\"propId\":" + carId + "}");
        postForId("/shots/" + wideId + "/markers", "{\"x\":2,\"y\":2,\"castMemberId\":" + anaId + "}");

        long chaseId = postForId("/films/" + filmId + "/scenes", "{\"title\":\"Chase\"}");
        streetShotId = postForId("/scenes/" + chaseId + "/shots", "{\"title\":\"Street\",\"durationSec\":10}");
        postForId("/shots/" + streetShotId + "/markers", "{\"x\":1,\"y\":1,\"propId\":" + carId + "}");
        postForId("/shots/" + streetShotId + "/markers", "{\"x\":2,\"y\":2,\"propId\":" + carId + "}");
    }

    private ResultActions summary() throws Exception {
        return mvc.perform(get("/films/" + filmId + "/summary")).andExpect(status().isOk());
    }

    @Test
    void summaryHasRuntimePerScene() throws Exception {
        buildFilm();
        summary()
                .andExpect(jsonPath("$.title").value("Film"))
                .andExpect(jsonPath("$.runtime.totalSec").value(18))
                .andExpect(jsonPath("$.runtime.scenes[0].title").value("Intro"))
                .andExpect(jsonPath("$.runtime.scenes[0].shots").value(2))
                .andExpect(jsonPath("$.runtime.scenes[0].durationSec").value(8))
                .andExpect(jsonPath("$.runtime.scenes[1].durationSec").value(10));
    }

    @Test
    void summaryHasBudgetByPeakQuantity() throws Exception {
        buildFilm();
        summary()
                .andExpect(jsonPath("$.budget.props.length()").value(1))
                .andExpect(jsonPath("$.budget.props[0].title").value("Car"))
                .andExpect(jsonPath("$.budget.props[0].quantity").value(2))
                .andExpect(jsonPath("$.budget.props[0].cost").value(400.0))
                .andExpect(jsonPath("$.budget.total").value(400.0))
                .andExpect(jsonPath("$.budget.cap").value(500.0))
                .andExpect(jsonPath("$.budget.withinCap").value(true))
                .andExpect(jsonPath("$.budget.unusedProps[0]").value("Lamp"));
    }

    @Test
    void summaryHasCastAppearances() throws Exception {
        buildFilm();
        summary()
                .andExpect(jsonPath("$.cast[0].name").value("Ana"))
                .andExpect(jsonPath("$.cast[0].lines").value(1))
                .andExpect(jsonPath("$.cast[0].shots").value(1))
                .andExpect(jsonPath("$.cast[0].scenes[0]").value("Intro"));
    }

    @Test
    void summaryFollowsDeletions() throws Exception {
        buildFilm();
        mvc.perform(delete("/elements/" + streetShotId)).andExpect(status().isNoContent());
        summary()
                .andExpect(jsonPath("$.runtime.totalSec").value(8))
                .andExpect(jsonPath("$.budget.props[0].quantity").value(1))
                .andExpect(jsonPath("$.budget.total").value(200.0));
    }

    @Test
    void summaryIsTheSameAfterDatabaseReload() throws Exception {
        buildFilm();
        entityManager.flush();
        entityManager.clear();
        summary()
                .andExpect(jsonPath("$.runtime.totalSec").value(18))
                .andExpect(jsonPath("$.budget.total").value(400.0))
                .andExpect(jsonPath("$.cast[0].lines").value(1));
    }

    @Test
    void summaryOfEmptyFilm() throws Exception {
        filmId = postForId("/films", "{\"title\":\"Empty\"}");
        summary()
                .andExpect(jsonPath("$.runtime.totalSec").value(0))
                .andExpect(jsonPath("$.runtime.scenes").isEmpty())
                .andExpect(jsonPath("$.budget.total").value(0.0))
                .andExpect(jsonPath("$.budget.props").isEmpty())
                .andExpect(jsonPath("$.cast").isEmpty());
    }

    @Test
    void summaryOfUnknownFilmIsNotFound() throws Exception {
        mvc.perform(get("/films/-1/summary")).andExpect(status().isNotFound());
    }
}
