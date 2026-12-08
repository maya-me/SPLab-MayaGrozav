package ro.uvt.info.storyboard.validation;

import ro.uvt.info.storyboard.model.Film;
import ro.uvt.info.storyboard.model.Marker;
import ro.uvt.info.storyboard.model.Prop;
import ro.uvt.info.storyboard.model.Scene;
import ro.uvt.info.storyboard.model.Shot;
import ro.uvt.info.storyboard.model.StoryElement;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

public final class Budget {

    private Budget() {
    }

    public static BigDecimal totalCost(Film film) {
        return totalCostWith(film, null, null);
    }

    public static BigDecimal totalCostWith(Film film, Shot extraShot, Prop extraProp) {
        Map<Prop, Integer> peak = new HashMap<>();
        for (Scene scene : film.getScenes()) {
            for (StoryElement element : scene.getElements()) {
                if (element instanceof Shot shot) {
                    Map<Prop, Integer> counts = new HashMap<>();
                    for (Marker marker : shot.getMarkers()) {
                        if (marker.getProp() != null) {
                            counts.merge(marker.getProp(), 1, Integer::sum);
                        }
                    }
                    if (shot == extraShot && extraProp != null) {
                        counts.merge(extraProp, 1, Integer::sum);
                    }
                    counts.forEach((prop, count) -> peak.merge(prop, count, Math::max));
                }
            }
        }
        BigDecimal total = BigDecimal.ZERO;
        for (Map.Entry<Prop, Integer> entry : peak.entrySet()) {
            total = total.add(entry.getKey().getPrice().multiply(BigDecimal.valueOf(entry.getValue())));
        }
        return total;
    }
}
