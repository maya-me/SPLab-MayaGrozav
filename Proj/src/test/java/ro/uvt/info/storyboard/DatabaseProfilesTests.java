package ro.uvt.info.storyboard;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("unit")
class DatabaseProfilesTests {

    private Properties load(String name) throws IOException {
        Properties properties = new Properties();
        try (InputStream input = getClass().getResourceAsStream("/" + name)) {
            properties.load(input);
        }
        return properties;
    }

    @Test
    void cloudProfileReadsCredentialsFromOutsideTheProject() throws IOException {
        Properties cloud = load("application-cloud.properties");
        assertEquals("${storyboard.db.url}", cloud.getProperty("spring.datasource.url"));
        assertEquals("${storyboard.db.username}", cloud.getProperty("spring.datasource.username"));
        assertEquals("${storyboard.db.password}", cloud.getProperty("spring.datasource.password"));
    }

    @Test
    void localProfileUsesTheH2File() throws IOException {
        Properties local = load("application-local.properties");
        assertTrue(local.getProperty("spring.datasource.url").startsWith("jdbc:h2:file:~/h2db/storyboarddb"));
    }

    @Test
    void cloudTestsUseTheirOwnDatabase() throws IOException {
        Properties cloudTest = load("application-cloud-test.properties");
        assertEquals("${storyboard.db.test-url}", cloudTest.getProperty("spring.datasource.url"));
    }
}
