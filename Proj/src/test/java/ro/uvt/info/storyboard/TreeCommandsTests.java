package ro.uvt.info.storyboard;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import ro.uvt.info.storyboard.commands.AddDialogueLineCommand;
import ro.uvt.info.storyboard.commands.AddSceneCommand;
import ro.uvt.info.storyboard.commands.AddShotCommand;
import ro.uvt.info.storyboard.commands.AddStageDirectionCommand;
import ro.uvt.info.storyboard.commands.CreateFilmCommand;
import ro.uvt.info.storyboard.commands.DeleteElementCommand;
import ro.uvt.info.storyboard.commands.DeleteSceneCommand;
import ro.uvt.info.storyboard.commands.GetFilmTreeCommand;
import ro.uvt.info.storyboard.dto.ElementView;
import ro.uvt.info.storyboard.dto.FilmInfo;
import ro.uvt.info.storyboard.dto.FilmRequest;
import ro.uvt.info.storyboard.dto.FilmTree;
import ro.uvt.info.storyboard.dto.SceneRequest;
import ro.uvt.info.storyboard.dto.SceneTree;
import ro.uvt.info.storyboard.errors.BadRequestException;
import ro.uvt.info.storyboard.errors.NotFoundException;
import ro.uvt.info.storyboard.executors.CommandExecutor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class TreeCommandsTests {

    @Autowired
    private CommandExecutor executor;

    @PersistenceContext
    private EntityManager entityManager;

    private Long filmId;
    private Long sceneId;
    private ElementView dialogue;

    private void buildSampleTree() {
        FilmInfo film = executor.execute(new CreateFilmCommand(new FilmRequest("Film", null, null)));
        SceneTree scene = executor.execute(new AddSceneCommand(film.id(), new SceneRequest("Intro", null)));
        executor.execute(new AddStageDirectionCommand(scene.id(), "Night."));
        dialogue = executor.execute(new AddDialogueLineCommand(scene.id(), "Hello"));
        executor.execute(new AddShotCommand(scene.id(), "Wide", 4));
        filmId = film.id();
        sceneId = scene.id();
        entityManager.flush();
        entityManager.clear();
    }

    private List<String> elementTypes() {
        FilmTree tree = executor.execute(new GetFilmTreeCommand(filmId));
        return tree.scenes().get(0).elements().stream().map(ElementView::type).toList();
    }

    @Test
    void addedElementsKeepTheirOrder() {
        buildSampleTree();
        assertEquals(List.of("DIRECTION", "DIALOGUE", "SHOT"), elementTypes());
    }

    @Test
    void deletingMiddleElementLeavesNoGap() {
        buildSampleTree();
        executor.execute(new DeleteElementCommand(dialogue.id()));
        entityManager.flush();
        entityManager.clear();
        assertEquals(List.of("DIRECTION", "SHOT"), elementTypes());
    }

    @Test
    void deletingSceneRemovesItFromFilm() {
        buildSampleTree();
        executor.execute(new DeleteSceneCommand(sceneId));
        entityManager.flush();
        entityManager.clear();
        assertTrue(executor.execute(new GetFilmTreeCommand(filmId)).scenes().isEmpty());
    }

    @Test
    void missingFilmIsNotFound() {
        assertThrows(NotFoundException.class, () -> executor.execute(new GetFilmTreeCommand(-1L)));
    }

    @Test
    void blankTitleIsRejected() {
        assertThrows(BadRequestException.class,
                () -> executor.execute(new CreateFilmCommand(new FilmRequest("  ", null, null))));
    }

    @Test
    void nonPositiveDurationIsRejected() {
        buildSampleTree();
        assertThrows(BadRequestException.class, () -> executor.execute(new AddShotCommand(sceneId, "X", 0)));
    }
}
