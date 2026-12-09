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
import ro.uvt.info.storyboard.commands.DeleteSceneCommand;
import ro.uvt.info.storyboard.commands.DeleteShotCommand;
import ro.uvt.info.storyboard.commands.DeleteTextCommand;
import ro.uvt.info.storyboard.commands.GetFilmTreeCommand;
import ro.uvt.info.storyboard.dto.FilmInfo;
import ro.uvt.info.storyboard.dto.FilmRequest;
import ro.uvt.info.storyboard.dto.SceneRequest;
import ro.uvt.info.storyboard.dto.SceneTree;
import ro.uvt.info.storyboard.dto.ShotView;
import ro.uvt.info.storyboard.dto.TextView;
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
    private Long wideId;
    private TextView dialogue;

    private void buildSampleTree() {
        FilmInfo film = executor.execute(new CreateFilmCommand(new FilmRequest("Film", null, null)));
        SceneTree scene = executor.execute(new AddSceneCommand(film.id(), new SceneRequest("Intro", null)));
        ShotView wide = executor.execute(new AddShotCommand(scene.id(), "Wide", 4));
        executor.execute(new AddShotCommand(scene.id(), "Close", 2));
        executor.execute(new AddStageDirectionCommand(wide.id(), "Night."));
        dialogue = executor.execute(new AddDialogueLineCommand(wide.id(), "Hello"));
        executor.execute(new AddStageDirectionCommand(wide.id(), "Thunder."));
        filmId = film.id();
        sceneId = scene.id();
        wideId = wide.id();
        entityManager.flush();
        entityManager.clear();
    }

    private List<ShotView> shots() {
        return executor.execute(new GetFilmTreeCommand(filmId)).scenes().get(0).shots();
    }

    private List<String> wideTexts() {
        return shots().get(0).texts().stream().map(TextView::text).toList();
    }

    @Test
    void shotsAndTextsKeepTheirOrder() {
        buildSampleTree();
        assertEquals(List.of("Wide", "Close"), shots().stream().map(ShotView::title).toList());
        assertEquals(List.of("Night.", "Hello", "Thunder."), wideTexts());
        assertEquals(List.of("DIRECTION", "DIALOGUE", "DIRECTION"),
                shots().get(0).texts().stream().map(TextView::type).toList());
    }

    @Test
    void textCanBeAddedLaterToAnEarlierShot() {
        buildSampleTree();
        executor.execute(new AddDialogueLineCommand(wideId, "Later line"));
        entityManager.flush();
        entityManager.clear();
        assertEquals(List.of("Night.", "Hello", "Thunder.", "Later line"), wideTexts());
        assertTrue(shots().get(1).texts().isEmpty());
    }

    @Test
    void deletingMiddleTextLeavesNoGap() {
        buildSampleTree();
        executor.execute(new DeleteTextCommand(dialogue.id()));
        entityManager.flush();
        entityManager.clear();
        assertEquals(List.of("Night.", "Thunder."), wideTexts());
    }

    @Test
    void deletingShotDeletesItsTexts() {
        buildSampleTree();
        executor.execute(new DeleteShotCommand(wideId));
        entityManager.flush();
        entityManager.clear();
        assertEquals(List.of("Close"), shots().stream().map(ShotView::title).toList());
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
