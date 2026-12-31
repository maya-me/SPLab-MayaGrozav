package ro.uvt.info.storyboard.commands;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import ro.uvt.info.storyboard.dto.FilmInfo;
import ro.uvt.info.storyboard.dto.FilmRequest;
import ro.uvt.info.storyboard.dto.MarkerRequest;
import ro.uvt.info.storyboard.dto.MarkerView;
import ro.uvt.info.storyboard.dto.PropRequest;
import ro.uvt.info.storyboard.dto.SceneRequest;
import ro.uvt.info.storyboard.dto.TextView;
import ro.uvt.info.storyboard.errors.BadRequestException;
import ro.uvt.info.storyboard.errors.NotFoundException;
import ro.uvt.info.storyboard.model.CastMember;
import ro.uvt.info.storyboard.model.Film;
import ro.uvt.info.storyboard.model.Prop;
import ro.uvt.info.storyboard.model.PropType;
import ro.uvt.info.storyboard.model.Scene;
import ro.uvt.info.storyboard.model.Shot;
import ro.uvt.info.storyboard.model.Sketch;

import java.math.BigDecimal;
import java.util.Base64;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static ro.uvt.info.storyboard.commands.MockedContext.withId;

@Tag("unit")
class AddCommandsUnitTests {

    private MockedContext db;
    private Film film;
    private Scene scene;
    private Shot shot;
    private Prop car;
    private CastMember ana;

    @BeforeEach
    void setUp() {
        db = new MockedContext();
        film = withId(new Film("Film", null, new BigDecimal("500")), 1);
        scene = withId(new Scene("Intro", null), 2);
        shot = withId(new Shot("Wide", 5), 3);
        car = withId(new Prop("Car", null, new BigDecimal("200"), PropType.PROP), 4);
        ana = withId(new CastMember("Ana"), 5);
        film.add(scene);
        scene.add(shot);
        film.addProp(car);
        film.addCastMember(ana);
        when(db.films.findById(1L)).thenReturn(Optional.of(film));
        when(db.scenes.findById(2L)).thenReturn(Optional.of(scene));
        when(db.shots.findById(3L)).thenReturn(Optional.of(shot));
        when(db.props.findById(4L)).thenReturn(Optional.of(car));
        when(db.castMembers.findById(5L)).thenReturn(Optional.of(ana));
        when(db.scenes.findByShotId(3L)).thenReturn(Optional.of(scene));
        when(db.films.findBySceneId(2L)).thenReturn(Optional.of(film));
    }

    @Test
    void createFilmTrimsTheTitleAndSaves() {
        FilmInfo info = new CreateFilmCommand(new FilmRequest("  Noaptea ", "Scurt", null)).execute(db.context);
        assertEquals("Noaptea", info.title());
        assertEquals("Scurt", info.description());
        verify(db.films).save(any());
    }

    @Test
    void createFilmWithNegativeCapSavesNothing() {
        assertThrows(BadRequestException.class,
                () -> new CreateFilmCommand(new FilmRequest("Film", null, new BigDecimal("-1"))).execute(db.context));
        verify(db.films, never()).save(any());
    }

    @Test
    void addSceneAppendsItToTheFilm() {
        new AddSceneCommand(1L, new SceneRequest("Final", "Dawn")).execute(db.context);
        assertEquals(2, film.getScenes().size());
        assertEquals("Final", film.getScenes().get(1).getTitle());
    }

    @Test
    void addSceneToMissingFilmIsNotFound() {
        NotFoundException error = assertThrows(NotFoundException.class,
                () -> new AddSceneCommand(99L, new SceneRequest("Final", null)).execute(db.context));
        assertEquals("Film 99 not found", error.getMessage());
        verify(db.scenes, never()).save(any());
    }

    @Test
    void addShotAppendsItToTheScene() {
        new AddShotCommand(2L, "Close", 3).execute(db.context);
        assertEquals(2, scene.getShots().size());
        assertEquals("Close", scene.getShots().get(1).getTitle());
    }

