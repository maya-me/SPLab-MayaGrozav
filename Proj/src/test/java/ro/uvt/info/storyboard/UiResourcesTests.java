package ro.uvt.info.storyboard;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class UiResourcesTests {

    @Autowired
    private WebApplicationContext webContext;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(webContext).build();
    }

    @Test
    void indexPageIsServed() throws Exception {
        mvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Storyboard Studio")))
                .andExpect(content().string(containsString("app.js")));
    }

    @Test
    void scriptIsServed() throws Exception {
        mvc.perform(get("/app.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("function refresh(")));
    }

    @Test
    void gridScriptIsServed() throws Exception {
        mvc.perform(get("/grid.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("WIDTH: 160")));
    }

    @Test
    void iconsAreServed() throws Exception {
        mvc.perform(get("/icons.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("function icon(")));
    }

    @Test
    void fontsAreServed() throws Exception {
        mvc.perform(get("/fonts/archivo-latin-ext-400-normal.woff2")).andExpect(status().isOk());
        mvc.perform(get("/fonts/big-shoulders-display-latin-800-normal.woff2")).andExpect(status().isOk());
    }

    @Test
    void stylesheetIsServed() throws Exception {
        mvc.perform(get("/style.css")).andExpect(status().isOk());
    }
}
