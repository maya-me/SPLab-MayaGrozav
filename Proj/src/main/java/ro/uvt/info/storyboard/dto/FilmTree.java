package ro.uvt.info.storyboard.dto;

import java.math.BigDecimal;
import java.util.List;

public record FilmTree(Long id, String title, String description, BigDecimal budgetCap, List<SceneTree> scenes) {
}