    @Test
    void addShotWithoutDurationSavesNothing() {
        assertThrows(BadRequestException.class, () -> new AddShotCommand(2L, "Close", 0).execute(db.context));
        verify(db.shots, never()).save(any());
        assertEquals(1, scene.getShots().size());
    }

    @Test
    void addPropAddsItToTheCatalog() {
        new AddPropCommand(1L, new PropRequest("Lamp", "Old", BigDecimal.ZERO, PropType.PROP)).execute(db.context);
        assertEquals(2, film.getProps().size());
    }

    @Test
    void addPropWithoutPriceOrTypeIsRejected() {
        assertThrows(BadRequestException.class,
                () -> new AddPropCommand(1L, new PropRequest("Lamp", null, null, PropType.PROP)).execute(db.context));
        assertThrows(BadRequestException.class,
                () -> new AddPropCommand(1L, new PropRequest("Lamp", null, BigDecimal.ONE, null)).execute(db.context));
        verify(db.props, never()).save(any());
    }

    @Test
    void addDialogueKeepsTheSpeaker() {
        TextView view = new AddDialogueLineCommand(3L, "Hello", 5L).execute(db.context);
        assertEquals("DIALOGUE", view.type());
        assertEquals("Ana", view.castMemberName());
        assertEquals(1, shot.getTexts().size());
    }

    @Test
    void addDialogueWithActorOfAnotherFilmIsRejected() {
        CastMember stranger = withId(new CastMember("Stranger"), 6);
        when(db.castMembers.findById(6L)).thenReturn(Optional.of(stranger));
        assertThrows(BadRequestException.class,
                () -> new AddDialogueLineCommand(3L, "Hello", 6L).execute(db.context));
        assertEquals(0, shot.getTexts().size());
    }

    @Test
    void addStageDirectionHasNoSpeaker() {
        TextView view = new AddStageDirectionCommand(3L, "Rain.").execute(db.context);
        assertEquals("DIRECTION", view.type());
        assertNull(view.castMemberName());
    }

    @Test
    void addMarkerPlacesThePropInTheShot() {
        MarkerView view = new AddMarkerCommand(3L, new MarkerRequest(10, 20, 4L, null)).execute(db.context);
        assertEquals("Car", view.propTitle());
        assertEquals(1, shot.getMarkers().size());
    }

    @Test
    void addMarkerNeedsExactlyOneTarget() {
        assertThrows(BadRequestException.class,
                () -> new AddMarkerCommand(3L, new MarkerRequest(1, 1, null, null)).execute(db.context));
        assertThrows(BadRequestException.class,
                () -> new AddMarkerCommand(3L, new MarkerRequest(1, 1, 4L, 5L)).execute(db.context));
        verify(db.markers, never()).save(any());
    }

    @Test
    void addMarkerOverBudgetSavesNothing() {
        new AddMarkerCommand(3L, new MarkerRequest(1, 1, 4L, null)).execute(db.context);
        new AddMarkerCommand(3L, new MarkerRequest(2, 2, 4L, null)).execute(db.context);
        assertThrows(BadRequestException.class,
                () -> new AddMarkerCommand(3L, new MarkerRequest(3, 3, 4L, null)).execute(db.context));
        assertEquals(2, shot.getMarkers().size());
    }

    @Test
    void saveSketchReplacesTheDrawing() {
        byte[] grid = new byte[Sketch.BYTES];
        grid[0] = (byte) 0xC0;
        new SaveSketchCommand(3L, Base64.getEncoder().encodeToString(new byte[Sketch.BYTES])).execute(db.context);
        new SaveSketchCommand(3L, Base64.getEncoder().encodeToString(grid)).execute(db.context);
        assertEquals(2, shot.getSketch().blackCellCount());
    }

    @Test
    void invalidSketchKeepsTheOldDrawing() {
        String valid = Base64.getEncoder().encodeToString(new byte[Sketch.BYTES]);
        new SaveSketchCommand(3L, valid).execute(db.context);
        assertThrows(BadRequestException.class, () -> new SaveSketchCommand(3L, "AAAA").execute(db.context));
        assertEquals(valid, shot.getSketch().getBits());
    }
}
