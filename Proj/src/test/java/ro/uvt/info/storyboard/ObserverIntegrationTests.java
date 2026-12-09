package ro.uvt.info.storyboard;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import ro.uvt.info.storyboard.commands.AddSceneCommand;
import ro.uvt.info.storyboard.commands.CreateFilmCommand;
import ro.uvt.info.storyboard.commands.DeleteFilmCommand;
import ro.uvt.info.storyboard.commands.GetAllFilmsCommand;
import ro.uvt.info.storyboard.commands.GetSummaryCommand;
import ro.uvt.info.storyboard.dto.FilmInfo;
import ro.uvt.info.storyboard.dto.FilmRequest;
import ro.uvt.info.storyboard.dto.SceneRequest;
import ro.uvt.info.storyboard.errors.BadRequestException;
import ro.uvt.info.storyboard.executors.CommandExecutor;
import ro.uvt.info.storyboard.observer.Observer;
import ro.uvt.info.storyboard.observer.Subject;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
class ObserverIntegrationTests {

    @Autowired
    private CommandExecutor executor;

    @Autowired
    private Subject subject;

    private final List<String> received = new CopyOnWriteArrayList<>();
    private final Observer recorder = received::add;
    private Long filmId;

    @BeforeEach
    void attach() {
        subject.attach(recorder);
    }

    @AfterEach
    void cleanUp() {
        subject.detach(recorder);
        if (filmId != null) {
            executor.execute(new DeleteFilmCommand(filmId));
        }
    }

    @Test
    void changesAreReportedAfterCommit() {
        FilmInfo film = executor.execute(new CreateFilmCommand(new FilmRequest("Observed", null, null)));
        filmId = film.id();
        executor.execute(new AddSceneCommand(filmId, new SceneRequest("Intro", null)));

        assertEquals(List.of("CreateFilmCommand", "AddSceneCommand"), received);
    }

    @Test
    void readsAreNotReported() {
        FilmInfo film = executor.execute(new CreateFilmCommand(new FilmRequest("Observed", null, null)));
        filmId = film.id();
        received.clear();

        executor.execute(new GetAllFilmsCommand());
        executor.execute(new GetSummaryCommand(filmId));

        assertEquals(List.of(), received);
    }

    @Test
    void failedCommandsAreNotReported() {
        assertThrows(BadRequestException.class,
                () -> executor.execute(new CreateFilmCommand(new FilmRequest(" ", null, null))));

        assertEquals(List.of(), received);
    }
}
