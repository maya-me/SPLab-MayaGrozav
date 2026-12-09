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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class StoryboardApiTests {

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
                .andReturn();
        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    @Test
    void storyboardListsFramesWithTextsAndMarkers() throws Exception {
        long filmId = postForId("/films", "{\"title\":\"Noaptea\"}");
        long carId = postForId("/films/" + filmId + "/props", "{\"title\":\"Car\",\"price\":200,\"type\":\"PROP\"}");
        long anaId = postForId("/films/" + filmId + "/cast", "{\"name\":\"Ana\"}");
        long sceneId = postForId("/films/" + filmId + "/scenes", "{\"title\":\"Intro\",\"description\":\"Night\"}");
        long wideId = postForId("/scenes/" + sceneId + "/shots", "{\"title\":\"Wide\",\"durationSec\":5}");
        long closeId = postForId("/scenes/" + sceneId + "/shots", "{\"title\":\"Close\",\"durationSec\":3}");
        postForId("/shots/" + wideId + "/directions", "{\"text\":\"Rain.\"}");
        postForId("/shots/" + wideId + "/dialogue", "{\"text\":\"Hello\",\"castMemberId\":" + anaId + "}");
        postForId("/shots/" + closeId + "/directions", "{\"text\":\"She smiles.\"}");
        postForId("/shots/" + wideId + "/markers", "{\"x\":1,\"y\":1,\"propId\":" + carId + "}");

        mvc.perform(get("/films/" + filmId + "/storyboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.filmTitle").value("Noaptea"))
                .andExpect(jsonPath("$.totalFrames").value(2))
                .andExpect(jsonPath("$.scenes[0].title").value("Intro"))
                .andExpect(jsonPath("$.scenes[0].description").value("Night"))
                .andExpect(jsonPath("$.scenes[0].frames[0].title").value("Wide"))
                .andExpect(jsonPath("$.scenes[0].frames[0].texts[0].text").value("Rain."))
                .andExpect(jsonPath("$.scenes[0].frames[0].texts[1].castMemberName").value("Ana"))
                .andExpect(jsonPath("$.scenes[0].frames[0].props[0]").value("Car"))
                .andExpect(jsonPath("$.scenes[0].frames[0].cast[0]").value("Ana"))
                .andExpect(jsonPath("$.scenes[0].frames[1].number").value(2))
                .andExpect(jsonPath("$.scenes[0].frames[1].texts[0].text").value("She smiles."));
    }

    @Test
    void storyboardOfUnknownFilmIsNotFound() throws Exception {
        mvc.perform(get("/films/-1/storyboard")).andExpect(status().isNotFound());
    }
}
