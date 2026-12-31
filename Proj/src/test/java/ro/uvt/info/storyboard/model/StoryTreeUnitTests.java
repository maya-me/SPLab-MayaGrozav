package ro.uvt.info.storyboard.model;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Tag("unit")
class StoryTreeUnitTests {

    private Film sampleFilm() {
        CastMember ana = new CastMember("Ana");
        Shot wide = new Shot("Wide", 5);
        wide.addText(new StageDirection("Rain."));
        wide.addText(new DialogueLine("Hello", ana));
        wide.setSketch(Sketch.fromBase64(Base64.getEncoder().encodeToString(new byte[Sketch.BYTES])));
        wide.addMarker(new Marker(1, 2, new Prop("Car", null, BigDecimal.TEN, PropType.PROP), null));
        Scene intro = new Scene("Intro", null);
        intro.add(wide);
        intro.add(new Shot("Close", 3));
        Film film = new Film("Film", null, null);
        film.add(intro);
        return film;
    }

    private void collectLabels(StoryNode node, List<String> labels) {
        labels.add(node.getLabel());
        for (StoryNode child : node.getChildren()) {
            collectLabels(child, labels);
        }
    }

    @Test
    void wholeTreeCanBeWalkedThroughTheCommonInterface() {
        List<String> labels = new ArrayList<>();
        collectLabels(sampleFilm(), labels);
        assertEquals(List.of("Film: Film", "Scene: Intro", "Shot: Wide (5s)", "Direction: Rain.", "Ana: Hello",
                "Sketch (0 black cells)", "Marker: Car at (1, 2)", "Shot: Close (3s)"), labels);
    }

    @Test
    void childrenCannotBeChangedFromOutside() {
        Film film = sampleFilm();
        assertThrows(UnsupportedOperationException.class, () -> film.getScenes().clear());
        assertThrows(UnsupportedOperationException.class, () -> film.getScenes().get(0).getShots().clear());
        assertEquals(1, film.getScenes().size());
    }
}
