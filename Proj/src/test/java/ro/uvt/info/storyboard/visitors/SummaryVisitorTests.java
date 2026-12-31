package ro.uvt.info.storyboard.visitors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import ro.uvt.info.storyboard.dto.BudgetSummary;
import ro.uvt.info.storyboard.dto.CastSummary;
import ro.uvt.info.storyboard.dto.RuntimeSummary;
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
import ro.uvt.info.storyboard.model.StoryVisitor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("unit")
class SummaryVisitorTests {

    private Film film;
    private Scene intro;
    private Scene chase;
    private Shot wide;
    private Shot close;
    private Shot street;
    private Prop car;
    private Prop lamp;
    private CastMember ana;
    private CastMember mihai;

    @BeforeEach
    void setUp() {
        film = new Film("Film", null, new BigDecimal("300"));
        car = new Prop("Car", null, new BigDecimal("200"), PropType.PROP);
        lamp = new Prop("Lamp", null, new BigDecimal("15.50"), PropType.PROP);
        ana = new CastMember("Ana");
        mihai = new CastMember("Mihai");
        film.addProp(car);
        film.addProp(lamp);
        film.addCastMember(ana);
        film.addCastMember(mihai);

        intro = new Scene("Intro", null);
        wide = new Shot("Wide", 5);
        wide.addText(new StageDirection("Night."));
        wide.addText(new DialogueLine("Hello", ana));
        close = new Shot("Close", 3);
        intro.add(wide);
        intro.add(close);

        chase = new Scene("Chase", null);
        street = new Shot("Street", 10);
        street.addText(new DialogueLine("Run!", ana));
        chase.add(street);

        film.add(intro);
        film.add(chase);

        wide.addMarker(new Marker(1, 1, car, null));
        wide.addMarker(new Marker(2, 2, null, ana));
        street.addMarker(new Marker(1, 1, car, null));
        street.addMarker(new Marker(2, 2, car, null));
        street.addMarker(new Marker(3, 3, null, ana));
        wide.setSketch(Sketch.fromBase64(Base64.getEncoder().encodeToString(new byte[1800])));
    }

    @Test
    void visitorWalksTreeDepthFirstInOrder() {
        List<String> visited = new ArrayList<>();
        film.accept(new StoryVisitor() {
            @Override
            public void visitFilm(Film f) {
                visited.add("film");
            }

            @Override
            public void visitScene(Scene s) {
                visited.add("scene " + s.getTitle());
            }

            @Override
            public void visitStageDirection(StageDirection d) {
                visited.add("direction");
            }

            @Override
            public void visitDialogueLine(DialogueLine l) {
                visited.add("line " + l.getText());
            }

            @Override
            public void visitShot(Shot s) {
                visited.add("shot " + s.getTitle());
            }

            @Override
            public void visitSketch(Sketch s) {
                visited.add("sketch");
            }

            @Override
            public void visitMarker(Marker m) {
                visited.add("marker");
            }
        });
        assertEquals(List.of("film", "scene Intro", "shot Wide", "direction", "line Hello", "sketch", "marker",
                "marker", "shot Close", "scene Chase", "shot Street", "line Run!", "marker", "marker", "marker"),
                visited);
    }

    @Test
    void runtimeSumsShotDurationsPerScene() {
        RuntimeVisitor visitor = new RuntimeVisitor();
        film.accept(visitor);
        RuntimeSummary result = visitor.getResult();

        assertEquals(18, result.totalSec());
        assertEquals(2, result.scenes().size());
        assertEquals("Intro", result.scenes().get(0).title());
        assertEquals(2, result.scenes().get(0).shots());
        assertEquals(8, result.scenes().get(0).durationSec());
        assertEquals(1, result.scenes().get(1).shots());
        assertEquals(10, result.scenes().get(1).durationSec());
    }

