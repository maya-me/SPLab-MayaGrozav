package ro.uvt.info.storyboard.commands;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import ro.uvt.info.storyboard.dto.FilmExport;
import ro.uvt.info.storyboard.dto.FilmExport.CastExport;
import ro.uvt.info.storyboard.dto.FilmExport.MarkerExport;
import ro.uvt.info.storyboard.dto.FilmExport.PropExport;
import ro.uvt.info.storyboard.dto.FilmExport.SceneExport;
import ro.uvt.info.storyboard.dto.FilmExport.ShotExport;
import ro.uvt.info.storyboard.dto.FilmExport.TextExport;
import ro.uvt.info.storyboard.errors.BadRequestException;
import ro.uvt.info.storyboard.model.Film;
import ro.uvt.info.storyboard.model.PropType;
import ro.uvt.info.storyboard.model.Shot;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;

@Tag("unit")
class ImportFilmUnitTests {

    private MockedContext db;

    @BeforeEach
    void setUp() {
        db = new MockedContext();
    }

    private FilmExport film(int durationSec, List<TextExport> texts, List<MarkerExport> markers) {
        return new FilmExport(1, "Film", null, null,
                List.of(new PropExport(1, "Car", null, BigDecimal.TEN, PropType.PROP)),
                List.of(new CastExport(1, "Ana")),
                List.of(new SceneExport("Intro", null,
                        List.of(new ShotExport("Wide", durationSec, null, texts, markers)))));
    }

    private String errorOf(FilmExport data) {
        return assertThrows(BadRequestException.class, () -> new ImportFilmCommand(data).execute(db.context))
                .getMessage();
    }

    @Test
    void referencesPointToTheImportedCatalog() {
        new ImportFilmCommand(film(5, List.of(new TextExport("DIALOGUE", "Hello", 1)),
                List.of(new MarkerExport(1, 2, 1, null)))).execute(db.context);

        ArgumentCaptor<Film> saved = ArgumentCaptor.forClass(Film.class);
        verify(db.films).save(saved.capture());
        Film film = saved.getValue();
        Shot shot = film.getScenes().get(0).getShots().get(0);
        assertEquals("Ana: Hello", shot.getTexts().get(0).getLabel());
        assertEquals(film.getProps().get(0), shot.getMarkers().get(0).getProp());
    }

    @Test
    void missingListsAreTreatedAsEmpty() {
        new ImportFilmCommand(new FilmExport(1, "Film", null, null, null, null, null)).execute(db.context);
        ArgumentCaptor<Film> saved = ArgumentCaptor.forClass(Film.class);
        verify(db.films).save(saved.capture());
        assertEquals(0, saved.getValue().getScenes().size());
    }

    @Test
    void missingDataIsRejected() {
        assertEquals("film data is missing", errorOf(null));
    }

    @Test
    void shotWithoutDurationIsRejected() {
        assertEquals("shot 'Wide' needs a positive duration", errorOf(film(0, List.of(), List.of())));
    }

    @Test
    void unknownTextTypeIsRejected() {
        assertEquals("unknown text type SONG", errorOf(film(5, List.of(new TextExport("SONG", "La", null)), List.of())));
    }

    @Test
    void unknownPropIsRejected() {
        assertEquals("unknown prop key 9", errorOf(film(5, List.of(), List.of(new MarkerExport(1, 1, 9, null)))));
    }

    @Test
    void markerWithoutTargetIsRejected() {
        assertEquals("a marker needs exactly one of propKey or castKey",
                errorOf(film(5, List.of(), List.of(new MarkerExport(1, 1, null, null)))));
    }
}
