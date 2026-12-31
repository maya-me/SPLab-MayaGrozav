package ro.uvt.info.storyboard.visitors;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import ro.uvt.info.storyboard.dto.FilmExport;
import ro.uvt.info.storyboard.dto.FilmExport.ShotExport;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("unit")
class ExportVisitorTests {

    private FilmExport export(Film film) {
        ExportVisitor visitor = new ExportVisitor();
        film.accept(visitor);
        return visitor.getResult();
    }

    @Test
    void exportKeepsStructureAndReferences() {
        Film film = new Film("Noaptea", "Scurt", new BigDecimal("500"));
        Prop car = new Prop("Car", "old", new BigDecimal("200"), PropType.PROP);
        Prop street = new Prop("Street", null, BigDecimal.ZERO, PropType.BACKGROUND);
        CastMember ana = new CastMember("Ana");
        film.addProp(car);
        film.addProp(street);
        film.addCastMember(ana);
        Scene scene = new Scene("Intro", "Night");
        Shot wide = new Shot("Wide", 5);
        wide.addText(new StageDirection("Rain."));
        wide.addText(new DialogueLine("Hello", ana));
        wide.addMarker(new Marker(1, 2, street, null));
        wide.addMarker(new Marker(3, 4, null, ana));
        String bits = Base64.getEncoder().encodeToString(new byte[1800]);
        wide.setSketch(Sketch.fromBase64(bits));
        scene.add(wide);
        scene.add(new Shot("Close", 3));
        film.add(scene);

        FilmExport result = export(film);

        assertEquals(ExportVisitor.VERSION, result.version());
        assertEquals("Noaptea", result.title());
        assertEquals(2, result.props().size());
        assertEquals(2, result.props().get(1).key());
        assertEquals(PropType.BACKGROUND, result.props().get(1).type());
        assertEquals(1, result.cast().get(0).key());
        ShotExport wideExport = result.scenes().get(0).shots().get(0);
        assertEquals(bits, wideExport.sketchBits());
        assertEquals("DIRECTION", wideExport.texts().get(0).type());
        assertEquals(Integer.valueOf(1), wideExport.texts().get(1).castKey());
        assertEquals(Integer.valueOf(2), wideExport.markers().get(0).propKey());
        assertEquals(Integer.valueOf(1), wideExport.markers().get(1).castKey());
        assertEquals(null, result.scenes().get(0).shots().get(1).sketchBits());
    }

    @Test
    void emptyFilmExportsEmptyLists() {
        FilmExport result = export(new Film("Empty", null, null));
        assertTrue(result.props().isEmpty());
        assertTrue(result.cast().isEmpty());
        assertTrue(result.scenes().isEmpty());
    }
}
