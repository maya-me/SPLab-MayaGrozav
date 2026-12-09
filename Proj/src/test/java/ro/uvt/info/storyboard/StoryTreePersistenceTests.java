package ro.uvt.info.storyboard;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import ro.uvt.info.storyboard.model.DialogueLine;
import ro.uvt.info.storyboard.model.Film;
import ro.uvt.info.storyboard.model.Scene;
import ro.uvt.info.storyboard.model.Shot;
import ro.uvt.info.storyboard.model.ShotText;
import ro.uvt.info.storyboard.model.StageDirection;
import ro.uvt.info.storyboard.persistence.FilmRepository;
import ro.uvt.info.storyboard.persistence.ShotTextRepository;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

@SpringBootTest
@Transactional
class StoryTreePersistenceTests {

    @Autowired
    private FilmRepository films;

    @Autowired
    private ShotTextRepository texts;

    @PersistenceContext
    private EntityManager entityManager;

    private Film sampleFilm() {
        Film film = new Film("Test film", "desc", new BigDecimal("1000.00"));
        Scene scene = new Scene("Intro", "Night, street");
        Shot wide = new Shot("Wide street", 5);
        wide.addText(new StageDirection("Rain falls."));
        wide.addText(new DialogueLine("Where were you?"));
        scene.add(wide);
        scene.add(new Shot("Close", 3));
        film.add(scene);
        return film;
    }

    @Test
    void treeIsSavedWithOrderAndTypes() {
        Long id = films.save(sampleFilm()).getId();
        entityManager.flush();
        entityManager.clear();

        Film loaded = films.findById(id).orElseThrow();
        List<Shot> shots = loaded.getScenes().get(0).getShots();
        List<ShotText> wideTexts = shots.get(0).getTexts();

        assertEquals(2, shots.size());
        assertEquals("Wide street", shots.get(0).getTitle());
        assertEquals(3, shots.get(1).getDurationSec());
        assertInstanceOf(StageDirection.class, wideTexts.get(0));
        assertInstanceOf(DialogueLine.class, wideTexts.get(1));
    }

    @Test
    void deletingFilmDeletesWholeTree() {
        long before = texts.count();
        Film film = films.save(sampleFilm());
        entityManager.flush();
        assertEquals(before + 2, texts.count());

        films.delete(film);
        entityManager.flush();
        assertEquals(before, texts.count());
    }
}