    @Test
    void runtimeOfEmptyFilmIsZero() {
        RuntimeVisitor visitor = new RuntimeVisitor();
        new Film("Empty", null, null).accept(visitor);
        assertEquals(0, visitor.getResult().totalSec());
        assertTrue(visitor.getResult().scenes().isEmpty());
    }

    @Test
    void sceneWithoutShotsHasZeroRuntime() {
        film.add(new Scene("Silent", null));
        RuntimeVisitor visitor = new RuntimeVisitor();
        film.accept(visitor);
        assertEquals(3, visitor.getResult().scenes().size());
        assertEquals(0, visitor.getResult().scenes().get(2).durationSec());
    }

    @Test
    void budgetUsesPeakQuantityPerShot() {
        BudgetVisitor visitor = new BudgetVisitor();
        film.accept(visitor);
        BudgetSummary result = visitor.getResult();

        assertEquals(2, visitor.quantityOf(car));
        assertEquals(1, result.props().size());
        assertEquals("Car", result.props().get(0).title());
        assertEquals(2, result.props().get(0).quantity());
        assertEquals(new BigDecimal("400.00"), result.props().get(0).cost());
        assertEquals(new BigDecimal("400.00"), result.total());
    }

    @Test
    void budgetListsUnusedProps() {
        BudgetVisitor visitor = new BudgetVisitor();
        film.accept(visitor);
        assertEquals(List.of("Lamp"), visitor.getResult().unusedProps());
    }

    @Test
    void budgetComparesWithCap() {
        BudgetVisitor visitor = new BudgetVisitor();
        film.accept(visitor);
        assertEquals(new BigDecimal("300.00"), visitor.getResult().cap());
        assertFalse(visitor.getResult().withinCap());

        film.setBudgetCap(new BigDecimal("400"));
        BudgetVisitor second = new BudgetVisitor();
        film.accept(second);
        assertTrue(second.getResult().withinCap());
    }

    @Test
    void budgetWithoutCapHasNoVerdict() {
        film.setBudgetCap(null);
        BudgetVisitor visitor = new BudgetVisitor();
        film.accept(visitor);
        assertEquals(null, visitor.getResult().withinCap());
        assertEquals(null, visitor.getResult().cap());
    }

    @Test
    void budgetCanIncludeAHypotheticalMarker() {
        BudgetVisitor visitor = new BudgetVisitor(close, lamp);
        film.accept(visitor);
        assertEquals(new BigDecimal("415.50"), visitor.getTotal());
    }

    @Test
    void castCountsLinesShotsAndScenes() {
        CastVisitor visitor = new CastVisitor();
        film.accept(visitor);
        List<CastSummary> result = visitor.getResult();

        assertEquals(2, result.size());
        CastSummary anaSummary = result.get(0);
        assertEquals("Ana", anaSummary.name());
        assertEquals(2, anaSummary.lines());
        assertEquals(2, anaSummary.shots());
        assertEquals(List.of("Intro", "Chase"), anaSummary.scenes());
    }

    @Test
    void castMemberWithoutAppearancesIsStillListed() {
        CastVisitor visitor = new CastVisitor();
        film.accept(visitor);
        CastSummary mihaiSummary = visitor.getResult().get(1);
        assertEquals("Mihai", mihaiSummary.name());
        assertEquals(0, mihaiSummary.lines());
        assertEquals(0, mihaiSummary.shots());
        assertTrue(mihaiSummary.scenes().isEmpty());
    }

    @Test
    void sameSceneIsCountedOnceForACastMember() {
        wide.addMarker(new Marker(4, 4, null, ana));
        close.addMarker(new Marker(4, 4, null, ana));
        CastVisitor visitor = new CastVisitor();
        film.accept(visitor);
        CastSummary anaSummary = visitor.getResult().get(0);
        assertEquals(List.of("Intro", "Chase"), anaSummary.scenes());
        assertEquals(3, anaSummary.shots());
    }
}
