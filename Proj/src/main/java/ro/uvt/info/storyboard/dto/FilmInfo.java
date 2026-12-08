package ro.uvt.info.storyboard.dto;

import java.math.BigDecimal;

public record FilmInfo(Long id, String title, String description, BigDecimal budgetCap) {
}
