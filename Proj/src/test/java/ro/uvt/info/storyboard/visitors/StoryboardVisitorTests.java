package ro.uvt.info.storyboard.visitors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import ro.uvt.info.storyboard.dto.StoryboardFrame;
import ro.uvt.info.storyboard.dto.StoryboardScene;
import ro.uvt.info.storyboard.dto.StoryboardView;
import ro.uvt.info.storyboard.dto.TextView;
import ro.uvt.info.storyboard.model.CastMember;
import ro.uvt.info.storyboard.model.DialogueLine;
import ro.uvt.info.storyboard.model.Film;
import ro.uvt.info.storyboard.model.Marker;
import ro.uvt.info.storyboard.model.Prop;
import ro.uvt.info.storyboard.model.PropType;
import ro.uvt.info.storyboard.model.Scene;
import ro.uvt.info.storyboard.model.Shot;
import ro.uvt.info.storyboard.model.Sketch;
import ro.uvt.info.storyboard.model.StageDirection;

import java.math.BigDecimal;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("unit")
class StoryboardVisitorTests {

    private Film film;
    private Scene intro;
    private Shot wide;
    private Shot close;
    private CastMember ana;
    private CastMember mihai;
    private Prop car;

    @BeforeEach
    void setUp() {
        film = new Film("Noaptea", null, null);
        ana = new CastMember("Ana");
        mihai = new CastMember("Mihai");
        car = new Prop("Car", null, new BigDecimal("200"), PropType.PROP);
        film.addCastMember(ana);
        film.addCastMember(mihai);
        film.addProp(car);
        intro = new Scene("Intro", "Night, street");
        wide = new Shot("Wide", 5);
        close = new Shot("Close", 3);
        intro.add(wide);
        intro.add(close);
        film.add(intro);
    }

    private StoryboardView storyboard() {
        StoryboardVisitor visitor = new StoryboardVisitor();
        film.accept(visitor);
        return visitor.getResult();
    }

    private List<String> texts(StoryboardFrame frame) {
        return frame.texts().stream().map(TextView::text).toList();
    }

    @Test
    void eachFrameShowsTheTextsOfItsShotInOrder() {
        wide.addText(new StageDirection("Rain."));
        wide.addText(new DialogueLine("Hello", ana));
        close.addText(new StageDirection("She smiles."));
        List<StoryboardFrame> frames = storyboard().scenes().get(0).frames();
        assertEquals(List.of("Rain.", "Hello"), texts(frames.get(0)));
        assertEquals(List.of("She smiles."), texts(frames.get(1)));
    }

    @Test
    void textAddedLaterStaysWithItsShot() {
        close.addText(new StageDirection("She smiles."));
        wide.addText(new DialogueLine("Added later", ana));
        List<StoryboardFrame> frames = storyboard().scenes().get(0).frames();
        assertEquals(List.of("Added later"), texts(frames.get(0)));
        assertEquals(List.of("She smiles."), texts(frames.get(1)));
    }

    @Test
    void sceneWithoutShotsHasNoFrames() {
        film.add(new Scene("Epilog", null));
        StoryboardScene epilog = storyboard().scenes().get(1);
        assertEquals("Epilog", epilog.title());
        assertTrue(epilog.frames().isEmpty());
    }

    @Test
    void framesAreNumberedInFilmAndInScene() {
        Scene chase = new Scene("Chase", null);
        chase.add(new Shot("Street", 10));
        film.add(chase);

        StoryboardView view = storyboard();
        assertEquals(3, view.totalFrames());
        StoryboardFrame streetFrame = view.scenes().get(1).frames().get(0);
        assertEquals(3, streetFrame.number());
        assertEquals(1, streetFrame.numberInScene());
        assertEquals(2, view.scenes().get(1).number());
        assertEquals(2, view.scenes().get(0).frames().get(1).numberInScene());
    }

    @Test
    void frameHeaderDataIsPresent() {
        StoryboardView view = storyboard();
        StoryboardScene scene = view.scenes().get(0);
        StoryboardFrame frame = scene.frames().get(0);
        assertEquals("Noaptea", view.filmTitle());
        assertEquals("Intro", scene.title());
        assertEquals("Night, street", scene.description());
        assertEquals("Wide", frame.title());
        assertEquals(5, frame.durationSec());
    }

    @Test
    void castComesFromMarkersAndDialogueWithoutDuplicates() {
        wide.addText(new DialogueLine("Hello", ana));
        wide.addText(new DialogueLine("Hi", mihai));
        wide.addText(new DialogueLine("Bye", ana));
        wide.addMarker(new Marker(1, 1, null, ana));
        StoryboardFrame frame = storyboard().scenes().get(0).frames().get(0);
        assertEquals(List.of("Ana", "Mihai"), frame.cast());
    }

    @Test
    void propsShowCountPerShot() {
        Prop lamp = new Prop("Lamp", null, BigDecimal.ONE, PropType.PROP);
        film.addProp(lamp);
        wide.addMarker(new Marker(1, 1, car, null));
        wide.addMarker(new Marker(2, 2, car, null));
        wide.addMarker(new Marker(3, 3, lamp, null));
        StoryboardFrame frame = storyboard().scenes().get(0).frames().get(0);
        assertEquals(List.of("Car ×2", "Lamp"), frame.props());
        assertEquals(3, frame.markers().size());
    }

    @Test
    void sketchBitsArePassedThrough() {
        String bits = Base64.getEncoder().encodeToString(new byte[1800]);
        wide.setSketch(Sketch.fromBase64(bits));
        List<StoryboardFrame> frames = storyboard().scenes().get(0).frames();
        assertEquals(bits, frames.get(0).sketchBits());
        assertEquals(null, frames.get(1).sketchBits());
    }

    @Test
    void dialogueKeepsSpeakerName() {
        wide.addText(new DialogueLine("Hello", ana));
        wide.addText(new DialogueLine("Anyone?"));
        List<TextView> frameTexts = storyboard().scenes().get(0).frames().get(0).texts();
        assertEquals("Ana", frameTexts.get(0).castMemberName());
        assertEquals("DIALOGUE", frameTexts.get(0).type());
        assertEquals(null, frameTexts.get(1).castMemberName());
    }

    @Test
    void emptyFilmHasNoScenes() {
        StoryboardVisitor visitor = new StoryboardVisitor();
        new Film("Empty", null, null).accept(visitor);
        assertEquals(0, visitor.getResult().totalFrames());
        assertTrue(visitor.getResult().scenes().isEmpty());
    }
}
