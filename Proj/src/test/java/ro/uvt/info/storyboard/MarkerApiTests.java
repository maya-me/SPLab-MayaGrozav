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
class MarkerApiTests {

    @Autowired
    private WebApplicationContext webContext;

    @PersistenceContext
    private EntityManager entityManager;

    private MockMvc mvc;

    private long filmId;
    private long sceneId;
    private long shotId;
    private long carId;
    private long streetId;
    private long anaId;

    @BeforeEach
    void setUp() throws Exception {
        mvc = MockMvcBuilders.webAppContextSetup(webContext).build();
        filmId = postForId("/films", "{\"title\":\"Film\",\"budgetCap\":400}");
        sceneId = postForId("/films/" + filmId + "/scenes", "{\"title\":\"Intro\"}");
        shotId = postForId("/scenes/" + sceneId + "/shots", "{\"title\":\"Wide\",\"durationSec\":5}");
        carId = postForId("/films/" + filmId + "/props",
                "{\"title\":\"Car\",\"price\":200,\"type\":\"PROP\"}");
        streetId = postForId("/films/" + filmId + "/props",
                "{\"title\":\"Street\",\"price\":0,\"type\":\"BACKGROUND\"}");
        anaId = postForId("/films/" + filmId + "/cast", "{\"name\":\"Ana\"}");
    }

