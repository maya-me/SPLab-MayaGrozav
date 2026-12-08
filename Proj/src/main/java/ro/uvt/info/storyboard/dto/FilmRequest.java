package ro.uvt.info.storyboard.dto;

import java.math.BigDecimal;

public record FilmRequest(String title, String description, BigDecimal budgetCap) {
}
