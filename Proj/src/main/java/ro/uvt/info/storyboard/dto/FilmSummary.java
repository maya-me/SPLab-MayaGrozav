package ro.uvt.info.storyboard.dto;

import java.util.List;

public record FilmSummary(Long filmId, String title, RuntimeSummary runtime, BudgetSummary budget,
                          List<CastSummary> cast) {
}