    private long postForId(String url, String json) throws Exception {
        MvcResult result = mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn();
        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    private String propMarker(long propId, int x, int y) {
        return "{\"x\":" + x + ",\"y\":" + y + ",\"propId\":" + propId + "}";
    }

    private void postMarkerExpecting(long targetShotId, String json, int expectedStatus) throws Exception {
        mvc.perform(post("/shots/" + targetShotId + "/markers").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().is(expectedStatus));
    }

    @Test
    void addPropMarkerReturnsFields() throws Exception {
        mvc.perform(post("/shots/" + shotId + "/markers")
                        .contentType(MediaType.APPLICATION_JSON).content(propMarker(carId, 12, 30)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.x").value(12))
                .andExpect(jsonPath("$.y").value(30))
                .andExpect(jsonPath("$.propId").value(carId))
                .andExpect(jsonPath("$.propTitle").value("Car"));
    }

    @Test
    void addCastMemberMarkerReturnsName() throws Exception {
        mvc.perform(post("/shots/" + shotId + "/markers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"x\":1,\"y\":2,\"castMemberId\":" + anaId + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.castMemberName").value("Ana"));
    }

    @Test
    void markerNeedsExactlyOneTarget() throws Exception {
        postMarkerExpecting(shotId, "{\"x\":1,\"y\":2}", 400);
        postMarkerExpecting(shotId, "{\"x\":1,\"y\":2,\"propId\":" + carId + ",\"castMemberId\":" + anaId + "}", 400);
    }

    @Test
    void markerNeedsCoordinates() throws Exception {
        postMarkerExpecting(shotId, "{\"y\":2,\"propId\":" + carId + "}", 400);
    }

    @Test
    void markerOutsideGridIsRejected() throws Exception {
        postMarkerExpecting(shotId, propMarker(carId, 160, 0), 400);
    }

    @Test
    void propFromAnotherFilmIsRejected() throws Exception {
        long otherFilmId = postForId("/films", "{\"title\":\"Other\"}");
        long boatId = postForId("/films/" + otherFilmId + "/props", "{\"title\":\"Boat\",\"price\":1,\"type\":\"PROP\"}");
        postMarkerExpecting(shotId, propMarker(boatId, 1, 1), 400);
    }

    @Test
    void secondBackgroundIsRejected() throws Exception {
        long parkId = postForId("/films/" + filmId + "/props", "{\"title\":\"Park\",\"price\":0,\"type\":\"BACKGROUND\"}");
        postMarkerExpecting(shotId, propMarker(streetId, 0, 0), 201);
        postMarkerExpecting(shotId, propMarker(parkId, 0, 0), 400);
    }

    @Test
    void exceedingBudgetCapIsRejected() throws Exception {
        postMarkerExpecting(shotId, propMarker(carId, 1, 1), 201);
        postMarkerExpecting(shotId, propMarker(carId, 2, 2), 201);
        mvc.perform(post("/shots/" + shotId + "/markers")
                        .contentType(MediaType.APPLICATION_JSON).content(propMarker(carId, 3, 3)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Budget cap 400.00 exceeded: total would be 600.00"));
    }

    @Test
    void markerOnUnknownShotIsNotFound() throws Exception {
        postMarkerExpecting(-1, propMarker(carId, 1, 1), 404);
    }

    @Test
    void markerWithUnknownPropIsNotFound() throws Exception {
        postMarkerExpecting(shotId, propMarker(-1, 1, 1), 404);
    }

    @Test
    void listMarkersOfShot() throws Exception {
        postMarkerExpecting(shotId, propMarker(carId, 1, 1), 201);
        postMarkerExpecting(shotId, "{\"x\":5,\"y\":5,\"castMemberId\":" + anaId + "}", 201);

        mvc.perform(get("/shots/" + shotId + "/markers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void treeShowsMarkersOfShot() throws Exception {
        postMarkerExpecting(shotId, propMarker(carId, 7, 8), 201);
        mvc.perform(get("/films/" + filmId))
                .andExpect(jsonPath("$.scenes[0].elements[0].markers[0].propTitle").value("Car"))
                .andExpect(jsonPath("$.scenes[0].elements[0].markers[0].x").value(7));
    }

    @Test
    void markersSurviveDatabaseReload() throws Exception {
        postMarkerExpecting(shotId, propMarker(carId, 7, 8), 201);
        entityManager.flush();
        entityManager.clear();
        mvc.perform(get("/shots/" + shotId + "/markers"))
                .andExpect(jsonPath("$[0].propTitle").value("Car"))
                .andExpect(jsonPath("$[0].y").value(8));
    }

    @Test
    void deleteMarkerRemovesIt() throws Exception {
        long markerId = postForId("/shots/" + shotId + "/markers", propMarker(carId, 1, 1));
        mvc.perform(delete("/markers/" + markerId)).andExpect(status().isNoContent());
        mvc.perform(get("/shots/" + shotId + "/markers")).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void deleteUnknownMarkerIsNotFound() throws Exception {
        mvc.perform(delete("/markers/-1")).andExpect(status().isNotFound());
    }

    @Test
    void deletingPropUsedInMarkerIsConflict() throws Exception {
        postMarkerExpecting(shotId, propMarker(carId, 1, 1), 201);
        postMarkerExpecting(shotId, propMarker(carId, 2, 2), 201);
        mvc.perform(delete("/props/" + carId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.usedIn.length()").value(1))
                .andExpect(jsonPath("$.usedIn[0]").value("Scene 'Intro', shot 'Wide'"));
    }

    @Test
    void deletingCastMemberUsedInMarkerIsConflict() throws Exception {
        postMarkerExpecting(shotId, "{\"x\":1,\"y\":1,\"castMemberId\":" + anaId + "}", 201);
        mvc.perform(delete("/cast/" + anaId)).andExpect(status().isConflict());
    }

    @Test
    void propCanBeDeletedAfterItsShotIsDeleted() throws Exception {
        postMarkerExpecting(shotId, propMarker(carId, 1, 1), 201);
        mvc.perform(delete("/elements/" + shotId)).andExpect(status().isNoContent());
        entityManager.flush();
        mvc.perform(delete("/props/" + carId)).andExpect(status().isNoContent());
    }

    @Test
    void deleteFilmWithMarkers() throws Exception {
        postMarkerExpecting(shotId, propMarker(carId, 1, 1), 201);
        postMarkerExpecting(shotId, "{\"x\":1,\"y\":1,\"castMemberId\":" + anaId + "}", 201);
        entityManager.flush();
        mvc.perform(delete("/films/" + filmId)).andExpect(status().isNoContent());
        entityManager.flush();
        mvc.perform(get("/films/" + filmId)).andExpect(status().isNotFound());
    }
}
