package ro.uvt.info.storyboard;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import ro.uvt.info.storyboard.commands.GetAllFilmsCommand;
import ro.uvt.info.storyboard.commands.GetStoryboardCommand;
import ro.uvt.info.storyboard.dto.FilmInfo;
import ro.uvt.info.storyboard.dto.StoryboardFrame;
import ro.uvt.info.storyboard.dto.StoryboardView;
import ro.uvt.info.storyboard.executors.CommandExecutor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(properties = {
        "storyboard.seed.enabled=true",
        "storyboard.seed.file=classpath:seed/test-film.json",
        "spring.datasource.url=jdbc:h2:mem:seed-test;DB_CLOSE_DELAY=-1"
})
@DirtiesContext
class DefaultFilmLoaderTests {

    @Autowired
    private CommandExecutor executor;

    @Test
    void seedFilmIsImportedIntoEmptyDatabase() {
        List<FilmInfo> films = executor.execute(new GetAllFilmsCommand());
        assertEquals(1, films.size());
        assertEquals("Seed film", films.get(0).title());

        StoryboardView board = executor.execute(new GetStoryboardCommand(films.get(0).id()));
        assertEquals(2, board.totalFrames());
        StoryboardFrame wide = board.scenes().get(0).frames().get(0);
        assertEquals("Wide", wide.title());
        assertNotNull(wide.sketchBits());
        assertEquals(List.of("Rain.", "Hello"), wide.texts().stream().map(t -> t.text()).toList());
        assertEquals("Ana", wide.texts().get(1).castMemberName());
        assertEquals(3, wide.markers().size());
        assertEquals(List.of("Car", "Street"), wide.props());
    }
}
