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
import ro.uvt.info.storyboard.model.StageDirection;
import ro.uvt.info.storyboard.model.StoryNode;
import ro.uvt.info.storyboard.persistence.FilmRepository;
import ro.uvt.info.storyboard.persistence.StoryElementRepository;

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
    private StoryElementRepository elements;

    @PersistenceContext
    private EntityManager entityManager;

    private Film sampleFilm() {
        Film film = new Film("Test film", "desc", new BigDecimal("1000.00"));
        Scene scene = new Scene("Intro", "Night, street");
        scene.add(new StageDirection("Rain falls."));
        scene.add(new DialogueLine("Where were you?"));
        scene.add(new Shot("Wide street", 5));
        film.add(scene);
        return film;
    }

    @Test
    void treeIsSavedWithOrderAndTypes() {
        Long id = films.save(sampleFilm()).getId();
        entityManager.flush();
        entityManager.clear();

        Film loaded = films.findById(id).orElseThrow();
        List<? extends StoryNode> children = loaded.getScenes().get(0).getChildren();

        assertEquals(3, children.size());
        assertInstanceOf(StageDirection.class, children.get(0));
        assertInstanceOf(DialogueLine.class, children.get(1));
        assertInstanceOf(Shot.class, children.get(2));
        assertEquals(5, ((Shot) children.get(2)).getDurationSec());
    }

    @Test
    void deletingFilmDeletesWholeTree() {
        long before = elements.count();
        Film film = films.save(sampleFilm());
        entityManager.flush();
        assertEquals(before + 3, elements.count());

        films.delete(film);
        entityManager.flush();
        assertEquals(before, elements.count());
    }
}
