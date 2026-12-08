package ro.uvt.info.storyboard.visitors;

import ro.uvt.info.storyboard.dto.BudgetSummary;
import ro.uvt.info.storyboard.dto.PropCost;
import ro.uvt.info.storyboard.model.Film;
import ro.uvt.info.storyboard.model.Marker;
import ro.uvt.info.storyboard.model.Prop;
import ro.uvt.info.storyboard.model.Shot;
import ro.uvt.info.storyboard.model.StoryVisitor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BudgetVisitor implements StoryVisitor {

    private final Shot extraShot;
    private final Prop extraProp;
    private final Map<Prop, Integer> peak = new HashMap<>();
    private Film film;

    public BudgetVisitor() {
        this(null, null);
    }

    public BudgetVisitor(Shot extraShot, Prop extraProp) {
        this.extraShot = extraShot;
        this.extraProp = extraProp;
    }

    @Override
    public void visitFilm(Film film) {
        this.film = film;
    }

    @Override
    public void visitShot(Shot shot) {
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

    public int quantityOf(Prop prop) {
        return peak.getOrDefault(prop, 0);
    }

    public BigDecimal getTotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (Map.Entry<Prop, Integer> entry : peak.entrySet()) {
            total = total.add(cost(entry.getKey(), entry.getValue()));
        }
        return money(total);
    }

    public BudgetSummary getResult() {
        List<Prop> catalog = film.getProps().stream()
                .sorted(Comparator.comparing(Prop::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        List<PropCost> used = catalog.stream()
                .filter(peak::containsKey)
                .map(prop -> new PropCost(prop.getId(), prop.getTitle(), prop.getType(), money(prop.getPrice()),
                        peak.get(prop), money(cost(prop, peak.get(prop)))))
                .toList();
        List<String> unused = catalog.stream()
                .filter(prop -> !peak.containsKey(prop))
                .map(Prop::getTitle)
                .toList();
        BigDecimal cap = film.getBudgetCap();
        BigDecimal total = getTotal();
        Boolean withinCap = cap == null ? null : total.compareTo(cap) <= 0;
        return new BudgetSummary(cap == null ? null : money(cap), total, withinCap, used, unused);
    }

    private static BigDecimal cost(Prop prop, int quantity) {
        return prop.getPrice().multiply(BigDecimal.valueOf(quantity));
    }

    private static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
