package ro.uvt.info.storyboard.commands;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import ro.uvt.info.storyboard.errors.ConflictException;
import ro.uvt.info.storyboard.errors.NotFoundException;
import ro.uvt.info.storyboard.model.CastMember;
import ro.uvt.info.storyboard.model.DialogueLine;
import ro.uvt.info.storyboard.model.Film;
import ro.uvt.info.storyboard.model.Marker;
import ro.uvt.info.storyboard.model.Prop;
import ro.uvt.info.storyboard.model.PropType;
import ro.uvt.info.storyboard.model.Scene;
import ro.uvt.info.storyboard.model.Shot;
import ro.uvt.info.storyboard.model.StageDirection;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static ro.uvt.info.storyboard.commands.MockedContext.withId;

@Tag("unit")
class DeleteCommandsUnitTests {

    private MockedContext db;
    private Film film;
    private Scene scene;
    private Shot shot;
    private Prop car;
    private CastMember ana;

    @BeforeEach
    void setUp() {
        db = new MockedContext();
        film = withId(new Film("Film", null, null), 1);
        scene = withId(new Scene("Intro", null), 2);
        shot = withId(new Shot("Wide", 5), 3);
        car = withId(new Prop("Car", null, BigDecimal.TEN, PropType.PROP), 4);
        ana = withId(new CastMember("Ana"), 5);
        film.add(scene);
        scene.add(shot);
        film.addProp(car);
        film.addCastMember(ana);
        when(db.films.findById(1L)).thenReturn(Optional.of(film));
        when(db.shots.findById(3L)).thenReturn(Optional.of(shot));
        when(db.props.findById(4L)).thenReturn(Optional.of(car));
        when(db.castMembers.findById(5L)).thenReturn(Optional.of(ana));
        when(db.scenes.findByShotId(3L)).thenReturn(Optional.of(scene));
        when(db.films.findBySceneId(2L)).thenReturn(Optional.of(film));
        when(db.films.findByPropId(4L)).thenReturn(Optional.of(film));
        when(db.films.findByCastMemberId(5L)).thenReturn(Optional.of(film));
    }

    @Test
    void deleteFilmClearsItsScenesFirst() {
        new DeleteFilmCommand(1L).execute(db.context);
        assertEquals(0, film.getScenes().size());
        verify(db.films).delete(film);
    }

    @Test
    void deleteMissingFilmDeletesNothing() {
        assertThrows(NotFoundException.class, () -> new DeleteFilmCommand(99L).execute(db.context));
        verify(db.films, never()).delete(any());
    }

    @Test
    void deleteSceneKeepsTheOthers() {
        film.add(withId(new Scene("Final", null), 20));
        new DeleteSceneCommand(2L).execute(db.context);
        assertEquals(List.of("Final"), film.getScenes().stream().map(Scene::getTitle).toList());
    }

    @Test
    void deleteShotKeepsTheOthers() {
        scene.add(withId(new Shot("Close", 3), 30));
        new DeleteShotCommand(3L).execute(db.context);
        assertEquals(List.of("Close"), scene.getShots().stream().map(Shot::getTitle).toList());
    }

    @Test
    void deleteTextRemovesOnlyThatText() {
        shot.addText(withId(new StageDirection("Rain."), 40));
        shot.addText(withId(new DialogueLine("Hello"), 41));
        when(db.shots.findByTextId(40L)).thenReturn(Optional.of(shot));
        new DeleteTextCommand(40L).execute(db.context);
        assertEquals(1, shot.getTexts().size());
        assertEquals("Hello", shot.getTexts().get(0).getText());
    }

    @Test
    void deleteMarkerRemovesOnlyThatMarker() {
        shot.addMarker(withId(new Marker(1, 1, car, null), 50));
        shot.addMarker(withId(new Marker(2, 2, null, ana), 51));
        when(db.markers.findShotByMarkerId(50L)).thenReturn(Optional.of(shot));
        new DeleteMarkerCommand(50L).execute(db.context);
        assertEquals(1, shot.getMarkers().size());
        assertEquals(ana, shot.getMarkers().get(0).getCastMember());
    }

    @Test
    void deleteMissingSketchIsNotFound() {
        assertThrows(NotFoundException.class, () -> new DeleteSketchCommand(3L).execute(db.context));
    }

    @Test
    void unusedPropIsRemovedFromTheCatalog() {
        new DeletePropCommand(4L).execute(db.context);
        assertEquals(0, film.getProps().size());
    }

    @Test
    void propInUseIsKeptAndTheShotIsReported() {
        Marker marker = withId(new Marker(1, 1, car, null), 50);
        shot.addMarker(marker);
        when(db.markers.findByPropId(4L)).thenReturn(List.of(marker));
        when(db.markers.findShotByMarkerId(50L)).thenReturn(Optional.of(shot));

        ConflictException error = assertThrows(ConflictException.class,
                () -> new DeletePropCommand(4L).execute(db.context));
        assertEquals(List.of("Scene 'Intro', shot 'Wide'"), error.getUsedIn());
        assertEquals(1, film.getProps().size());
    }

    @Test
    void propUsedTwiceInAShotIsReportedOnce() {
        Marker first = withId(new Marker(1, 1, car, null), 50);
        Marker second = withId(new Marker(2, 2, car, null), 51);
        when(db.markers.findByPropId(4L)).thenReturn(List.of(first, second));
        when(db.markers.findShotByMarkerId(50L)).thenReturn(Optional.of(shot));
        when(db.markers.findShotByMarkerId(51L)).thenReturn(Optional.of(shot));

        ConflictException error = assertThrows(ConflictException.class,
                () -> new DeletePropCommand(4L).execute(db.context));
        assertEquals(1, error.getUsedIn().size());
    }

    @Test
    void actorWithLinesIsKept() {
        DialogueLine line = withId(new DialogueLine("Hello", ana), 41);
        when(db.dialogueLines.findByCastMemberId(5L)).thenReturn(List.of(line));
        when(db.shots.findByTextId(41L)).thenReturn(Optional.of(shot));

        ConflictException error = assertThrows(ConflictException.class,
                () -> new DeleteCastMemberCommand(5L).execute(db.context));
        assertEquals(List.of("Scene 'Intro', shot 'Wide': Hello"), error.getUsedIn());
        assertEquals(1, film.getCastMembers().size());
    }
}
