package ro.uvt.info.storyboard.regression;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("unit")
class SnapshotsTests {

    @Test
    void generatedIdsAreHidden() {
        Object result = Snapshots.normalize(Map.of("id", 17, "propId", 4, "x", 10));
        assertEquals(Map.of("id", "<id>", "propId", "<id>", "x", 10), result);
    }

    @Test
    void idsInsideListsAreHidden() {
        Object result = Snapshots.normalize(List.of(Map.of("id", 1), Map.of("id", 2)));
        assertEquals(List.of(Map.of("id", "<id>"), Map.of("id", "<id>")), result);
    }

    @Test
    void idsInErrorMessagesAreHidden() {
        Object result = Snapshots.normalize(Map.of("error", "Prop 17 is still used"));
        assertEquals(Map.of("error", "Prop <id> is still used"), result);
    }

    @Test
    void realValuesAreKept() {
        Map<String, Object> film = Map.of("title", "Shot 2", "budgetCap", 1000.5, "scenes", List.of("A", "B"));
        assertEquals(film, Snapshots.normalize(film));
    }
}
