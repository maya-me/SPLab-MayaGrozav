package ro.uvt.info.storyboard;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import ro.uvt.info.storyboard.observer.StoryboardSubject;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@DirtiesContext
class EventsApiTests {

    @Autowired
    private WebApplicationContext webContext;

    @Autowired
    private StoryboardSubject subject;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(webContext).build();
    }

    @Test
    void eventsEndpointOpensStreamAndAttachesObserver() throws Exception {
        int before = subject.observerCount();
        mvc.perform(get("/events"))
                .andExpect(status().isOk())
                .andExpect(request().asyncStarted());
        assertEquals(before + 1, subject.observerCount());
    }
}
