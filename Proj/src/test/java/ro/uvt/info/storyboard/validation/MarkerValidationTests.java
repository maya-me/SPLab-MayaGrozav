package ro.uvt.info.storyboard.validation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import ro.uvt.info.storyboard.errors.BadRequestException;
import ro.uvt.info.storyboard.model.CastMember;
import ro.uvt.info.storyboard.model.Film;
import ro.uvt.info.storyboard.model.Marker;
import ro.uvt.info.storyboard.model.Prop;
import ro.uvt.info.storyboard.model.PropType;
import ro.uvt.info.storyboard.model.Scene;
import ro.uvt.info.storyboard.model.Shot;
import ro.uvt.info.storyboard.visitors.BudgetVisitor;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("unit")
class MarkerValidationTests {

    private Film film;
    private Shot shot1;
    private Shot shot2;
    private Prop car;
    private Prop street;
    private Prop park;
    private CastMember ana;

    @BeforeEach
    void setUp() {
        film = new Film("Film", null, new BigDecimal("400"));
        Scene scene = new Scene("Intro", null);
        shot1 = new Shot("One", 3);
        shot2 = new Shot("Two", 4);
        scene.add(shot1);
        scene.add(shot2);
        film.add(scene);
        car = new Prop("Car", null, new BigDecimal("200"), PropType.PROP);
        street = new Prop("Street", null, BigDecimal.ZERO, PropType.BACKGROUND);
        park = new Prop("Park", null, BigDecimal.ZERO, PropType.BACKGROUND);
        ana = new CastMember("Ana");
        film.addProp(car);
        film.addProp(street);
        film.addProp(park);
        film.addCastMember(ana);
    }

    private void validate(Shot shot, Prop prop, CastMember member, int x, int y) {
        MarkerValidator.defaultChain().validate(new MarkerPlacement(film, shot, prop, member, x, y));
    }

    private BigDecimal totalCost() {
        BudgetVisitor budget = new BudgetVisitor();
        film.accept(budget);
        return budget.getTotal();
    }

    private void place(Shot shot, Prop prop) {
        validate(shot, prop, null, 10, 10);
        shot.addMarker(new Marker(10, 10, prop, null));
    }

    @Test
    void markerInsideGridIsAccepted() {
        assertDoesNotThrow(() -> validate(shot1, car, null, 0, 0));
        assertDoesNotThrow(() -> validate(shot1, car, null, 159, 89));
    }

    @Test
    void markerOutsideGridIsRejected() {
        assertThrows(BadRequestException.class, () -> validate(shot1, car, null, 160, 0));
        assertThrows(BadRequestException.class, () -> validate(shot1, car, null, 0, 90));
        assertThrows(BadRequestException.class, () -> validate(shot1, car, null, -1, 5));
    }

    @Test
    void propFromAnotherFilmIsRejected() {
        Prop foreign = new Prop("Boat", null, BigDecimal.ONE, PropType.PROP);
        assertThrows(BadRequestException.class, () -> validate(shot1, foreign, null, 1, 1));
    }

    @Test
    void castMemberFromAnotherFilmIsRejected() {
        CastMember stranger = new CastMember("Stranger");
        assertThrows(BadRequestException.class, () -> validate(shot1, null, stranger, 1, 1));
    }

    @Test
    void castMemberOfFilmIsAccepted() {
        assertDoesNotThrow(() -> validate(shot1, null, ana, 1, 1));
    }

    @Test
    void firstBackgroundIsAccepted() {
        assertDoesNotThrow(() -> place(shot1, street));
    }

    @Test
    void secondBackgroundInSameShotIsRejected() {
        place(shot1, street);
        assertThrows(BadRequestException.class, () -> validate(shot1, park, null, 1, 1));
        assertThrows(BadRequestException.class, () -> validate(shot1, street, null, 1, 1));
    }

    @Test
    void backgroundInAnotherShotIsAccepted() {
        place(shot1, street);
        assertDoesNotThrow(() -> place(shot2, park));
    }

    @Test
    void normalPropNextToBackgroundIsAccepted() {
        place(shot1, street);
        assertDoesNotThrow(() -> place(shot1, car));
    }

    @Test
    void budgetCountsPeakUsagePerShot() {
        shot1.addMarker(new Marker(1, 1, car, null));
        shot2.addMarker(new Marker(1, 1, car, null));
        shot2.addMarker(new Marker(2, 2, car, null));
        assertEquals(0, new BigDecimal("400").compareTo(totalCost()));
    }

    @Test
    void castMembersCostNothing() {
        shot1.addMarker(new Marker(1, 1, null, ana));
        assertEquals(0, BigDecimal.ZERO.compareTo(totalCost()));
    }

    @Test
    void reusingPropInAnotherShotDoesNotRaiseBudget() {
        place(shot1, car);
        place(shot1, car);
        assertDoesNotThrow(() -> place(shot2, car));
        assertDoesNotThrow(() -> place(shot2, car));
    }

    @Test
    void reachingCapExactlyIsAccepted() {
        place(shot1, car);
        assertDoesNotThrow(() -> place(shot1, car));
    }

    @Test
    void exceedingCapIsRejected() {
        place(shot1, car);
        place(shot1, car);
        BadRequestException e = assertThrows(BadRequestException.class, () -> validate(shot1, car, null, 1, 1));
        assertTrue(e.getMessage().contains("600"));
    }

    @Test
    void noCapMeansNoBudgetLimit() {
        film.setBudgetCap(null);
        for (int i = 0; i < 5; i++) {
            place(shot1, car);
        }
        assertEquals(0, new BigDecimal("1000").compareTo(totalCost()));
    }

    @Test
    void firstFailingRuleWins() {
        Prop foreign = new Prop("Boat", null, BigDecimal.ONE, PropType.PROP);
        BadRequestException e = assertThrows(BadRequestException.class, () -> validate(shot1, foreign, null, 500, 0));
        assertTrue(e.getMessage().contains("outside"));
    }
}
